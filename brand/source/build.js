// Runs the mail-service with the two services it calls, asks it for two emails and draws them into the banner.
const crypto = require('crypto');
const fs = require('fs');
const net = require('net');
const os = require('os');
const path = require('path');
const { execFileSync, spawn, spawnSync } = require('child_process');
const { pathToFileURL } = require('url');
const puppeteer = require('puppeteer-core');

const root = path.join(__dirname, '../..');
const out = path.join(__dirname, 'out');
const api = path.resolve(process.env.API_SERVICE_DIR || path.join(root, '../api-service'));
const email = path.resolve(process.env.EMAIL_SERVICE_DIR || path.join(root, '../email-service'));
const HOST = '127.0.0.1';

// The services get only these from the shell, so a developer's database or mail key never reaches them.
const env = Object.fromEntries(['PATH', 'HOME', 'JAVA_HOME', 'TMPDIR'].filter((k) => process.env[k]).map((k) => [k, process.env[k]]));
// Without a valid locale, PostgreSQL on macOS refuses to start.
env.LC_ALL = 'C';

// The services refuse their protected routes without a shared token, so each run makes its own throwaway one.
const token = crypto.randomBytes(32).toString('hex');
const serviceEnv = { ...env, DCP_SERVICE_TOKEN: token };

const freePort = () => new Promise((resolve) => {
  const server = net.createServer().listen(0, HOST, () => {
    const { port } = server.address();
    server.close(() => resolve(port));
  });
});

const running = [];
function start(name, command, args, options) {
  const log = path.join(out, `${name}.log`);
  const fd = fs.openSync(log, 'w');
  const child = spawn(command, args, { ...options, stdio: ['ignore', fd, fd] });
  fs.closeSync(fd);
  const program = { name, child, log, ended: false };
  program.end = new Promise((resolve) => {
    const end = () => { program.ended = true; resolve(); };
    child.on('exit', end);
    // A program that cannot start gives an error and no exit. Unhandled, it would end this script before its cleanup.
    child.on('error', (error) => { fs.appendFileSync(log, `${error.message}\n`); end(); });
  });
  running.push(program);
  return program;
}

async function waitUntil(isReady, what) {
  for (let tries = 0; tries < 240; tries++) {
    const dead = running.find((s) => s.ended);
    if (dead) throw new Error(`${dead.name} stopped. See ${dead.log}`);
    if (await isReady()) return;
    await new Promise((resolve) => setTimeout(resolve, 500));
  }
  throw new Error(`${what} did not start. See the logs in ${out}`);
}

const listening = (port) => waitUntil(() => new Promise((resolve) => {
  const socket = net.connect(port, HOST, () => { socket.destroy(); resolve(true); });
  socket.on('error', () => resolve(false));
}), `The service on port ${port}`);

function jar(dir) {
  execFileSync('mvn', ['-B', '-q', '-ntp', 'clean', 'package', '-DskipTests'], { cwd: dir, env, stdio: 'inherit' });
  const name = fs.readdirSync(path.join(dir, 'target')).find((f) => f.endsWith('.jar'));
  return path.join(dir, 'target', name);
}

async function emails() {
  const apiJar = jar(api);
  const mailJar = jar(root);
  const data = fs.mkdtempSync(path.join(os.tmpdir(), 'banner-db-'));
  let database;
  let cleaning;
  const signals = ['SIGINT', 'SIGTERM', 'SIGHUP'];
  // Every caller shares one cleanup, so a second Ctrl-C waits for the first instead of cutting it short.
  const cleanUp = () => cleaning ??= (async () => {
    // PostgreSQL stops at once on SIGINT. On SIGTERM it waits for its clients to leave.
    for (const { child } of running) child.kill('SIGINT');
    await database?.end;
    fs.rmSync(data, { recursive: true, force: true });
    for (const signal of signals) process.off(signal, interrupted);
  })();
  const interrupted = async (signal) => {
    await cleanUp();
    process.kill(process.pid, signal);
  };
  for (const signal of signals) process.on(signal, interrupted);
  const [dbPort, apiPort, emailPort, mailPort] = [await freePort(), await freePort(), await freePort(), await freePort()];
  const pg = { ...env, PGHOST: HOST, PGPORT: String(dbPort), PGUSER: 'banner', PGDATABASE: 'banner' };
  try {
    execFileSync('initdb', ['-D', data, '-U', 'banner', '--auth=trust', '--locale=C', '-E', 'UTF8'], { env, stdio: 'ignore' });
    // Started without pg_ctl, which would put it in its own session, out of Ctrl-C's reach.
    database = start('postgres', 'postgres',
      ['-D', data, '-p', String(dbPort), '-c', `listen_addresses=${HOST}`, '-c', 'unix_socket_directories='], { env });
    await waitUntil(() => spawnSync('pg_isready', ['-q'], { env: pg }).status === 0, 'PostgreSQL');
    execFileSync('createdb', [], { env: pg });
    for (const file of [path.join(api, 'src/main/resources/schema.sql'), path.join(__dirname, 'seed.sql')]) {
      execFileSync('psql', ['-q', '-v', 'ON_ERROR_STOP=1', '-f', file], { env: pg, stdio: ['ignore', 'ignore', 'inherit'] });
    }

    const db = { DB_HOST: HOST, DB_PORT: String(dbPort), DB_NAME: 'banner', DB_USERNAME: 'banner', DB_PASSWORD: 'banner' };
    start('api-service', 'java', ['-jar', apiJar, `--server.address=${HOST}`],
      { env: { ...serviceEnv, ...db, PORT: String(apiPort), MAIL_SERVICE_URL: `http://${HOST}:${mailPort}` } });
    // The email-service's server.js takes no address and would listen on every one.
    start('email-service', process.execPath, ['-e',
      `require('@babel/register')({presets:['@babel/preset-env','@babel/preset-react']});require('./src/app').listen(${emailPort},'${HOST}')`],
    { cwd: email, env: serviceEnv });
    // The key only has to exist for the service to start. Nothing here sends mail.
    start('mail-service', 'java', ['-jar', mailJar, `--server.address=${HOST}`], {
      env: {
        ...serviceEnv, ...db, PORT: String(mailPort), RESEND_API_KEY: 'none',
        API_SERVICE_URL: `http://${HOST}:${apiPort}`, EMAIL_SERVICE_URL: `http://${HOST}:${emailPort}`,
      },
    });
    await Promise.all([apiPort, emailPort, mailPort].map(listening));

    const pids = running.map((s) => s.child.pid).join(',');
    console.log(execFileSync('lsof', ['-nP', '-a', '-p', pids, '-iTCP', '-sTCP:LISTEN'], { encoding: 'utf8' }).trim());

    const get = async (slug) => {
      const url = `http://${HOST}:${mailPort}/api/v1/mail/problem/${slug}`;
      const response = await fetch(url, { headers: { Authorization: `Bearer ${token}` } });
      const body = await response.text();
      // The service answers some failures with a plain sentence and status 200.
      if (!response.ok || !body.startsWith('<!DOCTYPE')) throw new Error(`${url} answered ${response.status}: ${body.slice(0, 200)}`);
      console.log(`GET /api/v1/mail/problem/${slug} -> ${response.status}, "${body.match(/<h3[^>]*>(.*?)<\/h3>/s)?.[1]}"`);
      return body;
    };
    const named = await get('two-sum');
    let random = await get('random');
    // Two identical emails would show nothing for the second choice.
    for (let tries = 0; random === named && tries < 20; tries++) random = await get('random');
    if (random === named) throw new Error('/api/v1/mail/problem/random kept returning the named problem');
    return [named, random];
  } finally {
    await cleanUp();
  }
}

const items = [
  { label: 'A problem’s email', caption: 'Returns a finished email for the problem you name', slug: 'two-sum' },
  { label: 'A random one', caption: 'Picks a stored problem and returns its email', slug: 'random' },
];

const font = (file) => pathToFileURL(require.resolve(file)).href;
const css = `
@font-face{font-family:LibreFranklin;src:url(${pathToFileURL(path.join(__dirname, 'LibreFranklin.ttf')).href});font-weight:100 900}
@font-face{font-family:GM;src:url(${font('@fontsource-variable/geist-mono/files/geist-mono-latin-wght-normal.woff2')});font-weight:100 900}
*{box-sizing:border-box;margin:0;padding:0}
body{width:1600px;height:800px;background:#FFCDB8;color:#17121F;font-family:LibreFranklin;overflow:hidden;position:relative;-webkit-font-smoothing:antialiased}
.box{position:absolute;inset:0;border:4px solid #17121F}
.left{position:absolute;left:56px;top:48px;width:392px;bottom:108px}
.org{display:flex;align-items:center;gap:20px;font-size:22px;font-weight:500}
.org img{width:58px;height:58px;display:block;margin:-7px}
.name{font-size:56px;font-weight:800;letter-spacing:-.035em;line-height:1.08;margin-top:22px}
.sub{font-size:26px;line-height:1.25;color:#17121F;margin-top:12px;text-wrap:balance}
.rule{height:4px;background:#17121F;margin:22px 0 18px}
.item{height:62px;display:flex;align-items:center;font-size:31px;font-weight:500;color:#17121F;padding-left:20px;margin-left:-4px}
.item.on{background:#5145DD;color:#fff;font-weight:700;box-shadow:inset 0 0 0 4px #17121F}
.win{position:absolute;left:484px;top:40px;width:1076px;height:644px;box-shadow:0 0 0 2px #17121F;overflow:hidden;border:2px solid #17121F;background:#fff}
.bar{height:60px;display:flex;align-items:center;padding:0 28px;font:500 23px GM;border-bottom:2px solid #17121F;white-space:pre}
.bar b{color:#5145DD;font-weight:600}.bar .r{margin-left:auto;color:#17121F}
.body{position:absolute;left:0;right:0;top:60px;bottom:0;overflow:hidden}
.body img{position:absolute;left:0;width:1072px}
.entry{position:absolute;left:56px;bottom:48px;display:flex}
.entry i{width:46px;height:46px;margin:0 -4px 0 0;border:4px solid #17121F;background:#fff;font:800 29px/38px LibreFranklin;text-align:center}
.entry i:last-child{background:linear-gradient(#fff,#fff) 50% 78%/52% 4px no-repeat #5145DD}
.cap{position:absolute;left:484px;width:1076px;top:706px;text-align:center;font-size:31px;font-weight:500;letter-spacing:-.005em}
`;

const page = (index, scroll) => `<!doctype html><meta charset="utf-8"><style>${css}</style><div class="box"></div>
<div class="left"><div class="org"><img src="../avatar.png">Daily Coding Problem</div><div class="name">Mail Service</div>
<div class="sub">Returns each problem as a finished email</div><div class="rule"></div>
${items.map((item, i) => `<div class="item${i === index ? ' on' : ''}">${item.label}</div>`).join('')}</div><div class="entry"><i>M</i><i>A</i><i>I</i><i></i></div>
<div class="win"><div class="bar"><b>GET</b> /api/v1/mail/problem/${items[index].slug}<span class="r">200</span></div><div class="body"><img src="email-${index}.png" style="top:${-scroll}px"></div></div>
<div class="cap">${items[index].caption}</div>`;

(async () => {
  fs.mkdirSync(out, { recursive: true });
  const returned = await emails();
  let length = 0;

  const browser = await puppeteer.launch({ executablePath: process.env.CHROME, args: ['--allow-file-access-from-files', '--hide-scrollbars'] });
  try {
    const tab = await browser.newPage();
    const open = async (name, html) => {
      const file = path.join(out, name);
      fs.writeFileSync(file, html);
      await tab.goto(pathToFileURL(file).href, { waitUntil: 'load' });
      await tab.evaluate(() => document.fonts.ready);
    };

    // Drawn at a narrow width and scaled up, so the email stays readable when the banner is shown at 800 wide.
    const scale = 1072 / 660;
    await tab.setViewport({ width: 660, height: 360, deviceScaleFactor: scale });
    const depth = [];
    for (const [i, html] of returned.entries()) {
      await open(`email-${i}.html`, html);
      // How far the window can scroll before it runs past the email's end.
      depth.push(Math.max(0, Math.round((await tab.evaluate(() => document.body.scrollHeight)) * scale) - 584));
      await tab.screenshot({ path: path.join(out, `email-${i}.png`), fullPage: true });
    }

    await tab.setViewport({ width: 1600, height: 800 });
    const shot = async (index, scroll, file) => {
      await open('banner.html', page(index, scroll));
      const clipped = await tab.evaluate(() => [
        document.querySelector('.item:last-child').getBoundingClientRect().bottom > document.querySelector('.left').getBoundingClientRect().bottom && 'menu',
        document.querySelector('.cap').scrollHeight > 60 && 'caption',
        document.querySelector('.bar').scrollWidth > document.querySelector('.bar').clientWidth && 'window bar',
      ].filter(Boolean));
      if (clipped.length) throw new Error(`Clipped in state ${index}: ${clipped.join(', ')}`);
      await tab.screenshot({ path: file });
    };

    await shot(0, 0, path.join(root, 'brand/banner.png'));

    let list = '';
    let frames = 0;
    let last;
    for (let i = 0; i < items.length; i++) {
      // Each email holds at the top, then scrolls down to its end.
      for (const [part, seconds] of [[0, 2.2], [0.15, 0.1], [0.4, 0.1], [0.65, 0.1], [0.85, 0.1], [1, 2]]) {
        last = `${String(frames++).padStart(2, '0')}.png`;
        await shot(i, Math.round(part * depth[i]), path.join(out, last));
        list += `file '${last}'\nduration ${seconds}\n`;
        length += seconds;
      }
    }
    // ffmpeg's concat reader ignores the last duration unless the frame is listed again. It then applies it twice, so -t cuts the extra.
    fs.writeFileSync(path.join(out, 'frames.txt'), `${list}file '${last}'\n`);
  } finally {
    await browser.close();
  }
  execFileSync('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'concat', '-i', path.join(out, 'frames.txt'), '-vf',
    'fps=10,split[a][b];[a]palettegen=max_colors=96:stats_mode=diff[p];[b][p]paletteuse=dither=none:diff_mode=rectangle',
    '-t', String(length), path.join(root, 'brand/banner.gif')]);
})();

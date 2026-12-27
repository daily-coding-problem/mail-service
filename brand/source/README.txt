Draws brand/banner.png and brand/banner.gif from the emails this service returns for
GET /api/v1/mail/problem/two-sum and GET /api/v1/mail/problem/random.

build.js builds and runs this service, the api-service and the email-service on 127.0.0.1,
with a throwaway PostgreSQL loaded from the api-service's schema.sql and seed.sql. It sends no mail.
Each run makes its own DCP_SERVICE_TOKEN for the services and sends it with its requests.

Needs Java 22, Maven, PostgreSQL (initdb, postgres, pg_isready, createdb, psql), Node, ffmpeg, lsof
and a Chrome or headless shell. Check out api-service and email-service beside this repository, or name
their folders in API_SERVICE_DIR and EMAIL_SERVICE_DIR, and install the email-service's packages first.

  cd brand/source
  npm ci
  CHROME=/path/to/chrome node build.js

Banner: 1600 x 800, shown at 800 wide.
Colors: paper FFCDB8, ink 17121F, violet 5145DD.
Badges in the README: flat-square, label 17121F, value and logo FFCDB8.
avatar.png is the Daily Coding Problem organisation's avatar.
The Libre Franklin font is under the SIL Open Font License, in LibreFranklin-OFL.txt.

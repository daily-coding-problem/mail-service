<h1>
  <img src="brand/logo.svg" width="44" height="44" align="absmiddle" alt=""> Mail Service
</h1>

<p>
  <picture>
    <source media="(prefers-reduced-motion: reduce)" srcset="brand/banner.png">
    <img src="brand/banner.gif" width="800" alt="Mail Service returns a finished email for the problem you name, or for a random one.">
  </picture>
</p>

<p>
  <a href="src"><img src="https://img.shields.io/badge/Java%2022-code-FFCDB8?style=flat-square&labelColor=17121F&logo=openjdk&logoColor=FFCDB8" alt="Written in Java 22"></a>
  <a href="pom.xml"><img src="https://img.shields.io/badge/Spring%20Boot%203-server-FFCDB8?style=flat-square&labelColor=17121F&logo=springboot&logoColor=FFCDB8" alt="Runs on Spring Boot 3"></a>
  <a href="pom.xml"><img src="https://img.shields.io/badge/Maven-build-FFCDB8?style=flat-square&labelColor=17121F&logo=apachemaven&logoColor=FFCDB8" alt="Built with Maven"></a>
  <a href="Dockerfile"><img src="https://img.shields.io/badge/Docker-run-FFCDB8?style=flat-square&labelColor=17121F&logo=docker&logoColor=FFCDB8" alt="Runs in Docker"></a>
  <a href=".flox/env/manifest.toml"><img src="https://img.shields.io/badge/Flox-dev%20env-FFCDB8?style=flat-square&labelColor=17121F" alt="Developed and checked with Flox"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/PolyForm%20Shield%201.0.0-license-FFCDB8?style=flat-square&labelColor=17121F" alt="PolyForm Shield 1.0.0 license"></a>
</p>

Mail Service a modular service that sends emails to users.

## Table of Contents

- [Features](#features)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Configuration](#configuration)
- [Usage](#usage)
- [Test](#test)
- [License](#license)

## Features

- **API Endpoints**: Provides endpoints to send emails.
- **Database Integration**: Connects to a PostgreSQL database to obtain data.
- **Docker Support**: Can be run in a Docker container.
- **Logging**: Logs information to the console.

## Prerequisites

Before you begin, ensure you have met the following requirements:

- Docker and Docker Compose installed on your machine.
- Java 22 or higher installed on your machine.
- Maven installed on your machine.
- [PostgreSQL database](https://github.com/daily-coding-problem/database).

## Installation

**Clone the Repository**

```sh
git clone https://github.com/daily-coding-problem/mail-service.git
cd mail-service
```

**Install Dependencies**

```sh
mvn -ntp dependency:go-offline
```

**Setup Docker**

If you would like to use Docker, ensure Docker and Docker Compose are installed on your machine. If not, follow the installation guides for [Docker](https://docs.docker.com/get-docker/) and [Docker Compose](https://docs.docker.com/compose/install/).

**Build Docker Images**

```sh
docker compose build mail-service
```

**Create the Network**

```sh
docker network create dcp
```

## Configuration

**Environment Variables**

Create a `.env` file in the project root with the content found in the [`.env.example`](/.env.example) file.

**Service Token**

Set `DCP_SERVICE_TOKEN` to a long random secret, and set the same value for the api-service. Every route of this service except `GET /api/v1/mail/problem/random` (without `provide_solution=true`) requires the header `Authorization: Bearer <secret>`. When `DCP_SERVICE_TOKEN` is unset or blank, those routes refuse every request. This service sends the header on its calls to the api-service.

**Sender Address**

Set `DEFAULT_FROM_MAIL_ID` to the address the daily emails come from. When `ENVIRONMENT` is `test` or `production`, it must be an address on a domain [verified at Resend](https://resend.com/domains). While it is unset or blank there, `POST /api/v1/mail/send` sends nothing and answers `503` with a message naming the setting, unless the request carries its own `from` address. In `development`, an unset address falls back to Resend's test sender, `onboarding@resend.dev`.

**Sending and Retries**

`POST /api/v1/mail/send` answers `200` only after Resend has accepted the email. When Resend refuses it, cannot be reached or does not answer in time, the service tries up to `RETRY_MAX_ATTEMPTS` times in all (default `3`), waiting `RETRY_MAX_DELAY` milliseconds between tries (default `1000`). If every try fails, it answers `503` with the reason.

Every request for the same email, meaning the same sender, recipient, subject and content, carries the same [idempotency key](https://resend.com/docs/dashboard/emails/idempotency-keys). For 24 hours after Resend accepts an email, a retry or a repeated request therefore answers `200` without delivering a second copy, even when Resend's first answer was lost. After that, the same request delivers the email again.

**Unsubscribe Button**

When the email's HTML has a link marked `rel="unsubscribe"` with an `https` address, the email is sent with the [`List-Unsubscribe`](https://resend.com/docs/dashboard/emails/add-unsubscribe-to-transactional-emails) headers, so mail apps can show their own unsubscribe button for the same address. The email-service marks that link in every daily email, and takes its address from its own `REACT_APP_API_SERVICE` setting. While that address is not `https`, as on a developer's computer, the email is sent without the headers.

## Usage

Start the service with Docker:

```sh
docker compose up -d mail-service && docker compose logs -f mail-service
```

Or without Docker:

```sh
mvn spring-boot:run
```

## Test

Maven runs the tests and packages the project with Temurin 22. The tests start the service without a database or any outside service, using made-up values, so they make no paid or real calls. Run them with `mvn test`.

The check runs locally with Bellows, the local check runner the maintainers use, inside this repository's Flox environment. There are no hosted workflows. Anyone else can run the same build with `mvn clean package` on Java 22. Run the maintainers' check before each push:

```sh
bellows verify --repository daily-coding-problem/mail-service --base origin/main --profile local
```

## License

This project is licensed under the [PolyForm Shield License 1.0.0](https://polyformproject.org/licenses/shield/1.0.0/) -- see [LICENSE](LICENSE) for details.

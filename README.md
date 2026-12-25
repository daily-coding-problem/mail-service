# Mail Service

[![License: PolyForm Shield 1.0.0](https://img.shields.io/badge/License-PolyForm%20Shield%201.0.0-blue.svg)](https://polyformproject.org/licenses/shield/1.0.0/)

![Docker](https://img.shields.io/badge/-Docker-2496ED?style=flat-square&logo=Docker&logoColor=white)
![Linux](https://img.shields.io/badge/-Linux-FCC624?style=flat-square&logo=linux&logoColor=black)
![Java](https://img.shields.io/badge/-Java-007396?style=flat-square&logo=java&logoColor=white)
![Spring](https://img.shields.io/badge/-Spring-6DB33F?style=flat-square&logo=spring&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/-PostgreSQL-336791?style=flat-square&logo=postgresql&logoColor=white)
![Supabase](https://img.shields.io/badge/-Supabase-3ECF8E?style=flat-square&logo=supabase&logoColor=white)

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

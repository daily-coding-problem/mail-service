# Mail Service

A Spring Boot service (Java 22, Maven) that sends emails. See [README.md](README.md).

## Checks

There are no hosted workflows. Checks run locally with Bellows, inside this repository's Flox environment.

- Before each push, after committing:
  `bellows verify --repository daily-coding-problem/mail-service --base origin/main --profile local`
  (Maven build and tests on Temurin 22.)

# Contributing

Thanks for your interest in improving this project. Issues and pull requests are welcome.

## Getting started

Requirements: Java 21+ and Maven (or the included wrapper, if there is one).

```bash
git clone https://github.com/ibrahimbayramli/seldon.git
cd seldon
./mvnw verify -Dgpg.skip
```

## Good places to start

Look for issues labeled [`good first issue`](https://github.com/ibrahimbayramli/seldon/labels/good%20first%20issue). Some ideas:

- Support a new job mechanism (for example JobRunr or ShedLock) by adding a `JobSource` implementation.
- Add a UI translation: copy `src/main/resources/seldon/messages.properties` to `messages_<lang>.properties`.
- Improve the docs or add examples.

## Pull requests

1. For anything larger than a small fix, open an issue first so we can agree on the approach.
2. Keep each pull request focused on one change.
3. Add or update tests for behavior changes, and make sure `./mvnw verify -Dgpg.skip` passes.
4. Update the README if you change configuration properties or user-facing behavior.

## Reporting bugs

Please include the Java and Spring Boot versions, the steps to reproduce, what you expected and what happened. A minimal sample project helps a lot.

## Security issues

Please do not open a public issue for security problems. Use GitHub's private vulnerability reporting on the repository's **Security** tab instead.

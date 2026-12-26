# Contributing to PayStream

Start with a reproducible failure or a concrete use case. For journal changes, the easiest way to help is to add a small fictional input that exposes an edge case, then include a regression test.

## Local checks

Use a Java 21 JDK and Bash. The standalone checks require no credentials, database or broker.

```bash
bash scripts/test.sh
bash scripts/test-audit.sh
bash scripts/demo.sh
```

For API changes, also run `mvn -B -f spring-api/pom.xml test`. See [running with PostgreSQL and Kafka](spring-api/README.md#postgresql-and-kafka) for integration work.

## Reporting an issue or proposing a change

- Include the JDK version, the command, expected behavior and actual result. For an audit failure, supply the smallest synthetic TSV files that reproduce it.
- Keep pull requests focused. Explain the invariant or user behavior the change protects, and include a failing test that passes with the fix.
- Do not submit credentials, real transaction data, employer code or private logs. For a security issue, avoid posting the details publicly.
- Submit only code you have the right to contribute under the [MIT license](LICENSE).

[Audit file format](docs/journal-audit.md) · [Open issues](https://github.com/pushpak261/paystream/issues)

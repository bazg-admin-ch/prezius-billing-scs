# prezius-billing-scs

Prezius Billing manages fees and invoices for precious-metal analysis and hallmarking services at the Swiss Federal Office for Customs and Border Security. It connects order-related billing summaries with invoice workflows and financial integrations.

## Features

- Retrieve billing summaries and adjust analysis or hallmarking fees.
- Create manual invoice items.
- Search and cancel invoices.

## Build and usage

Use Java 25, Maven and Node.js 22 with npm. Run `mvn verify` from the repository root to build and test the modules. The Angular application is in `prezius-billing-ui`; its `package.json` provides build, test and development-server commands.

Builds require access to the configured artifact repositories. Configure database, messaging, authentication, order services and financial integration endpoints before starting the executable backend JAR. The published source does not include a complete deployment environment or invoice data.

## Contributions

This repository is published for transparency. We do not accept contributions from the public. See [CONTRIBUTING.md](CONTRIBUTING.md) for details.

## License

Licensed under the [Apache License 2.0](LICENSE).
See [third-party licenses](THIRD-PARTY-LICENSES.md) for dependency notices.

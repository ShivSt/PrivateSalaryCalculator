# Security policy

## Supported versions

Only the [latest release](https://github.com/ShivSt/PrivateSalaryCalculator/releases/latest)
receives fixes. Older releases are kept for their history but are not updated.

## Reporting a vulnerability

**Do not open a public issue for a security or privacy problem.**

1. Preferred: use GitHub's private vulnerability reporting - open the
   [Security tab](https://github.com/ShivSt/PrivateSalaryCalculator/security) and choose
   **Report a vulnerability**. The report is visible only to you and the maintainer.
2. If you cannot use GitHub, reach the maintainer through the repository's
   [Discussions](https://github.com/ShivSt/PrivateSalaryCalculator/discussions) or an
   issue, saying only that you have a security report and need a private channel. Do
   not include vulnerability details in a public thread - the maintainer will move the
   report to a private advisory.

Please include:

- the app version (`versionName`), release tag or commit,
- the device and Android API level,
- reproduction steps and the impact you expect (what an attacker gains, what data is
  exposed).

## What is in scope

- **The app and its privacy claims**: permissions, network access, stored data,
  backups, clipboard and share behavior, screenshot blocking and app-switcher previews.
- **The release pipeline**: signing, the published APK and its build provenance.
- **CI and the repository's supply chain.**

Out of scope: the accuracy of a tax figure for filing purposes (open a normal bug
issue), and vulnerabilities in third-party libraries that do not affect this app
(report them upstream).

## What to expect

- Acknowledgement within 7 days, best effort.
- A triage decision, and a fix or mitigation plan if the report is valid.
- Coordinated disclosure: a public advisory (and credit, unless you ask to stay
  anonymous) once a fixed release is out. Please give us reasonable time before going
  public.

## Verifying the app yourself

The app requests no permissions and cannot access the network; [Privacy by
design](docs/PRIVACY.md) explains how to verify that. Release APKs are signed with the
project's release key, and [Releasing](docs/RELEASING.md) documents the pipeline that
produces them.

## License note

This project is licensed under GPL-3.0-or-later (see [LICENSE](LICENSE)); the license
grants no warranty. A security report is still welcome and handled as described above.

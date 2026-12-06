# Security

## Reporting a vulnerability

Please report it through GitHub's private vulnerability reporting, so the details stay private until a fix is out:

https://github.com/ThePhaseless/Barber/security/advisories/new

Say which Barber version and which phone you used, and how to reproduce the problem.

## Supported versions

Fixes go into the latest release. Older versions get no separate fixes; the app's updater offers the latest one.

## What the app trusts

- GitHub's API and release downloads, over HTTPS. The updater asks `api.github.com` for the latest release of `ThePhaseless/Barber`, accepts only an APK whose URL starts with `https://github.com/ThePhaseless/Barber/releases/download/` (in any letter case, as GitHub names are case-insensitive), and compares the SHA-256 of the download with the digest GitHub publishes for that file. A release without a digest is ignored.
- The release key. Android refuses an update that is signed with another key than the installed app, and asks the user to confirm every installation. The release workflow compares the certificate of each APK it builds with the repository variable `BARBER_CERT_SHA256` and publishes nothing when they differ.

The key and its passwords are kept outside the repository, as GitHub Actions secrets. Only the signing job of the release workflow reads them. The Gradle build, which runs the code of plugins and dependencies, is a separate job without secrets. The signing job starts on a fresh runner, checks out no code, takes only the unsigned APK from the build and signs it with `apksigner`.

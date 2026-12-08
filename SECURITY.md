# Security Policy

## Supported versions

Security fixes are provided for the latest release.

## Reporting a vulnerability

Report vulnerabilities privately through GitHub Security Advisories:

https://github.com/timorpic/Zyvralis/security/advisories/new

Do not open a public issue for a security problem.

Include the affected version, Android version and device, reproduction steps, and the impact you observed. Do not include real subscription URLs, Age private keys, controller secrets or other credentials in the report; replace them with placeholders.

## Scope

- The Android app, `:core` Go bridge and the mihomo integration.
- The VPN service and controller exposure.
- Build and release workflows in `.github/workflows/`.

Issues in the upstream mihomo core should also be reported to
https://github.com/MetaCubeX/mihomo/security when the problem is not specific to Zyvralis.

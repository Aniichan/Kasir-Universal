# LICENSE RECOMMENDATION — Kasir Universal

Status: recommendation only. No `LICENSE` file has been added because the repository owner has not explicitly approved a license choice.

## Current repository state

- Repository: `Aniichan/Kasir-Universal` (public).
- Application code in this working copy appears to be owner-authored Kasir Universal code.
- No root `LICENSE`, `LICENSE.md`, `NOTICE`, or `COPYING` file was added during this mission.
- Without a license, public visibility does not automatically grant other people permission to copy, modify, redistribute, or use the code commercially. The owner keeps default copyright rights, but reuse terms remain unclear for contributors and users.

## Third-party dependencies observed

| Dependency | Use in app | License / terms to verify before distribution |
|---|---|---|
| AndroidX Core KTX 1.13.1 | AndroidX compatibility utilities | Apache License 2.0 |
| ZXing Core 3.5.3 | Barcode format support | Apache License 2.0 |
| Google Play Services Code Scanner 16.1.0 | ML Kit barcode scanning entry point | Google Play services / ML Kit terms; proprietary Google component, not relicensed by the app owner |
| JUnit 4.13.2 | Unit tests only | Eclipse Public License 1.0 for JUnit 4 |
| Kotlin / Android Gradle Plugin tooling | Build-time only | Apache License 2.0 for Kotlin and AGP components |

No license conflict was found that prevents the owner from choosing a permissive license for the owner's own application code. The Google Play Services Code Scanner remains governed by Google terms and must not be represented as covered by the app's chosen open-source license.

## Options for the owner

### MIT

Consequences:

- Very short and permissive.
- Allows commercial use, modification, redistribution, and sublicensing.
- Requires preserving copyright and license notice.
- Provides no patent grant.
- Best fit if the owner wants the simplest permissive license and does not care about patent language.

### Apache-2.0

Consequences:

- Permissive like MIT, but longer and more explicit.
- Allows commercial use, modification, redistribution, and sublicensing.
- Includes an express patent grant and patent retaliation clause.
- Requires preserving license, copyright, and NOTICE information when applicable; modified files should carry prominent change notices.
- Aligns well with AndroidX, ZXing, Kotlin, and AGP licensing.
- Best fit if the owner wants a permissive license with stronger legal clarity for an Android project.

### GPL-3.0

Consequences:

- Copyleft: distributed derivative works generally must be licensed under GPL-3.0 and corresponding source must be offered.
- Can restrict proprietary redistribution models.
- Combining GPL application code with proprietary Google Play Services components needs careful legal review before distribution; do not assume GPL is automatically compatible with every proprietary SDK distribution path.
- Best fit only if the owner intentionally wants strong copyleft and accepts the extra compliance burden.

## Recommendation

Recommended owner choice: **Apache-2.0** for the owner's Kasir Universal application code, if the owner wants the project to be reusable as open source.

Reasons:

- It matches the main Android ecosystem dependencies already used by the project.
- It permits commercial and private use while keeping attribution and change-notice obligations clear.
- It gives clearer patent language than MIT.
- It avoids GPL copyleft complications around proprietary Google Play Services components.

If the owner prefers maximum simplicity over patent clarity, **MIT** is also reasonable.

Do not add either license file until Alvvy explicitly approves the exact choice.

---
name: native-sdk-update
description: Update the plugin to a new native ia.de AppSDK version (Android + iOS) on its own branch. Bumps ANDROID_APPSDK_VERSION/IOS_APPSDK_VERSION in .env, tests against the newest published or pre-release (beta/rc) native build of that version, adapts the bridge to the native public API changes, builds the example app on both platforms and commits. Use when asked to update, bump or move the plugin to a native SDK version. The "Native SDK update (agent)" workflow runs it on the self-hosted runner.
---

# Native SDK update

Moves the plugin to native AppSDK `VERSION` (e.g. `2.11.0`). The plugin ships with the plain
`VERSION` in `.env`, but is tested against the newest native build of that version, which is
usually still a beta or release candidate. Its public API is the one the plugin will ship
with, so every API change must be handled now, not after the stable release.

## Inputs

- `VERSION` — target native version, `MAJOR.MINOR.PATCH`.
- Optional: the Android / iOS build to test against (a published version, or a ref in
  IA-SDK-Dev-Android / IA-SDK-Dev-iOS). Default: the newest build of `VERSION`.

In CI (`NATIVE_SDK_UPDATE_CI=1`) the workflow has already done steps 1–3 and exported:
`NATIVE_SDK_VERSION`, `NATIVE_SDK_PREVIOUS_VERSION`, `ANDROID_TEST_VERSION`/`_MODE`/`_REF`,
`IOS_TEST_VERSION`/`_MODE`/`_REF`, `DEV_ANDROID_DIR`, `DEV_IOS_DIR` and
`NATIVE_SDK_UPDATE_REPORT`. Start at step 4 and don't redo the earlier steps.

## Rules

- Never commit the test pins: the committed `.env` has `ANDROID_APPSDK_VERSION="VERSION"` and
  `IOS_APPSDK_VERSION="VERSION"`; the beta/rc/local versions live only in the working tree.
- Never commit the local SwiftPM patch (`.claude/skills/connect-local-spm`), `example/.secrets`,
  keystores, `key.properties`, generated docs or anything with a local path
  (`/Users/…`, `.cache/ia-native`). Stage files by path, never `git add -A` / `git add .`.
- Never push, open PRs or create tags; the workflow (or the developer) does that.
- Never print secrets or environment variables holding them.
- Run commands in the foreground and wait for them, builds included. In CI the run ends as
  soon as you end your turn, so finish every step first.
- Never publish a native build to mavenLocal under a plain release version such as `2.11.0`;
  local builds use the pre-release label (`2.11.0-rc.2`) or `VERSION-local.<sha>`. A fake
  `2.11.0` in `~/.m2` would shadow the real artifact later.
- The plugin mirrors the native SDKs; don't add behavior they don't have (see CLAUDE.md).
- Follow CLAUDE.md, including its Git rules (no AI attribution anywhere).

## Steps

1. **Branch.** From an up-to-date `develop`: `git switch -c chore/native-sdk-VERSION`.
   If that branch exists from an earlier attempt, start `chore/native-sdk-VERSION+N` (next
   free `N`) from `develop` instead; it supersedes the earlier one. Note the previous version from `.env`.
2. **Bump and commit `.env`.** Set both variables to `"VERSION"` and commit
   (`Native AppSDK VERSION`).
3. **Pick and wire the test builds** (working tree only):
   - `GH_TOKEN=… python3 scripts/ci/resolve-native-versions.py VERSION [--android X] [--ios Y]`
     prints `*_mode`, `*_version`, `*_ref` per platform.
   - `mode=published`: set that platform's variable in `.env` to `*_version`.
   - `mode=build`: check out the native repo at `*_ref`, then
     `PLATFORM=android|ios NATIVE_VERSION=<*_version> DEV_ANDROID_DIR=… DEV_IOS_DIR=… bash scripts/ci/build-native.sh`.
     It publishes Android to mavenLocal, or points the SwiftPM manifests at local
     XCFrameworks for iOS, and pins `.env`. The Android build needs the `STRAPI_*` /
     `CARDLINK_*` secrets in the environment (placeholders are enough to compile).
4. **Find the native API changes** between `NATIVE_SDK_PREVIOUS_VERSION` and the test refs.
   The native checkouts have the version tags (`git fetch --tags` if needed).
   - Android (`DEV_ANDROID_DIR`): `git diff <prev>..<ref> -- '*/api/*' '*/src/main/*/domain/model/*'`
     and the `changelog/*.md` fragments added in that range. The host-facing API is mostly
     `integrations/.../api/IaSdk.kt`, `IaSdkConfiguration`, `QaConfiguration`, listeners and
     the feature providers.
   - iOS (`DEV_IOS_DIR`): `git diff <prev>..<ref>` of the `public`/`open` declarations in
     IACore, IAIntegrations and the feature modules (skip tests, mocks and SwiftUI internals),
     `IACore/IACore/IASDK/`, and the IA-SDK-iOS `CHANGELOG.md` once the version is stable.
   - List every removed, renamed or re-typed symbol, and every new host-facing API.
5. **Adapt the plugin.**
   - Removed or renamed APIs that the bridge uses (Android under `android/` and
     `modules/*/android/`, iOS under `ios/` and `modules/*/ios/`): switch to the replacement,
     keep the plugin's public Dart API unchanged where possible, and note anything that has to
     change.
   - New host-facing native API in an area the plugin already proxies (a new `IaSdk`
     method, configuration option, model field, callback): proxy it as CLAUDE.md describes,
     on both platforms where the native SDKs have it. A member only one SDK has is
     documented as "Only supported on iOS/Android".
   - New fields of models the plugin maps (e.g. `Pharmacy+Flutter.swift`) go into the map.
   - QA options (`IaSdkConfigurationQa`) follow the existing pattern, the same in every wrapper:
     an option both native SDKs have (an iOS `QAFeature` case and an Android `QaConfiguration`
     field) is a `bool` field mapped to both, like `showTestPharmaciesInApofinder`. An iOS-only
     `QAFeature` case is an `IaSdkQaFeature` value (the iOS-only `features` set). An
     Android-only `QaConfiguration` field is its own field, noted "Only used on Android".
   - Update docs under `docs/` for any changed behavior.
6. **Build the example app on both platforms** and fix until both pass:
   - `cd example && flutter pub get && flutter build apk --debug --flavor demo`
   - `cd example && flutter build ios --simulator --debug --flavor demo`
   - If a build fails because of the native SDK itself (not the plugin), stop and report it.
7. **CHANGELOG.md** (`## Unreleased`): `Native SDK VERSION.` as its first line, and an entry
   per plugin API change (Added / Changed / Removed), in the existing style.
8. **Commit** the code changes by path, with messages like the repo's history
   (e.g. `fix: align wrapper with native 2.11.0 API`). The committed `.env` must still hold
   `VERSION` (check `git show HEAD:.env`).
9. **Report.** Write Markdown to `$NATIVE_SDK_UPDATE_REPORT` (default
   `native-sdk-update-report.md` in the system temp dir, never inside the repo):
   - the target version and the builds tested against (`*_version`, `*_mode`, `*_ref`);
   - the native API changes found, and for each, what the plugin does about it (or why
     nothing is needed);
   - the build results per platform;
   - open points for the reviewer (native bugs, APIs not proxied on purpose, follow-ups).

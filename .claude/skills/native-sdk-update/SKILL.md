---
name: native-sdk-update
description: Update the plugin to a new native ia.de AppSDK version (Android + iOS) on its own branch. Bumps ANDROID_APPSDK_VERSION/IOS_APPSDK_VERSION in .env, tests against the newest published or pre-release (beta/rc) native build of that version, adapts the bridge to the native public API changes, adds a demo-app test utility for every new API, builds the example app on both platforms and commits. Use when asked to update, bump or move the plugin to a native SDK version. The "Native SDK update (agent)" workflow runs it on the self-hosted runner.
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
`NATIVE_SDK_UPDATE_REPORT` and `NATIVE_SDK_QUALITY_CHECK`. Start at step 4 and don't redo the
earlier steps. A second agent then reviews the result (see "Review").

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
6. **Add a test utility in the demo app for every new or changed API**, so QA can try it in
   the deployed demo (`example/packages/demo/lib/`). Each one is a button, setting or log
   entry whose title names the feature:
   - a method: an `IaActionRow` in the matching section of `src/views/services_view.dart` (or
     `src/views/cardlink_view.dart`) that calls it and shows the result;
   - a configuration or QA option: a setting in `src/settings/startup_settings.dart`, shown in
     `src/views/startup_settings_view.dart` and passed in `ia_client_config.dart`, so it can be
     switched before the SDK starts;
   - a callback or event: an `ExampleEventLog` entry (Events tab), plus a choice in
     `src/testing/test_settings.dart` when the host answers it;
   - a screen, view or component: an entry in `src/views/screens_view.dart` or
     `src/views/components_view.dart`;
   - new fields of a model that an existing button returns (e.g. Get Pharmacy): check that the
     result shows them, otherwise extend the button.
   Follow the demo's structure and the shared widgets (`ia_example_shared`).
7. **Improve existing code** where it helps the update, in separate commits prefixed like the
   repo's history (`fix:`, `refactor:`, `docs:`):
   - bugs or platform mismatches in the code you touch, native APIs that are already proxied
     but mapped incompletely, outdated docs or comments, and TODOs in that area (for example
     an option the demo hardcodes instead of letting QA switch it);
   - keep the public API compatible unless it is wrong, and keep every change small and easy
     to review: no repo-wide reformatting, renames or rewrites;
   - list every improvement and its reason in the report.
8. **Build the example app on both platforms** and fix until both pass:
   - `cd example && flutter pub get && flutter build apk --debug --flavor demo`
   - `cd example && flutter build ios --simulator --debug --flavor demo`
   - If a build fails because of the native SDK itself (not the plugin), stop and report it.
9. **CHANGELOG.md** (`## Unreleased`): `Native SDK VERSION.` as its first line, and an entry
   per plugin API change (Added / Changed / Removed), in the existing style.
10. **Quality check.** Run `bash scripts/ci/quality-check.sh` (in CI the workflow's copy,
   `bash "$NATIVE_SDK_QUALITY_CHECK"`, which compares with the run's base branch) and fix what
   it reports. It checks `dart format` only in new files and in files that were formatted on
   the base: run `dart format` on those you changed, and leave the older unformatted files it
   lists as skipped as they are. Then review your own diff
   (`git diff origin/develop...HEAD` plus the working tree) against these rules and the native
   API changes: every new API proxied on both platforms where the SDKs have it, each with its
   demo test utility, docs updated, nothing unrelated. In CI a second agent reviews it again
   after you (see "Review" below) and the workflow runs the quality check as a gate.
11. **Commit** the code changes by path, with messages like the repo's history
   (e.g. `fix: align wrapper with native 2.11.0 API`). The committed `.env` must still hold
   `VERSION` (check `git show HEAD:.env`).
12. **Report.** Write Markdown to `$NATIVE_SDK_UPDATE_REPORT` (default
   `native-sdk-update-report.md` in the system temp dir, never inside the repo):
   - the target version and the builds tested against (`*_version`, `*_mode`, `*_ref`);
   - the native API changes found, and for each, what the plugin does about it (or why
     nothing is needed);
   - a table of every new or changed wrapper API: the API, the change in the wrapper, and its
     test utility in the demo (tab or section, and the button or setting title);
   - the improvements to existing code, each with its reason;
   - a `## Checks` section: the quality check result and the build results per platform (the
     `## Quality check` section belongs to the review agent);
   - open points for the reviewer (native bugs, APIs not proxied on purpose, follow-ups).

## Review (the quality check agent in CI)

After the update agent, the workflow starts a second agent with a fresh context to review the
branch like a strict reviewer and fix what is wrong. When you are that agent:

1. Read the report and `git diff <base>...HEAD`. Check the native API changes yourself (step 4)
   rather than trusting the report.
2. Check that:
   - every host-facing native API change is handled: proxied on both platforms where the SDKs
     have it, or the report explains why not;
   - every new or changed wrapper API has a demo test utility (step 6) that calls it with
     sensible arguments and shows the result or the effect;
   - mappings match the native types (names, nullability, units, enum values) on both
     platforms, and follow the existing patterns (QA options included);
   - docs and the CHANGELOG match the code;
   - the rules above hold (no test pins, local paths or secrets; Git rules of CLAUDE.md);
   - improvements are small, correct and listed; nothing unrelated changed.
3. Fix what you find in new commits (e.g. `fix: review of the native 2.11.0 update`), then
   rerun the quality check and the builds your fixes affect (step 8).
4. Append a `## Quality check` section to the end of the report: what you checked, what you fixed (with
   the commits), and what is left for the human reviewer. Don't rewrite the rest of the report,
   except to correct statements that are wrong.

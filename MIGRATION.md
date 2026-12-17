# iNullGram migration track

This branch is the safe migration workspace. The existing `main` branch is preserved.

## Target deliverables

The project is being split into two independently installable Android applications:

- **iNullGram** — an unofficial Telegram client based on Telegram's Android client source, with iNullGram branding and UI changes.
- **iNull Keyboard** — a standalone Android input-method app with its own application ID, launcher/settings activity, IME service, resources, and APK output. It must remain usable in other apps without iNullGram installed.

## Telegram client base

The official Android source repository is now:

- https://github.com/TelegramMessenger/Telegram-Android
- Default branch: `master`
- License: GNU GPL v2

The former `DrKLO/Telegram` repository redirects to this repository. The official README requires a separately obtained Telegram `api_id`, Firebase configuration for push notifications, and local signing configuration for release builds. Never commit private credentials, signing keys, or Firebase private configuration.

## Migration sequence

1. Import/fork the complete upstream repository, including required submodules, into a dedicated integration branch/repository. Do not try to recreate the Telegram client by adding a small library to the current Compose demo.
2. Build the untouched upstream client first and record a successful baseline build.
3. Apply iNullGram package identity, branding, icons, colors, typography, RTL/Persian localization, and the requested visual redesign while preserving Telegram networking, authorization, chats, media, calls, notifications, storage, and security behavior.
4. Move the existing keyboard implementation into a separate Android application module/repository. Give it an independent application ID and its own CI artifact.
5. Build and test both APKs independently. Do not call the client Telegram-connected until login and live message exchange have been tested against Telegram.

## Current status

- The previous Compose prototype remains on `main`; it is not a Telegram-connected client.
- Branch `telegram-base-migration` is the migration workspace.
- The upstream repository has been identified, but its full source tree and submodules have **not** yet been imported into this repository.
- No separate keyboard APK has been built yet.
- No live Telegram authorization or messaging test has been completed.

## Licensing and identity

The upstream Android client is GPL-2.0. Any distributed derivative must comply with that license, including providing corresponding source and retaining required notices. The app must be clearly identified as an unofficial client and must not use Telegram's standard logo as its own branding.

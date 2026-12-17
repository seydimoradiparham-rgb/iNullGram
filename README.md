# iNullGram

An Android Telegram client built with Kotlin and Jetpack Compose, aiming to recreate the visual language and interaction patterns of the latest Telegram for iOS through an independent implementation.


## Latest implementation notes

- Added a Telegram sign-in screen preview from Settings.
- The phone-number action is intentionally disabled until the official TDLib Android Java bindings and matching native libraries are packaged.
- The keyboard includes English and Persian layouts, two symbol pages, categorized emoji, recent emoji history, SVG controls, and a context-aware built-in suggestion list.
- Keyboard behavior includes sentence capitalization, Caps Lock, numeric/password-aware layouts, editor-specific Return actions, Unicode-aware deletion, clipboard paste, and a hide-keyboard control.
- Keyboard preferences include persistent language selection, optional haptic feedback, and theme synchronization with the app.
- Sample contacts, chats, and call history remain local preview data; they are not fetched from a Telegram account.

## Product direction

- Native Android application using Kotlin + Jetpack Compose.
- Real Telegram account connectivity planned through the official TDLib client library.
- iOS-inspired chat list, conversation view, navigation, settings, and polished light/dark themes.
- In-app Dynamic Island-inspired status element (visual UI only).
- Theme selection inside iNullGram settings: System, Light, and Dark.
- Original project code and UI assets; no proprietary Telegram or Apple source assets are copied.

## Current implementation

- Main app shell with Chats, Contacts, Calls, and Settings tabs.
- Persistent System / Light / Dark theme preference.
- Chat list and contacts search using local demo data.
- Conversation screen with a local message composer preview.
- Dedicated Android input method: iNull Keyboard, with English, Persian, numeric, and two symbol layouts.
- Categorized emoji panel with locally stored recent emoji.
- Clipboard paste shortcut, hide-keyboard control, optional haptic feedback, and persistent keyboard language.
- SVG keyboard icons, key press ripple feedback, and app-theme synchronization.
- Custom launcher icon and keyboard-aware activity resizing.
- In-app keyboard picker shortcut and a tappable Dynamic Island-inspired status capsule.
- Android CI workflow that builds a debug APK.

**Important:** The current chat list and messages are demo/local UI data. Telegram login, cloud synchronization, media transfer, real call history, notifications, and production account security are not connected yet. The keyboard suggestion list is a small built-in dictionary, not an on-device AI prediction engine. The keyboard, launcher artwork, and chat/contact data are early prototypes and still need device-level usability testing.

## TDLib integration

TDLib is Telegram's cross-platform client library. It provides native Java bindings through JNI and handles networking, encryption, local storage, and asynchronous updates. The Android integration will use native binaries packaged for supported Android ABIs, then connect the Compose UI through a repository layer.

Official references:
- TDLib documentation: https://core.telegram.org/tdlib/docs/
- TDLib Android build example: https://github.com/tdlib/td/tree/master/example/android
- TDLib source: https://github.com/tdlib/td

No API credentials or user session data should be committed to this repository. Credentials and local encryption keys must be handled securely at runtime.

## Build

Open the repository in a recent stable Android Studio release, allow Gradle sync, then run the `:app` configuration on an Android device or emulator.

GitHub Actions also builds a debug APK on pushes and pull requests to `main`.

## License and trademarks

Project code is provided for development and experimentation. Telegram and Apple names and trademarks belong to their respective owners.


### Latest keyboard additions
- Left/right cursor navigation controls in the keyboard footer
- Clearable recent emoji history
- Scrollable emoji panel for smaller screens
- Long-press globe to open Android keyboard selection
- Keyboard resets to the alphabet layout when a new input session starts
- In-app keyboard test field in Settings with shortcut tips

- Dedicated SVG assets for left/right cursor navigation and the Return key

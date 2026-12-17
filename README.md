# iNullGram

An Android Telegram client project focused on reproducing the Telegram for iOS interaction and visual language, using original implementation and assets.

## Product direction
- Android application written in Kotlin + Jetpack Compose.
- Telegram account connectivity planned through TDLib.
- iOS-inspired chat list, conversation, navigation, settings, and light/dark themes.
- In-app Dynamic Island-style status surface (visual UI only).
- Theme selection inside iNullGram settings: System, Light, Dark.

## Reference target
As of 17 December 2026, the App Store listing reports Telegram for iOS **13.5.1** (released 14 December 2026). The official iOS design direction includes Liquid Glass-style translucent surfaces. These are design references, not copied Telegram/Apple source assets.

## Build
Open this repository in Android Studio (recent stable version) and let Gradle sync. Run the `:app` configuration on an Android device or emulator.

## Current status
The initial commit establishes the Compose app shell and visual prototype. TDLib authentication, message synchronization, media transfer, calls, and push notifications are not yet implemented. A production TDLib integration requires native Android TDLib binaries and secure API credentials.

## Keyboard note
An app cannot restyle Android's system keyboard from inside itself. The project can provide an iOS-style in-app keyboard panel, or a separate optional Android IME in a later phase. The system keyboard remains controlled by the user's selected input method.

## License
Project code is provided for development and experimentation. Telegram and Apple names and trademarks belong to their respective owners.

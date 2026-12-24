# SafeSlot - Simple Everyday Password Manager

**An offline Android password manager for people who do not want to learn a password manager.** Everything is encrypted on the phone with your app lock password or fingerprint, there are no ads, no subscription and no account, and the app declares no internet permission, so it cannot send your data anywhere.

**[Download the latest APK (SafeSlot 1.0.0)](https://github.com/tejavision/SafeSlot/releases/latest/download/SafeSlot-1.0.0.apk)** - open it on an Android phone and install; Android asks once to allow installs from this source. It is a direct download, not a Play Store release.

There are no screenshots here yet. What you get is a lock screen, a searchable list of entries, and an editor with free-form slots, in a light and a dark theme.

## What Makes It Flexible
Every saved item supports **multiple flexible slots** (fields), so you can store anything:
- **Social Media** (Instagram, WhatsApp, Facebook, etc.)
- **Email & Work** (Gmail, Outlook, Slack, etc.)
- **Banking & UPI** (Bank Login, PIN, Card, IFSC, Customer ID)
- **Shopping & Food** (Amazon, Flipkart, Swiggy, Zomato)
- **Streaming & Games** (Netflix, Spotify, YouTube, Steam)
- **Wi-Fi & Devices** (Home Wi-Fi, Router, Phone/Laptop PIN)
- **IDs & Notes** (Passport, License, Locker Code, Notes)
- **Custom** — tap **+ Add Slot** to add as many extra fields as you want!

Your data is protected automatically in the background (encrypted on your phone with your app lock password + optional fingerprint).

## Download the app

Latest signed APK: [SafeSlot 1.0.0](https://github.com/tejavision/SafeSlot/releases/latest/download/SafeSlot-1.0.0.apk)

Open that link on the phone and install it (Android will ask you to allow installs from this source).

## Build it yourself

Requirements: JDK 17 and the Android SDK with platform 35 and build-tools 35.0.0.

    ./gradlew assembleRelease

Release builds are signed when `keystore.properties` is present in the project root:

    storeFile=signing/safeslot-release.jks
    storePassword=...
    keyAlias=safeslot
    keyPassword=...

That file and the keystore are not in this repository. The signing key is kept separately so updates
install over an existing copy of the app. Without it, `assembleRelease` still builds, unsigned.

On a low-memory machine add `-Psafeslot.noMinify=true` to skip R8 shrinking and get a faster build.

## Project layout

- `app/src/main/kotlin/com/safeslot/app/MainActivity.kt` - all screens (lock, list, edit, generator, backup)
- `app/src/main/kotlin/com/safeslot/app/data/SlotStore.kt` - encrypted storage (PBKDF2 + AES-256-GCM)
- `app/src/main/kotlin/com/safeslot/app/data/SimpleGenerator.kt` - password and PIN generator
- `app/src/main/kotlin/com/safeslot/app/model/Models.kt` - categories, slots and entries
- `app/src/main/kotlin/com/safeslot/app/ui/SafeSlotTheme.kt` - light and dark palettes

No internet permission is declared, so the app cannot send anything off the phone.

## Feedback

Found a bug, or a field type that is missing from the slots? [Open an issue](https://github.com/tejavision/SafeSlot/issues/new) and say what phone and Android version you are on.

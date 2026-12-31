# RemoteHub for Android

An Android app that controls my home Windows PC and NAS from my phone. It is the phone version of [RemoteHub for macOS](https://github.com/cotton90/RemoteHub).

<p>
  <img src="docs/screens/phone-cover-2026-12-07-redesign.png" width="260" alt="Main screen">
  <img src="docs/screens/cover-online-dark.png" width="260" alt="Main screen in dark mode">
</p>

On a foldable's inner screen, the status panel opens beside the controls:

<img src="docs/screens/inner-comfy-status-light.png" width="540" alt="Wide layout with the status panel">

## Features

- **Power:** wake the PC with Wake-on-LAN, then sleep, restart, or shut it down over SSH.
- **Sleep timer:** put the PC to sleep after a set time.
- **Live status:** connection, CPU, and memory.
- **NAS:** see if it is on, and wake it through the home router.
- **Remote desktop:** open the PC's screen in the Windows App.
- **Connection check:** tests each step and shows where it fails.
- **App lock:** open the app with a fingerprint or the phone's screen lock.

## How it works

- The app connects to the PC over [Tailscale](https://tailscale.com) and sends commands over SSH.
- Each phone creates its own Ed25519 SSH key. The key is encrypted with the Android Keystore, so copying the file is not enough to use it.
- Layouts adjust to phone and foldable screens.

## Build

Needs JDK 17 and the Android SDK (API 35). Runs on Android 10 or later.

```sh
./gradlew assembleDebug
```

Set your own PC, NAS, and router addresses in Settings.

## Notes

- Built with Kotlin and Jetpack Compose, with help from AI coding tools (Claude).
- The app's interface and code comments are in Korean.
- This is a personal project made for my own setup.

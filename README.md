# Notes

A notes app for Android that keeps everything on the phone. Kotlin, Jetpack Compose, Room. The interface is in Czech.

- Notes save as you type. You can search and pin them.
- Pull the list down to open private notes, unlocked with a fingerprint or face.
- The app has no internet permission and backups are off.

## How private notes are protected

- Title and text are encrypted with AES-256-GCM. Only the time of the last edit and the pin stay readable.
- The data key is wrapped by a master key in the Android Keystore, which can only be used after a biometric check (`BiometricPrompt` with a `CryptoObject`).
- The app drops the data key when you leave the section or the app.
- Screenshots and the preview in recent apps are blocked in the private section.
- When the biometrics on the phone change, the key is invalidated and private notes are lost for good. That is intentional.

This protects a lost phone or copied files. It does not protect against someone reading the memory of an unlocked app on a rooted device.

## Build

You need JDK 17 and the Android SDK.

```powershell
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

# MOD MUSIK — Cyber Audio Experience

Android music player starter project with a modern cyberpunk interface.

## Features
- Plays audio files selected by the user from their device.
- Playlist built from selected local audio files.
- Play, pause, previous, next, and seek controls.
- Search within the imported playlist.
- Animated cyber visualizer and neon player UI.
- No bundled copyrighted songs and no hidden network playback.

## Build APK with GitHub Actions
1. Create a new GitHub repository.
2. Upload all files in this project to the repository root.
3. Open the **Actions** tab and enable workflows if GitHub asks.
4. Run **Build MOD MUSIK APK** using **Run workflow** (or push to `main`).
5. Open the completed workflow run and download the `mod-musik-debug-apk` artifact.
6. Extract the ZIP to get `app-debug.apk`.

## Build locally
Requires Android SDK and JDK 17:
```bash
gradle assembleDebug
```
APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## Notes
- The app uses Android's document picker. Choose audio files you own or have permission to use.
- The project does not include commercial songs. Add your own legally obtained music from inside the app.
- Debug APK is for testing. A release APK should be signed before public distribution.

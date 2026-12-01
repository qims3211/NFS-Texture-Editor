# NFS Texture Editor for Android — 0.1.0-alpha

Native Android prototype. No Windows emulator, Wine, or Winlator is used.

## Current scope
- Android Storage Access Framework file picker
- Read-only file inspection
- DDS header detection (dimensions, FourCC/pixel format, mip count)
- Basic TPK/BIN signature and metadata reporting
- Does not alter selected files

## Important limitations
This is an initial shell/prototype, **not yet a replacement for NFS TexEd**.
It does not yet decode EA HUFF, parse TPK texture dictionaries, map Body vinyl IDs,
import DDS into NFS containers, or rebuild compressed archives. Those require
format-specific implementations and round-trip tests against real game files.

## Build locally
Requires JDK 17+, Android SDK Platform 35, and Gradle 8.9.
Open this folder in Android Studio and let Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).

## Build an APK from an Android phone using GitHub Actions
1. Create a GitHub account and a new repository.
2. Upload the **contents** of this project ZIP to the repository root (not the ZIP file itself).
3. Use the `main` branch.
4. Open the repository's **Actions** tab.
5. Select **Build Android APK** from the workflow list.
6. Tap **Run workflow** and wait for the build to finish.
7. Open the completed workflow run. Under **Artifacts**, download `nfs-texture-editor-debug-apk`.
8. Extract the downloaded artifact ZIP. Install `app-debug.apk` on Android. If Android asks, allow installation from that browser/file manager.

The workflow builds a debug APK, which is suitable for testing and can be installed manually.
It is not a Play Store release package.

## Workflow file
`.github/workflows/android-apk.yml` builds on pushes to `main` and can also be started manually.

## Roadmap
1. DDS decoder/encoder and preview
2. TPK parser and index browser
3. EA HUFF decompressor/compressor with round-trip tests
4. Texture replacement preserving entry IDs and mipmaps
5. NFS game-specific adapters and validation
6. Export rebuilt BIN/TPK with automatic backup

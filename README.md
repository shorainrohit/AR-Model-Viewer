# AR Model Viewer — Native ARCore Edition

This repository now contains a native Android AR implementation in **`android-native/`**. The previous Expo/WebView project is retained at the repository root for reference; the APK workflow builds the native project.

## What the native app does

- Imports a self-contained GLB from Android storage.
- Includes a known-good signature-orange test box.
- Opens a live ARCore camera scene.
- Detects horizontal floor/table planes.
- Uses a screen tap to hit-test a detected plane and create an ARCore world anchor.
- Replaces the existing placement when another valid plane is tapped.
- Preserves the GLB node hierarchy, authored local rotation and exported scale: the app does not apply an extra rotation or normalize the model to a different size.
- Includes placement reset and tracking-status messages.

## Build it

Requirements: Android Studio with JDK 21, Android SDK Platform 37, and an ARCore-compatible Android phone for device testing.

1. Open the **`android-native`** folder in Android Studio.
2. Let Gradle sync.
3. Connect an ARCore-compatible Android phone and allow camera access.
4. Run the `app` configuration.

The GitHub Actions workflow builds a release APK on pushes to `main` and uploads it as the `ar-model-viewer-native-apk` artifact.

## Use it

1. Install the APK.
2. Start with the bundled orange test box or choose a local `.glb` file.
3. Tap **Place model in AR**.
4. Move the phone slowly until ARCore detects horizontal planes.
5. Tap the floor/table where the model should be placed.
6. Walk around it. The model is attached to an ARCore world anchor rather than the camera.
7. Tap **Reset placement** to remove it and place again.

## Model preparation notes

- The first native milestone accepts self-contained `.glb` files. Multi-file `.gltf` bundles are not yet part of this import flow.
- glTF/GLB scene transforms are preserved by the renderer. Export the desired Maya object orientation into the GLB; avoid applying a second app-side rotation.
- glTF uses metres. Export the asset at the intended real-world size if it should appear at 1:1 scale.
- PBR material and texture support comes from SceneView/Filament.

## Dependencies and licensing

- [SceneView](https://github.com/SceneView/sceneview): Apache-2.0; wraps ARCore and Filament.
- [Google ARCore](https://developers.google.com/ar): runtime service for world tracking, plane detection and anchors.
- Android Jetpack Compose: AndroidX libraries.

No paid SDK or paid AR service is required. AR tracking quality still depends on phone compatibility, lighting, visible room features and uninterrupted camera tracking.

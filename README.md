# AR Model Viewer for Android - Complete Setup Guide

## 📱 Overview
This is a React Native + Expo + AR app that lets you view 3D models in Interactive AR with camera tracking. Clean minimal UI, handles large MB files, uses limited resources.

## 🚀 Quick Setup Steps

### Step 1: Install Node.js & Expo
You'll need Node.js installed on your computer:
- Download: https://nodejs.org/
- Verify: `node -v` should show v18+

### Step 2: Install Expo CLI
```bash
npm install -g expo-cli
# Or using yarn: yarn global add expo-cli
```

### Step 3: Install Dependencies
```bash
cd ar_app
npm install
```

### Step 4: Connect Android Device
- Enable Developer Options on your Android phone
- Enable USB Debugging
- Connect via USB cable
- Accept the RSA key prompt on your phone

### Step 5: Start the Development Server
```bash
npm start
```

### Step 6: Run on Android
Press **'a'** in the terminal, or scan the QR code with the Expo Go app:
1. Install "Expo Go" from Google Play Store
2. Open the app and scan the QR code
3. The AR app will load!

## 📦 Building the Final .APK

### Option A: Quickest (Using Expo)
```bash
cd ar_app
expo build:android -t apk
```
This will:
- Create a signed APK in the Expo dashboard
- You'll get an email with the download link
- No local Android Studio required!

### Option B: Using Android Studio (Full control)
1. Open Android Studio
2. Open the `ar_app` folder as a project
3. Wait for Gradle sync
4. Connect your Android device
5. Click **Run > Run 'app'** (green play button)
6. OR: Build > Build Bundle(s) / APK(s) > Build APK(s)

### Option C: Single Command (Headless)
```bash
cd ar_app
eas build -p android --type apk
```
This uses Expo's build service and requires an EAS account (free to sign up).

## 🎯 How to Use the App

### Basic Controls:
1. **Point camera at horizontal surface** (table, floor, desk)
2. **Tap the screen** to place the 3D model
3. **Drag with one finger** to rotate the model
4. **Pinch/spread** to scale the model
5. **Long-press** to reset model position

### Loading Your Own 3D Models:
1. Replace the `MODEL_EXAMPLE_URL` in `.env` with your model URL
2. Supported formats: `.glb`, `.gltf`, `.obj`, `.fbx`
3. **Recommended**: Keep models under 50MB for smooth performance
4. Models should be centered at (0,0,0) in their local space

### Performance Tips:
- **Large files** (over 100MB): May cause slow loading or crashes
- **Optimized models**: Use glTF format with merged meshes
- **Low poly**: Prefer models with <100,000 triangles
- **Texture size**: Keep textures under 2K resolution
- The app automatically limits resource usage

## 📁 Project Structure
```
ar_app/
├── App.js          # Main AR scene and UI
├── styles.js       # Clean minimal UI styles
├── package.json    # Dependencies (Expo + AR + Three.js)
├── .env            # Configuration (model URLs, settings)
└── README.md       # This file
```

## 🛠️ Technologies Used
- **React Native** - Mobile UI framework
- **Expo** - Development and build tools
- **expo-ar** - ARCore/ARKit integration
- **expo-gl** - OpenGL ES for 3D rendering
- **Three.js** - 3D library for model loading and scene management
- **GLTF/GLB format** - Efficient 3D model format

## ⚠️ Known Limitations
- Requires ARCore-enabled Android device (Android 7.0+, Google Play Services for AR)
- Very large models (>100MB) may cause performance issues
- iOS support requires separate configuration
- Complex shaders/materials may not translate perfectly from some 3D software

## 🆘 Need Help?
- Check: `expo doctor` for environment issues
- Docs: https://docs.expo.dev
- AR docs: https://docs.expo.dev/guides/ar-view/
- Model format guide: https://threejs.org/docs/#manual/en/loaders/GLTFLoader

## 📄 License
This project is open source. Feel free to modify and use for your own 3D models!
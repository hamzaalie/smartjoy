# SmartJoy — Android App

Kotlin + Jetpack Compose Android app for the SmartJoy FYP. This scaffold implements
**Module 7.1: User Authentication** (Firebase Authentication + Firestore user profiles).

## Project structure

```
app/src/main/java/com/smartjoy/app/
  MainActivity.kt          # Nav host: login -> register -> profile
  auth/
    AuthViewModel.kt        # Firebase Auth + Firestore logic
    AuthUiState.kt          # UI state + UserProfile model
    LoginScreen.kt
    RegisterScreen.kt
    ProfileScreen.kt
  ui/theme/                 # Compose color scheme + theme
```

The Gradle project (wrapper, build scripts) was verified to compile
(`./gradlew :app:compileDebugKotlin` succeeds) against Android SDK 35 / minSdk 26.

## Required setup before first run

### 1. Create the Firebase project
1. Go to the [Firebase Console](https://console.firebase.google.com) and create a new project (e.g. `SmartJoy`).
2. Add an Android app with package name **`com.smartjoy.app`**.
3. Download the generated **`google-services.json`** and place it at:
   `app/google-services.json` (this file is gitignored — each dev keeps their own).
4. In the Firebase Console, enable:
   - **Authentication → Sign-in method → Email/Password**
   - **Firestore Database** (start in test mode for development)

### 2. Open in Android Studio
- Open the `SmartJoy` folder as a project (not the `app` subfolder).
- Let Gradle sync (it will use the wrapper already configured, Gradle 8.7 / AGP 8.5.2).
- Run on an emulator or device (minSdk 26 / Android 8.0+).

## What's implemented
- Register (name, email, password) → creates Firebase Auth user + Firestore `users/{uid}` doc
- Login (email, password)
- Profile screen showing name/email, with logout
- Auto-navigation based on auth state (persists across app restarts via `FirebaseAuth.currentUser`)

## Not yet implemented (other modules from the proposal)
Smart Navigation, Wearable Child Tracking, Danger Zone Alerts, AI Animal Recognition, Interactive Quiz.

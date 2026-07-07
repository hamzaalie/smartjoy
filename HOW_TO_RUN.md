# How to Run SmartJoy

This is an Android app (Kotlin + Jetpack Compose) with Firebase Authentication and Firestore.
Follow these steps to get it running on your machine.

## 1. Prerequisites

- **Android Studio** (latest stable) — [download here](https://developer.android.com/studio)
  - This includes the Android SDK and an emulator. During first install, let it install SDK Platform 35 and an emulator image.
- A Google account (to create your own free Firebase project)

## 2. Clone the project

```
git clone https://github.com/hamzaalie/smartjoy.git
```

Open the `smartjoy` folder in Android Studio (File → Open → select the folder, **not** a specific file).
Let Gradle sync automatically — it may take a few minutes the first time (downloads Gradle 8.7 + dependencies).

## 3. Set up your own Firebase project

The app won't build without a `google-services.json` file (it's not included in the repo since it contains
project-specific keys). You need your own free Firebase project — takes about 5 minutes:

1. Go to [console.firebase.google.com](https://console.firebase.google.com) → **Create a project**.
   - Name it anything (e.g. "SmartJoy"), accept terms, continue through the wizard (Analytics is optional, can skip).
2. Once created, click **"+ Add app"** → choose **Android**.
   - **Android package name**: `com.smartjoy.app` (must match exactly)
   - App nickname: optional
   - SHA-1: leave blank for now
   - Click **Register app**
3. **Download `google-services.json`** and place it at:
   `smartjoy/app/google-services.json`
4. Back in the Firebase console, enable the two services the app uses:
   - **Build → Authentication → Get started → Sign-in method tab → enable "Email/Password"**
   - **Build → Firestore Database → Create database → pick a location → start in Test mode**
5. (Recommended) Replace the default Firestore rules with the locked-down ones in this repo:
   - Open `firestore.rules` in this project, copy its contents
   - In the Firebase console: **Firestore Database → Rules tab** → paste → **Publish**

## 4. Run the app

- In Android Studio, create or select a device:
  - **Emulator**: Tools → Device Manager → create a virtual device (e.g. Pixel 6, API 34+)
  - **Physical phone**: enable Developer Options + USB debugging, plug in via USB
- Click the green **Run ▶** button (or `Shift+F10`).
- The app should install and launch, showing the SmartJoy login screen.

## 5. Try it out

- Tap **"Don't have an account? Register"**, sign up with a real email you can check.
- You'll be asked to verify your email (check your inbox for the Firebase verification link).
- After clicking the link, go back to the app and tap **"I've Verified, Continue"**.
- You'll land on the Profile screen — try editing your name, logging out, and logging back in.
- "Forgot password?" on the login screen sends a real password-reset email too.

## Troubleshooting

- **"File google-services.json is missing"** during build → you skipped step 3.3, the file must be at `app/google-services.json`.
- **Gradle sync fails / can't find SDK** → Android Studio should prompt you to install missing SDK components; accept it. If not, go to File → Settings → Languages & Frameworks → Android SDK and confirm SDK Platform 35 is installed.
- **Verification/reset emails not arriving** → check spam folder; Firebase sends from `noreply@<your-project>.firebaseapp.com`.

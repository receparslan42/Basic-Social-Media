# Basic Social Media (Android • Kotlin • Firebase)

A minimal social media app built with Kotlin and Android. Users can register and sign in with email/password, create posts with optional images and comments, browse a real-time feed, log out, and permanently delete their accounts. Firebase powers auth, database, and storage.

- Package: `com.receparslan.basicsocialmedia`
- Min SDK: 24
- Target/Compile SDK: 36
- Kotlin: 2.2.21 (JVM toolchain 21)
- Android Gradle Plugin: 8.13.1

## Features
- Email/password authentication (Firebase Auth)
- Create posts with text and optional image upload (Firebase Storage)
- Real-time feed ordered by server timestamp (Cloud Firestore)
- Account logout and full account deletion with re-authentication
- Network connectivity check with a blocking prompt
- Modern UI with Material and ViewBinding

## Tech Stack
- Kotlin, AndroidX, Material Components
- Firebase: Auth, Cloud Firestore, Storage, Analytics (BOM `34.6.0`)
- Image loading: Picasso
- View Binding enabled

## Project Structure
- `app/src/main/java/com/receparslan/basicsocialmedia`
  - `views/`: `LoginActivity`, `RegisterActivity`, `MainActivity`, `PostActivity`
  - `adapter/`: `RecyclerAdapter` for the feed
  - `models/`: `Post` model
  - `helpers/`: `Internet` connectivity helper
- `app/src/main/res/layout`: `activity_*.xml`, `recycler_row.xml`
- `app/src/main/AndroidManifest.xml`: Activities and permissions

## Requirements
- Android Studio (latest)
- JDK 21 (project uses JVM toolchain 21)
- An Android device/emulator (API 24+)
- Firebase project with Email/Password Auth, Cloud Firestore, and Storage enabled

## Setup
1. Clone the repository and open in Android Studio.
2. Ensure you have a Firebase project. Download your `google-services.json` and place it in `app/`.
   - This repo already contains a `google-services.json`. Replace it with your own if you are forking.
3. In Firebase Console:
   - Enable Authentication: Email/Password
   - Create a Cloud Firestore database
   - Enable Cloud Storage
4. (Optional) Adjust Firestore/Storage rules for development. Example permissive rules (DO NOT use in production):

   Firestore rules
   ```
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /{document=**} {
         allow read, write: if request.auth != null;
       }
     }
   }
   ```

   Storage rules
   ```
   rules_version = '2';
   service firebase.storage {
     match /b/{bucket}/o {
       match /{allPaths=**} {
         allow read, write: if request.auth != null;
       }
     }
   }
   ```

## Build & Run
- Android Studio: Sync Gradle and press Run to deploy `app`.
- Windows PowerShell (CLI):

```powershell
# From repo root
./gradlew.bat clean assembleDebug

# Install on connected device (if you have adb on PATH)
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Notes
- Android 13+ uses the Photo Picker (no storage permission).
- Android 12 and below requests `READ_EXTERNAL_STORAGE` when picking from gallery.

## Screenshots

| Home Page                                                             | Add Post Screen                                                               | Login Screen                                                            | Register Screen                                                               |
|-----------------------------------------------------------------------|-------------------------------------------------------------------------------|-------------------------------------------------------------------------|-------------------------------------------------------------------------------|
| <img src="screenshots/home_screen.jpg" alt="Home Screen" width="200"> | <img src="screenshots/add_post_screen.jpg" alt="Add Post Screen" width="200"> | <img src="screenshots/login_screen.jpg" alt="Login Screen" width="200"> | <img src="screenshots/register_screen.jpg" alt="Register Screen" width="200"> |

## License
This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

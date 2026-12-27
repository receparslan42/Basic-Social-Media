# Basic Social Media (Android • Kotlin • Firebase)

A minimal social media app built with Kotlin and Android. Users can register and sign in with email/password, create posts with optional images and comments, browse a real-time feed, log out, and permanently delete their accounts. Firebase powers auth, database, and storage.

- Package: `com.receparslan.basicsocialmedia`
- Min SDK: 24
- Target SDK: 37
- Compile SDK: 37.2
- Kotlin: 2.5.0 (JVM toolchain 25)
- Android Gradle Plugin: 9.5.3
- Gradle: 9.9.4

## Features
- Email/password authentication (Firebase Auth)
- Create posts with text and optional image upload (Firebase Storage)
- Real-time feed ordered by server timestamp (Cloud Firestore)
- Account logout and full account deletion with re-authentication
- Network connectivity check with a blocking prompt
- Modern UI with Material and ViewBinding

## Tech Stack
- Kotlin, AndroidX, Material Components
- Firebase: Auth, Cloud Firestore, Storage, Analytics (BOM `35.3.0`)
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
- Latest stable Android Studio (it must support AGP 9.5)
- JDK 25 (bundled with Android Studio, the project uses JVM toolchain 25)
- An Android device/emulator (API 24+)
- Firebase project with Email/Password Auth, Cloud Firestore, and Storage enabled

## Setup
1. Clone the repository and open in Android Studio.
2. Ensure you have a Firebase project. Download your `google-services.json` and place it in `app/`.
   - This repo does not contain a `google-services.json`, and the app cannot be built without it.
   - Register the Android app in Firebase with the package name `com.receparslan.basicsocialmedia`.
3. In Firebase Console:
   - Enable Authentication: Email/Password
   - Create a Cloud Firestore database
   - Enable Cloud Storage
4. Set the Firestore and Storage rules. With these example rules, signed-in users can read everything, but only the owner of a post can change or delete it and its image:

   Firestore rules
   ```
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /Posts/{postId} {
         function isOwner(post) {
           return request.auth != null && post.email == request.auth.token.email;
         }

         allow read: if request.auth != null;
         allow create: if isOwner(request.resource.data);
         allow update: if isOwner(resource.data) && isOwner(request.resource.data);
         allow delete: if isOwner(resource.data);
       }
     }
   }
   ```

   Storage rules
   ```
   rules_version = '2';
   service firebase.storage {
     match /b/{bucket}/o {
       match /images/{imageName} {
         function isOwner(image) {
           return request.auth != null && image.metadata.owner == request.auth.uid;
         }

         allow read: if request.auth != null;
         allow create: if resource == null && isOwner(request.resource);
         allow update: if isOwner(resource) && isOwner(request.resource);
         allow delete: if request.auth != null && (resource == null || isOwner(resource));
       }
     }
   }
   ```

   The app saves the user ID as `owner` in the metadata of every image it uploads. Images uploaded without it can only be changed or deleted from the Firebase Console. Deleting a missing image is allowed, so that it does not block the account deletion.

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
- Images are selected with the Photo Picker on every Android version, so no storage permission is needed.
- The app always uses the light theme.

## Screenshots

| Home Page                                                             | Add Post Screen                                                               | Login Screen                                                            | Register Screen                                                               |
|-----------------------------------------------------------------------|-------------------------------------------------------------------------------|-------------------------------------------------------------------------|-------------------------------------------------------------------------------|
| <img src="screenshots/home_screen.jpg" alt="Home Screen" width="200"> | <img src="screenshots/add_post_screen.jpg" alt="Add Post Screen" width="200"> | <img src="screenshots/login_screen.jpg" alt="Login Screen" width="200"> | <img src="screenshots/register_screen.jpg" alt="Register Screen" width="200"> |

## License
This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

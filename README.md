# AlienHunt-Firebase

Collaborative Android social deduction game — Java / XML.

## Development status

The Firebase migration branch uses Firebase Authentication for account access and Firebase Realtime Database for player profiles. The Java/XML screens and game mechanics remain in place. The legacy backend is retained for older builds.

## Firebase setup

1. Create or select a Firebase test project and register the Android app with package name `com.example.alienhunt`.
2. In **Authentication → Sign-in method**, enable **Email/Password**. Set a minimum password length of eight characters and keep email enumeration protection enabled. The app uses Firebase-hosted email verification and password reset links.
3. In **Build → Realtime Database**, create the default database, choose the intended region, and start in locked mode. Review `database.rules.json` before applying it to the test database.
4. After creating the database, download the Android app's `google-services.json` from **Project settings → Your apps**. Place it at `app/google-services.json` and confirm it contains the provisioned database URL. Keep the file out of Git.
5. Build and install the app. Register a test account, follow the verification email, log in, then create and edit the player profile. Use the same account on a second device to verify that the profile persists.

The app stores `nombre` and `avatar` under `/users/{uid}`. The rules allow each verified user to access only their own profile. Account settings and game data paths are currently closed. The Firebase Emulator Suite can load the same rules locally with `firebase emulators:start --only database --project demo-alienhunt`.

Android builds can compile before an app configuration is supplied. Authentication and profile flows require a configured Firebase project at runtime.

## Academic context

AlienHunt is a collaborative academic project developed as part of the Higher Vocational Training Programme in Multiplatform Application Development (DAM) at MEDAC, during the 2026–2027 academic year, for the module **Programación multimedia y dispositivos móviles** (Multimedia Programming and Mobile Devices).

The game is a team project. Development is collaborative; individual contributions will be documented as the new version evolves.

## Documentation

The original educational version and its technical documentation remain available in the [original AlienHunt repository](https://github.com/Vahid-Fakhraei/AlienHunt).

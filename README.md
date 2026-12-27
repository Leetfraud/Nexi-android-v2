# NEXI — Android Productivity Application

NEXI brings tasks, notes and a focus timer together in one Android app, so students
do not lose track of deadlines across different places.

**Course:** Mobile Application Development (CS02310), Section S, Fall 2026
**Instructor:** Sir Arslan
**Department of Software Engineering, The University of Lahore**

## Team

| Name | SAP ID |
|---|---|
| Malaika Akram | 70149700 |
| Azmeer Arif | 70149655 |
| Fasseh ur Rehman | 70147860 |

## Main features

- Animated splash screen, sign up, login and logout
- Home dashboard with live totals and shortcuts
- Tasks: add, view, edit, complete, delete, search and filter
- Notes: add, view, edit and delete
- Focus timer: start, pause, resume and stop, with completed sessions recorded
- Profile with activity totals and saved settings
- Feedback screen

## Tools and database

Android Studio, Kotlin, XML layouts, Material Components, Glide, Firebase
Authentication, Cloud Firestore, Firebase Realtime Database and SharedPreferences.
Runs on Android 7.0 (API 24) and newer.

## Lab coverage

| Lab | Topic | Where it is used |
|---|---|---|
| 1 & 2 | OOP | `Models.kt` (constructors, getters and setters through `var`), `ArrayList`, `HashMap` and `try-catch` in `FirebaseRepo.kt` and `FeedbackRepo.kt` |
| 3 | First Android app | XML layouts, `findViewById`, `setOnClickListener` and Toasts on every screen |
| 4 | Images, Intents, lifecycle, wave | Glide and local banner in `HomeFragment`; `onResume` in `TaskDetailActivity`; `bg_wave.xml` on splash, login and sign up |
| 5 | Splash, icon, sign up | `SplashActivity` with `anim/`, `ic_launcher`, `LoginActivity` to `RegisterActivity` with `putExtra` / `getStringExtra` |
| 6 | Bottom navigation, fragments | `MainActivity` with five fragments through `FragmentManager` |
| 7 | RecyclerView, ListView, ScrollView | `TaskAdapter` and `NoteAdapter` with CardView rows; ListView in `FeedbackActivity`; ScrollView on forms |
| 8 | Intent data, SharedPreferences | Selected task and note passed by Intent; settings in `Prefs.kt` |
| 9 | Realtime Database | `FeedbackRepo.kt` and `FeedbackActivity` |
| 10 | Firestore | Forms save to Firestore; lists update live with `addSnapshotListener()` |
| 11 | Firebase Authentication | Register, login, login check in `SplashActivity`, logout, profile stored in Firestore |
| 12 | Firestore CRUD | Full CRUD on tasks and notes, AlertDialog before delete, `whereEqualTo` query, search and filter |

## Database design

**Cloud Firestore**

| Collection | Fields |
|---|---|
| `users/{uid}` | name, email, createdAt |
| `tasks/{id}` | userId, title, description, dueDate, priority, isDone, createdAt |
| `notes/{id}` | userId, title, content, createdAt, updatedAt |
| `focus_sessions/{id}` | userId, durationMinutes, startTime, endTime, completed |

**Realtime Database:** `feedback/{uid}/{id}` with message and createdAt

`firestore.rules` and `database.rules.json` let each user reach only their own data.
The app passes the password to Firebase Authentication over an encrypted connection
and never saves it.

## How to run

1. Clone this repository and open the folder in Android Studio.
2. Let Gradle sync. Install Android SDK 34 if asked.
3. Choose an emulator or phone with internet access and press Run.

To use your own Firebase project instead, follow `FIREBASE_SETUP.md`.

## Known limitations

- The focus timer stops if the app is closed.
- There are no reminders or notifications, and no password reset.

# PitStop - Car Maintenance & Mileage Tracker

PitStop is a native Android application (with a Node.js + SQLite backend) designed to help users track vehicle maintenance intervals, repair costs, and service history.

---

## App Features

### 1. Item Data Model
Each service record includes:
* `id` (String): Unique identifier (UUID) for database indexing and client navigation.
* `userId` (String): Unique user reference ensuring user data isolation.
* `serviceName` (String): Description of the service (e.g., `"Oil & Filter Change"`).
* `cost` (Numeric): Non-negative financial cost of the service (e.g., `85.50`).
* `mileage` (Numeric): Vehicle odometer reading at the time of service (e.g., `124500`).
* `serviceDate` (String / Date): Service date formatted as `YYYY-MM-DD`.
* `category` (String): Service classification (`"Maintenance"`, `"Repair"`, `"Inspection"`).
* `isCompleted` (Boolean): Service completion status (scheduled vs. completed).
* `createdAt` (ISO Date String): Server timestamp of record creation.

### 2. Authentication (JWT)
* **Login and Registration:** Sign in or create an account through `/api/auth/login` and `/api/auth/register`.
* **Persistent Session:** The Android app stores the JWT and session details locally, attaches the token to authenticated requests, and returns to sign-in when the session expires.
* **User Isolation:** The API scopes service-item requests to the authenticated user.

### 3. Master-Detail User Interface (REST)
* **Service List:** Browse paginated service records, search by service name, and filter by category.
* **Service Details:** Create, view, edit, and delete records, including cost, mileage, date, category, and completion status.
* **Native Android UI:** Built with Jetpack Compose and connected to the REST API using Retrofit.

---

## Tech Stack

### Android Client
* **Language:** Kotlin
* **UI:** Jetpack Compose with Material 3
* **Networking:** Retrofit and OkHttp
* **Navigation:** Navigation Compose
* **Session Storage:** Preferences DataStore
* **Build:** Gradle Kotlin DSL; minimum Android API 26; Java 17 toolchain

### Backend (Server)
* **Runtime:** Node.js (ES Modules)
* **Framework:** Express.js (v5)
* **Language:** TypeScript, run in development with `tsx`
* **Database:** SQLite via `better-sqlite3`
* **Authentication:** JSON Web Tokens (`jsonwebtoken`)
* **Other:** `cors`, `dotenv`, and WebSocket support (`ws`)

---

## Project Structure

```text
mobile-dev/
├── package.json              # Root scripts for running the backend server
├── server/                   # Backend Express + SQLite server
│   ├── src/
│   │   ├── controllers/      # REST endpoint controllers
│   │   ├── middleware/       # JWT authentication middleware
│   │   ├── routes/           # Express route definitions (/api/items, /api/auth)
│   │   ├── store/            # SQLite database schema, migrations, user store, and service item store
│   │   ├── types/            # Backend types
│   │   └── index.ts          # Server entry point
│   └── pitstop.db            # Persistent SQLite database file
└── android/                  # Native Android app (open this folder in Android Studio)
    ├── app/
    │   └── src/main/kotlin/com/pitstop/app/
    │       ├── data/         # API, repositories, DTOs, and token storage
    │       └── ui/           # Compose screens, view models, and navigation
    ├── gradle/               # Gradle wrapper configuration and version catalog
    ├── build.gradle.kts
    └── settings.gradle.kts
```

---

## Getting Started

### Prerequisites
* Node.js (v18 or higher recommended)
* npm (v9 or higher)
* Android Studio / Android SDK

### Backend Setup & Running
Install dependencies for the root workspace and server:

```bash
# Install root dependencies
npm install

# Install server dependencies
npm --prefix server install
```

Start the backend server:

```bash
npm run server
# or: npm run dev
# Server runs on http://localhost:4000
```

### Android Client Setup
1. Install Android Studio with the Android SDK and Java 17.
2. Start the backend using the steps above.
3. Open the repository's `android/` directory in Android Studio, let Gradle sync, then run the `app` configuration on an emulator or connected device.

The app's default API URL is `http://10.0.2.2:4000/`, which reaches the host computer from the Android Emulator. For a physical device, change `BASE_URL` in `android/app/build.gradle.kts` to `http://<computer-LAN-IP>:4000/`; ensure the device and computer share a network and that the computer allows connections on port 4000.

To build a debug APK from PowerShell, run `.\gradlew.bat :app:assembleDebug` from the `android/` directory.

---

## Default Demo Accounts

The backend database automatically initializes with seed accounts and sample vehicle service logs on first launch:

| Email | Password | Role |
| :--- | :--- | :--- |
| `demo@pitstop.com` | `password123` | Demo User (Alex Rivera) |
| `second@pitstop.com` | `password123` | Secondary Test User (Jordan Smith) |

You can also register a new account at any time via `/api/auth/register`.

# Vidyarthi-Bus 🚌
**Real-time College Bus Crowd Monitoring App**  
Project No. 21 | Dharshan H N (1MV23IS024) | Sir M Visvesvaraya Institute of Technology

---

## Project Structure

```
VidyarthiBus/
├── app/
│   ├── src/main/
│   │   ├── java/com/vidyarthi/bus/
│   │   │   ├── model/          ← Data models (BusRoute, CrowdReport, RouteStatus, CrowdStatus)
│   │   │   ├── repository/     ← Firebase Realtime Database operations
│   │   │   ├── ui/             ← Activities + ViewModels + RecyclerView Adapter
│   │   │   └── util/           ← UserPreferences, NetworkUtils, TimeUtils
│   │   └── res/
│   │       ├── layout/         ← All XML layouts
│   │       ├── drawable/       ← Vector icons + backgrounds
│   │       ├── menu/           ← Toolbar menu
│   │       └── values/         ← Colors, strings, themes
│   ├── google-services.json    ← ⚠️ REPLACE with real Firebase config
│   └── build.gradle
├── firebase-database-rules.json
└── README.md
```

---

## ⚡ Quick Setup (5 Steps)

### Step 1 — Firebase Project
1. Go to [https://console.firebase.google.com](https://console.firebase.google.com)
2. Click **Add Project** → Name it `VidyarthiBus`
3. Disable Google Analytics (optional) → **Create Project**

### Step 2 — Add Android App to Firebase
1. In Firebase Console → click **Android icon**
2. Package name: `com.vidyarthi.bus`
3. App nickname: `Vidyarthi-Bus`
4. Click **Register App**
5. **Download `google-services.json`**
6. Replace `app/google-services.json` with the downloaded file

### Step 3 — Enable Realtime Database
1. Firebase Console → **Realtime Database** → **Create Database**
2. Choose a region (e.g. `asia-south1` for India)
3. Select **Start in test mode** → **Enable**
4. Go to **Rules** tab → paste contents of `firebase-database-rules.json` → **Publish**

### Step 4 — Open in Android Studio
1. Open Android Studio → **File → Open** → Select the `VidyarthiBus` folder
2. Wait for Gradle sync to complete
3. Click **Run ▶** (select your device/emulator)

### Step 5 — Add Initial Routes (Admin)
1. Launch the app → tap **Admin** (shield icon, top-right)
2. Login: `admin@vidyarthi.bus` / `Admin@1234`
3. Tap **+ Add Route** → add routes with their stops

---

## App Features

### Student Screen
| Feature | Description |
|---|---|
| Route Dropdown | Select from available college bus routes |
| Live Crowd Status | Color-coded: 🟢 Empty · 🟡 Moderate · 🔴 Full |
| One-Tap Reporting | Report occupancy with a single button press |
| Active Users Count | See how many students have reported |
| Last Updated Time | Know how fresh the data is |

### Admin Panel
| Feature | Description |
|---|---|
| Add Route | Name + comma-separated stops |
| Delete Route | Remove a route and all its data |
| Reset Route | Clear crowd data for a single route |
| Reset All | Clear all routes' crowd data at once |
| Live Dashboard | See all routes' status in real-time |

---

## Technology Stack

| Component | Technology |
|---|---|
| Language | Kotlin |
| IDE | Android Studio |
| Min SDK | Android 8.0 (API 26) |
| Database | Firebase Realtime Database |
| Architecture | MVVM (ViewModel + StateFlow) |
| UI | Material Design 3, RecyclerView |
| Async | Kotlin Coroutines + Flow |

---

## Changing Admin Credentials

Edit `AdminLoginActivity.kt`:
```kotlin
private val ADMIN_EMAIL = "admin@vidyarthi.bus"
private val ADMIN_PASSWORD = "Admin@1234"
```
Change to your preferred credentials before deployment.

---

## Future Enhancements (from PRR)
- [ ] GPS-based real-time bus location tracking
- [ ] Push notifications for bus arrival
- [ ] AI-based crowd prediction using ML
- [ ] Multi-language support (Kannada)
- [ ] Web admin dashboard

---

## Troubleshooting

| Problem | Solution |
|---|---|
| Gradle sync fails | Check internet connection; File → Invalidate Caches |
| `google-services.json` error | Replace placeholder with real Firebase file |
| No routes shown | Login as admin and add routes first |
| Firebase permission denied | Check database rules are published |
| App crashes on launch | Ensure `google-services.json` is valid |

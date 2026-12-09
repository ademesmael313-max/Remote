# Syinix Remote — Android TV Remote Control App

**Control your Syinix Android TV from your phone. No lost remote needed.**

A complete Android Studio project (Kotlin + Jetpack Compose) built specially for **Syinix TVs** — both modern Android models (2021+, e.g. 32A1S, 43", 55FIS) and older IR-only models (RC-201BV).

![Platform](https://img.shields.io/badge/Android%20Studio-Kotlin%20%2B%20Compose-blue)
![Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-green)
![License](https://img.shields.io/badge/License-MIT-yellow)

---

## ✨ Features

| Feature | How it works |
|---|---|
| **📶 Wi-Fi Remote (ADB)** | Connects to your Syinix Android TV over Wi-Fi (port 5555) and sends real Android key events — works on any Android Syinix TV, no IR hardware needed |
| **🔴 IR Blaster Remote** | For phones with an IR blaster (Xiaomi, Samsung, Honor, Huawei…) — sends NEC IR codes for Syinix / TCL / Hisense profiles |
| **🎮 Full Remote UI** | Power, D-Pad, Volume, Channel, Numbers, Media, Colour buttons, Home/Back/Menu, Source, Settings, Guide, Info |
| **⌨️ Keyboard Input** | Type search text on your phone → appears on TV (YouTube, Play Store search…) |
| **🎤 Voice Search** | Speak → text is sent to TV search |
| **📺 App Shortcuts** | One-tap launch: YouTube, Netflix, Home, Settings… |
| **🔍 Auto TV Discovery** | Scans your Wi-Fi subnet for TVs with ADB open (5555) |
| **⏰ Wake-on-LAN** | Turn TV on over Wi-Fi using its MAC address |
| **💾 Remembers TV** | Saves last IP, MAC and IR profile — reconnect with one tap |
| **📳 Haptic Feedback** | Vibration on every button press |
| **🌙 Dark Theme** | Battery-friendly, easy at night |

---

## 📱 Which mode should I use?

### Use **Wi-Fi (ADB)** if:
- Your Syinix TV is a **Smart / Android TV** (2021 or newer, has Wi-Fi + Settings app)
- Your phone has **no IR blaster** (most Samsung/Pixel phones)
- You want keyboard + voice + app launching

### Use **IR Blaster** if:
- Your phone has an **IR blaster** — check: Xiaomi Redmi Note / Poco, Samsung (older), Honor, Huawei, Infinix (some), Tecno (some)
- Your TV is an **older Syinix** (IR-only, remote RC-201BV)
- TV is fully powered off (ADB can't wake a fully-off TV — IR can)

> **Tip:** The app supports both at the same time. Connect Wi-Fi for daily use, keep IR as backup for Power ON.

---

## 🚀 Open in Android Studio (5 minutes)

### Requirements
- **Android Studio** Hedgehog (2023.1) or newer — [download](https://developer.android.com/studio)
- JDK 17 (bundled with Android Studio)
- An Android phone (Android 8.0 / API 26 or newer)

### Steps
1. **Download / clone** this repo:
   ```bash
   git clone https://github.com/ademesmael313-max/Remote.git
   cd Remote
   ```
2. Open **Android Studio** → **File → Open…** → select the `Remote` folder → **OK**
3. Wait for Gradle sync (first time downloads dependencies — needs internet)
4. Plug in your phone (USB debugging ON) **or** use an Emulator (Pixel, API 34)
5. Click **▶ Run** (`Shift+F10`)

> **No Gradle installed?** The Gradle wrapper is committed (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`) and pinned to **Gradle 8.7** — Android Studio and `./gradlew` download it automatically. You do **not** need to install Gradle separately.

### Build APK from command line
```bash
./gradlew assembleDebug          # APK → app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug           # install directly on connected phone
```

### Download the APK without building it
Every push runs **GitHub Actions** (`.github/workflows/android.yml`): it compiles the debug APK and runs the unit tests.
Go to **Actions → latest run → Artifacts → `syinix-remote-debug-apk`**, download, copy to your phone and install (allow "Install unknown apps").

### Project structure
```
Remote/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/syinix/remote/
│           ├── MainActivity.kt            ← entry point
│           ├── data/
│           │   ├── IrCodes.kt             ← Syinix NEC IR codes (3 profiles)
│           │   ├── KeyEventMap.kt         ← button → Android keycode
│           │   └── PreferencesRepository.kt
│           ├── ir/
│           │   ├── IrController.kt        ← ConsumerIrManager wrapper
│           │   └── NecEncoder.kt          ← NEC protocol encoder
│           ├── network/
│           │   ├── AdbController.kt       ← ADB over Wi-Fi (dadb)
│           │   ├── NetworkScanner.kt      ← find TV on your Wi-Fi
│           │   └── WakeOnLan.kt
│           └── ui/
│               ├── ConnectScreen.kt       ← connect + IR test + instructions
│               ├── RemoteScreen.kt        ← the remote itself
│               ├── components/            ← DPad, RemoteButton
│               ├── theme/
│               └── viewmodel/RemoteViewModel.kt
├── build.gradle.kts
├── settings.gradle.kts
└── gradle/libs.versions.toml
```

---

## 📺 Connect to your Syinix TV (Wi-Fi mode)

### Step 1 — On the TV: enable USB debugging
1. TV: **Settings → About / Device Preferences → Android TV version** — tap it **7 times** until *"You are now a developer!"*
2. **Settings → System → Developer options → USB debugging → ON**
   - If you don't see Developer options: **Settings → Device Preferences → About → Build** (tap 7×)
3. Connect TV to the **same Wi-Fi** as your phone. Note the TV's IP:
   **Settings → Network & Internet → Wi-Fi → [your network] → IP address** (e.g. `192.168.1.50`)

> 🇪🇹 **አማርኛ:** ቲቪውን ላይ Settings → About → Android TV version ን 7 ጊዜ ይጫኑ። Developer options ይከፈታል። USB debugging ን ያብሩ። ቲቪውን ከስልክዎ ጋር አንድ Wi-Fi ላይ ያገናኙ።

### Step 2 — In the app
1. Open **Syinix Remote** → **Connect** tab
2. Tap **🔍 Scan Wi-Fi** — your TV should appear (or type its IP manually)
3. Tap **Connect** → on the TV a popup appears: *"Allow USB debugging?"* → tick **Always allow** → **OK**
4. Tap **Test Volume +** — check the TV volume goes up ✅
5. Go to **Remote** tab — you're done! 🎉

### Step 3 — Next time
The app remembers your TV. Just open it and tap **Connect** (or it auto-connects).

---

## 🔴 IR Mode (phones with IR blaster)

1. Go to **Connect** tab → **IR Blaster** section
2. Check *"IR blaster detected"* — if not, your phone has no IR hardware (use Wi-Fi mode)
3. Select profile:
   - **Syinix / TCL (45EA)** — default, most Android Syinix TVs (universal code **013** family)
   - **Syinix Legacy (00FF)** — older Syinix RC-201BV remotes (code **912** family)
   - **Hisense (16D0)** — alternate if the first two don't work
4. Point phone top edge at TV → tap **Test Power** → TV should react
5. Switch mode to **IR** on the Remote tab and control away

> **Custom code:** If none of the profiles work for your exact model, open `IrCodes.kt` in Android Studio and edit the command bytes — or use the **Custom IR Code** field in the app to try any NEC hex code (format `ADDR:CMD`, e.g. `45EA:02`).

---

## 🛠️ Troubleshooting

| Problem | Fix |
|---|---|
| TV not found in scan | Same Wi-Fi? Router AP isolation OFF? Type IP manually. Check TV IP in Settings → Network |
| "Allow debugging" never shows | Re-enable USB debugging on TV, tap Connect again, wait 10s |
| Connects but buttons do nothing | Tap **Test Volume +** — if TV doesn't react, your Syinix firmware may block ADB; use IR mode instead |
| IR not detected | Your phone has no IR blaster. Use Wi-Fi mode. (IR phones: Xiaomi Redmi/Poco, Honor, older Samsung/Huawei) |
| TV turned fully off, Wi-Fi can't wake it | Normal — use IR Power, or enable Wake-on-LAN in TV settings + enter MAC in app |
| After TV reboot, can't connect | Some Syinix firmwares reset USB debugging. Re-enable it in Developer options |
| IP changed | Set a DHCP reservation for the TV in your router, or re-enter the new IP |

---

## 🔐 Privacy & Security
- No account, no ads, no tracking. Everything stays on your home Wi-Fi.
- The ADB key is generated on your phone and stored in private app storage — never sent anywhere.
- IR codes are bundled offline — no internet needed after install.

---

## 📄 License
MIT — free to use, modify, and publish. Not affiliated with Syinix. "Syinix" and model names belong to their owners.

## 🙏 Credits
- ADB client: [dadb](https://github.com/mobile-dev-inc/dadb) `dev.mobile:dadb:1.2.10` (Apache 2.0)
- IR code profiles based on public TCL/Hisense/Syinix universal-remote databases (codes 013 / 912 family)

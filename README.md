# Syinix Remote — Android TV Remote Control App

**Control your Syinix TV from your phone. No lost remote needed.**

A complete Android Studio project (Kotlin + Jetpack Compose) built specially for **Syinix TVs**.

Most Syinix sets sold are **not Android** — they are plain LED/LCD or "smart" models on TCL / Hisense / MTK
boards. Those TVs have no Android, no ADB and no network control protocol: **infrared is the only signal
they accept**. So this app is built **IR-first**, with the Wi-Fi/ADB path kept for the Android models
(and for a TV driven through an Android TV stick).

![Platform](https://img.shields.io/badge/Android%20Studio-Kotlin%20%2B%20Compose-blue)
![Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-green)
![License](https://img.shields.io/badge/License-MIT-yellow)

---

## ✨ Features

### IR (works on every Syinix TV, Android or not)

| Feature | How it works |
|---|---|
| **🔴 IR blaster remote** | `ConsumerIrManager` transmits real NEC frames (38 kHz) — Power, Volume, Mute, Channel, D-Pad/OK, Media, Numbers, Colour keys, Source, Menu, Info, Guide |
| **🔎 Code finder** | Sends real candidate codes one at a time and you stop it the instant the TV reacts — proves the code for *your* set instead of trusting a database |
| **🧩 Per-button learning** | Once the address is known, sweep command bytes for any single button that does not work yet |
| **🌐 NEC1 + NEC2 frames** | Classic 8-bit address (`20:62`, common on older LCD boards) and 16-bit extended address (`45EA:02`) |
| **📳 Haptics + hold-to-repeat** | Vibration on each press; hold Volume / Channel / D-Pad to repeat |
| **💾 Saves learned codes** | Your discovered profile survives restarts |

### Wi-Fi (only on Syinix models running Android TV)

| Feature | How it works |
|---|---|
| **📶 Wi-Fi remote (ADB)** | Connects to the TV on port 5555 and sends Android key events — no root, no IR hardware |
| **🔍 Auto TV discovery** | Scans your own /24 subnet for devices with ADB open |
| **⌨️ Keyboard input** | Type on the phone, appears in the TV's search boxes |
| **🎤 Voice search** | Speak → search runs on the TV |
| **📺 App shortcuts** | One tap: YouTube, Netflix, Play Store |
| **⏰ Wake-on-LAN** | Magic packet by MAC address |

> Greyed-out keys in the app are genuinely impossible, and tapping one tells you why
> (no IR code learned, or an Android-only feature on a non-Android TV).

---

## 📱 Which mode is for me?

| Your TV | Your phone | Use |
|---|---|---|
| Non-Android Syinix LED/LCD (pre-2021, IR-only remote) | Has an IR blaster | **IR mode** — run the code finder once |
| Non-Android Syinix | No IR blaster (most Pixel/Samsung) | Phone cannot send IR. Workarounds below |
| Syinix Android TV (≈2021+, Bluetooth voice remote) | Any | **Wi-Fi (ADB)** for full features, IR as backup |
| Non-Android Syinix + Android TV stick in HDMI | Any | **Wi-Fi (ADB)** pointed at the *stick's* IP; HDMI-CEC handles the TV |

**Phones with an IR emitter:** Xiaomi Redmi Note / Poco series, some Infinix & Tecno, Honor, older
Samsung and Huawei models. Check in the **Setup** tab — the app detects the hardware and tells you.

### If your phone has no IR blaster
1. **Android TV stick** (cheapest real fix) — plug into HDMI, enable USB debugging on the stick, and
   this app controls the stick over Wi-Fi; the TV follows via HDMI-CEC.
2. **Wi-Fi IR blaster** (Broadlink RM Mini 3, Xiaomi MIR-2) — an IR sender on your network.
3. A universal remote programmed with Syinix codes (912 / 013 / 0043).

---

## 🔴 IR mode: getting it working

### Step 1 — pick a profile
**Setup → Active code profile.** Presets: **Syinix IR (912)**, **Syinix / TCL (013)**, **Hisense board**.
Tap *Test Power* / *Test Vol +* pointing the phone's **top edge** at the TV's sensor (bottom-right bezel
or behind the logo), from under 3 m.

### Step 2 — if no preset reacts, find the real code
"912", "013" and "0043" are **labels inside a universal remote's own database, not IR codes** — the TV
never stores them. So use the finder:

1. **Setup → Find your TV's codes → Search Power** (or *Search Vol +* — the volume bar appears and the
   TV stays on, which is easier)
2. The app sends candidates every ~1.4 s (addresses proven on TCL/Hisense/MTK boards first, then all
   classic 8-bit NEC addresses in exhaustive mode)
3. **Tap "It worked!" the moment the TV reacts** — that code is saved as a custom profile
4. Repeat for any grey key with **Learn the buttons that don't work**

### Step 3 — use it
Open the **Remote** tab. Learned keys stay enabled; keys with no code stay grey until learned.

---

## 📶 Wi-Fi mode (Android Syinix models)

1. **TV:** Settings → About → tap **Build number / Android TV version 7×** → Developer options →
   **USB debugging ON**
2. TV and phone on the **same Wi-Fi**. TV IP: Settings → Network → your connection → IP address
3. **Android TV tab** → enter the IP → **Connect** → approve *"Allow USB debugging?"* on the TV
4. **Test Volume +** → then use the Remote tab

> 🇪🇹 **አማርኛ:** አንድሮይድ ያልሆነ ሲኒክስ ቲቪ በ Wi-Fi ሊታዝ አይችልም — ኢንፍራሬድ (IR) ብቻ ነው የሚሰራው።
> ስልክዎ IR ካልለው Android TV stick በ HDMI ይጫኑ።

---

## 🚀 Open in Android Studio

- **Android Studio** Hedgehog (2023.1) or newer — [download](https://developer.android.com/studio)
- JDK 17 (bundled), Android phone (Android 8.0 / API 26+)

```bash
git clone https://github.com/ademesmael313-max/Remote.git
cd Remote
```
Then **File → Open…** → select the folder → wait for Gradle sync → **▶ Run**.

The Gradle wrapper is committed (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`,
Gradle **8.7**), so command-line and CI builds work with nothing installed:

```bash
./gradlew assembleDebug          # → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # IR encoder / finder / profile tests
./gradlew installDebug
```

### Download the APK without building it
Every push runs **GitHub Actions** (`.github/workflows/android.yml`): it compiles the debug APK and runs
the unit tests. Go to **Actions → latest run → Artifacts → `syinix-remote-debug-apk`**, copy it to your
phone and install (allow "Install unknown apps").

### Project structure
```
app/src/main/java/com/syinix/remote/
├── MainActivity.kt                  ← 3 tabs: Remote · Setup · Android TV
├── data/
│   ├── KeyEventMap.kt               ← button → Android keycode (Wi-Fi mode)
│   ├── IrCodes.kt                   ← IrProfile + 3 Syinix presets
│   ├── CustomIrProfile.kt           ← serialise learned codes
│   └── PreferencesRepository.kt     ← DataStore
├── ir/
│   ├── NecEncoder.kt                ← NEC1/NEC2 frame encoder
│   ├── CodeFinder.kt                ← candidate generation + search session
│   └── IrController.kt              ← ConsumerIrManager wrapper
├── network/                         ← AdbController, NetworkScanner, WakeOnLan
└── ui/
    ├── RemoteScreen.kt              ← the remote (grey = impossible, with reason)
    ├── SetupScreen.kt               ← IR profiles + code finder
    ├── AndroidScreen.kt             ← Wi-Fi/ADB, discovery, WOL
    └── components/ theme/ viewmodel/
```

---

## 🛠️ Troubleshooting

| Problem | Fix |
|---|---|
| "No IR blaster" shown | Your phone has no emitter — no app can fix that. See the workarounds above |
| IR sent, TV ignores it | Move closer, uncover the emitter (top edge), aim at the TV's sensor; try the other presets |
| Finder runs, nothing reacts | Turn on **Exhaustive** — classic-NEC boards are only reached in that mode |
| Some keys work, others grey | Expected: run *Learn the buttons that don't work* for each key |
| Wi-Fi scan finds nothing | Normal for a non-Android TV — there is no ADB service listening |
| Buttons do nothing in Wi-Fi mode | TV firmware may block shell input; use IR |
| Can't power the TV on over Wi-Fi | A fully-off TV cannot be woken by ADB — use IR Power (or Wake-on-LAN where supported) |
| TV reboots, Wi-Fi breaks | Some firmwares reset USB debugging; re-enable it |

---

## 🔐 Privacy & Security
- No account, no ads, no tracking. Everything stays on your phone / home Wi-Fi.
- IR codes are bundled offline; the code finder needs no network at all.
- The ADB RSA keypair is generated on the phone and stored in private app storage.

## 📄 License
MIT — free to use, modify, and publish. Not affiliated with Syinix. "Syinix" and model names belong to their owners.

## 🙏 Credits
- ADB client: [dadb](https://github.com/mobile-dev-inc/dadb) `dev.mobile:dadb:1.2.10` (Apache 2.0)
- IR presets derived from public TCL / Hisense / Syinix universal-remote databases (codes 912 / 013 / 0043)

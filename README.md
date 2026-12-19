# OBD PiP

**English** · [Deutsch](README.de.md)

An Android app that shows live engine data from the OBD port as a small floating window (picture-in-picture) on top of
every other app. Made for Android car radios: coolant temperature and other values stay visible while navigation, music
or CarPlay are running.

**[Download the latest version](https://github.com/Backofenkartoffell/OBD-PiP/releases/latest)** ·
[What's new](CHANGELOG.md)

|  | Classic | Side by side | Stacked |
|---|---|---|---|
| **Numbers** | ![Numbers, classic](docs/variant-numbers-classic.jpg) | ![Numbers, side by side](docs/variant-numbers-side.jpg) | ![Numbers, stacked](docs/variant-numbers-stacked.jpg) |
| **Gauges** | ![Gauges, classic](docs/variant-gauges-classic.jpg) | ![Gauges, side by side](docs/variant-gauges-side.jpg) | ![Gauges, stacked](docs/variant-gauges-stacked.jpg) |

<sub>All designs and layouts over CarPlay, with demo values. The colour shows the coolant temperature: green normal,
red from the warning limit.</sub>

## Quick start

1. Download the APK from the [releases page](https://github.com/Backofenkartoffell/OBD-PiP/releases/latest), copy it to
   the radio (e.g. on a USB stick) and install it.
2. Open the app and allow *Nearby devices* and *Notifications*.
3. Turn on *Demo mode* (section 6), tap *Start / restart overlay* and allow *Display over other apps*.
4. Turn demo mode off, choose the adapter type, tap *Choose adapter*, switch the ignition on and tap
   *Start / restart overlay*.

An OBD adapter usually serves only one app at a time: tap the overlay to pause it (e.g. for another OBD app), tap again
to continue.

## Features

**Values**
- **Coolant temperature**, always shown. A small bar under the number, or the gauge arc, changes colour: blue below 70 °C,
  green normal, orange just below the warning limit, red from the limit (adjustable, default 105 °C), with an optional
  warning tone.
- **Extra values**, each on or off and in any order: battery voltage, boost pressure, intake air temperature, engine
  speed, fault memory, engine oil temperature, speed, engine load, fuel level, outside temperature, throttle position.
- The fault memory counts stored emission-related engine faults; in the gauge design it is a warning triangle that turns
  orange (faults stored) or red (check-engine light on).
- All values are **standard OBD2**. After the first connection the settings mark the values your car does not supply.

**Look**
- **Design**: numbers or round gauges
- **Layout**: classic (coolant large), side by side or stacked
- **Size** in 7 levels, **text size** separately, **background** from solid to invisible

**Operation**
- Drag to move, tap to pause, long press opens the settings
- **Fixed position** (top/middle/bottom × left/centre/right) for radios without touch
- **Car controller**: the settings work with a rotary knob or arrow keys, no touch needed

**More**
- **Autostart** at boot, on a Bluetooth connection or through an accessibility service
- **In-app update** from GitHub, with a daily check
- **Demo mode**, **English or German**, **°C or °F**, **backup** of the settings to a file

### Position, size and transparency

| Drag with touch | Fixed position without touch |
|---|---|
| ![Dragging the overlay](docs/anim-drag.gif) | ![Fixed positions](docs/anim-fixed.gif) |
| **7 sizes**, from *Tiny* to *Extra large* | **Transparency**, from solid to no background |
| ![Overlay sizes](docs/anim-sizes.gif) | ![Background transparency](docs/anim-transparency.gif) |

## Requirements

- **Android 7.0 or newer**; developed for an Android 12 car radio
- **ELM327-compatible OBD adapter**: classic Bluetooth, Bluetooth LE (e.g. OBDLink CX, Veepeak BLE, vLinker) or Wi-Fi
- **A car with OBD2/EOBD**. Values the engine does not supply show "n/a".
- Internet only for updates

**Tested:** overlay and autostart on an Android 12 radio in a BMW E91 diesel with an OBDLink CX; the newer features
on an Android 8 phone. Feedback from other cars, radios and adapters is welcome, preferably as an issue.

## Settings

Every section is a card, every setting a row: name on the left, value on the right (‹ value › or On/Off).

| Section | What to set |
|---|---|
| (top) | Status, start or stop the overlay, allow *Display over other apps* |
| 1. OBD adapter | Connection (Bluetooth, Bluetooth LE, Wi-Fi) and the adapter itself |
| 2. Look | Design, layout, size, text size, background transparency |
| 3. Position | Free (drag) or fixed |
| 4. Values and order | Which values are shown, and in which order |
| 5. Warning | Warning limit, warning tone |
| 6. General | Language / Sprache, temperature unit, autostart, demo mode |
| 7. Reliable autostart | Accessibility service for radios that block the normal autostart |
| 8. Update | Installed version, daily check, search and install updates |
| 9. Backup | Save the settings to a file, restore them |

| Position setting | Changing a value with the knob |
|---|---|
| ![Position setting](docs/settings-position-2.png) | ![Changing the size with the knob](docs/settings-knob.png) |

### Car controller

- **Turn** the knob (or press the arrow keys): next or previous setting, marked with an orange frame.
- **Press** (enter/OK) on an On/Off setting: switches it.
- **Press** on a setting with ‹ ›: it turns orange, **turn** to change the value, **press** again (or Back) to finish.
- Section 4: press on a value to switch it on or off; press on ▲▼, turn to move it, press again.

With touch, tap ‹ and ›. Whether a car's controller sends these keys to Android depends on the radio.

## Updates

Versions are named **year.number**: 26.1 is the first release of 2026, a bug fix becomes 26.1.1.

Under **8. Update** the app looks for a newer release on GitHub (once a day, can be turned off) and shows what changed.
**Install update** downloads the APK and hands it to Android's installer; the first time, Android asks you to allow
installs from this app. Settings are kept.

## Limits

- Only standard OBD values (mode 01). Manufacturer-specific values (e.g. gearbox temperature) are not possible.
- The fault memory counts only emission-related engine faults, not airbag, ABS and so on. Read those, and the fault
  texts, with a full diagnostic app.
- Older cars with K-Line are slow; the more values are shown, the less often each one updates.

## Privacy

The app only goes online for the update check (GitHub). The accessibility service is used only for autostart and reads
no screen content.

## For developers

### Build

```bash
# Android SDK needed (compileSdk 34); path in local.properties: sdk.dir=/path/to/sdk
./gradlew assembleDebug      # debug build
./gradlew assembleRelease    # signed only with your own keystore.properties (see app/build.gradle)
```

The signing key of the published APKs is not in the repository.

### Releases

The app offers only published releases, not pushes to `main` or pre-releases. A release has a tag like `v26.2`, the
changes in its description and the signed APK attached; the `VERSION` file must contain the same number.

Forks: set your own repository in `Updater.java` (`REPO = "user/repo"`). An update only installs if it is signed with the
same key as the installed app.

### Files

| File | Purpose |
|---|---|
| `OverlayService.java` | floating window, OBD polling, warning tone, daily update check |
| `GaugeView.java` | round gauge and warning triangle |
| `MainActivity.java` | settings screen |
| `SettingRow.java` | one setting row (‹ value › or On/Off), knob editing, shared look |
| `Transport.java`, `ClassicTransport.java`, `BleTransport.java`, `WifiTransport.java` | connection to the adapter (ELM327 commands) |
| `Updater.java`, `InstallReceiver.java` | update from GitHub releases |
| `BootReceiver.java`, `StartService.java`, `StarterActivity.java` | autostart |
| `Prefs.java` | stored settings |
| `Backup.java` | settings backup (JSON) |
| `T.java` | English/German texts |
| `VERSION` | version number (e.g. 26.1), used by the build |

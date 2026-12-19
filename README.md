# OBD PiP

**English** · [Deutsch](README.de.md)

An Android app that shows live engine data from the OBD port as a small floating window (picture-in-picture) on top of
every other app. Made for Android car radios: coolant temperature and other values stay visible while navigation, music or
CarPlay are running. The app interface is in English or German.

> **The basic function is tested in a car:** overlay with coolant temperature and autostart on an Android 12 radio in a
> **BMW E91 diesel** with an **OBDLink CX**.
> The newer features (extra values, gauge design, fault memory, order, text size, in-app update) have so far been checked on
> an Android 8 phone (with CarPlay, see below). Feedback from other cars, radios and adapters is welcome, preferably as an issue.

### Over CarPlay

Real screenshots from an Android device showing CarPlay, with OBD PiP on top (demo values):

![OBD PiP over CarPlay](docs/carplay-gauges-en-2.jpg)

| Warning: coolant too hot | Numbers design, classic layout |
|---|---|
| ![Warning over CarPlay](docs/carplay-warning-en-2.jpg) | ![Numbers over CarPlay](docs/carplay-standard-en-2.jpg) |

### Moving the overlay

**With a touch screen:** drag the overlay wherever you like.

![Dragging the overlay over CarPlay](docs/carplay-drag.gif)

**Without a touch screen** (radios operated by a knob or keys, from version 26.5): choose a fixed position in the
settings under *3. Position*. The overlay then snaps to that place and cannot be moved by accident.

![Fixed positions over CarPlay](docs/carplay-fixed.gif)

![Position setting](docs/settings-position-2.png)

### Sizes

The overlay size is set with ‹ › in 7 levels (from version 26.6), from *Tiny* to *Extra large*:

![Overlay sizes over CarPlay](docs/carplay-sizes.gif)

### Transparency

The background of the overlay can be made see-through (from version 26.7), from *0 % (solid)* to *100 % (no
background)*:

![Background transparency over CarPlay](docs/carplay-transparency.gif)

## Features

- **Coolant temperature**, always on. A small bar under the value (numbers) or the gauge arc changes colour: blue below 70 °C, green normal, orange just
  below the warning limit, red from the warning limit (adjustable, default 105 °C), with an optional warning tone.
- **Extra values**, each one on or off:
  - battery voltage (measured by the adapter itself)
  - boost pressure
  - intake air temperature
  - engine speed
  - fault memory: number of stored emission-related engine faults; in the gauge design a warning triangle that turns
    orange (faults stored) or red (check-engine light on)
  - from version 26.9: engine oil temperature, speed, engine load, fuel level, outside temperature, throttle position
- All values are **standard OBD2**, so the app works with any car that supplies them. After the first connection the
  settings mark the values your car does not supply.
- **Order** of the values freely selectable
- **Design**: numbers or round gauges
- **Layout**: classic (coolant large), side by side or stacked
- **Background transparency** from solid to invisible (6 steps)
- **Size** in 7 levels from tiny to extra large, and **text size**, set separately
- **Position**: drag freely, or a fixed position (top/middle/bottom × left/centre/right) for radios without touch
- **Controls**: drag to move, tap to pause (frees the adapter for other OBD apps), long press opens
  the settings
- **Autostart** at boot, on a Bluetooth connection, or through the accessibility service *OBD PiP Autostart*; plus the
  invisible launcher *OBD PiP Start* for radios that open a navigation app at boot
- **In-app update** from GitHub releases, with a daily check
- **Demo mode** to try everything without a car
- **Language**: English (default) or German
- **Temperature unit**: Celsius (default) or Fahrenheit
- **Dark mode** settings screen
- **Car controller**: settings usable with a rotary knob or arrow keys (e.g. iDrive/CCC controller), no touch needed
- **Backup**: save the settings to a file and restore them

## Requirements

- **Android 7.0 or newer**; developed for an Android 12 car radio
- **ELM327-compatible OBD adapter**: classic Bluetooth, Bluetooth LE (e.g. OBDLink CX, Veepeak BLE, vLinker) or Wi-Fi
- **A car with OBD2/EOBD** (tested: BMW E91 diesel). The app asks the engine which values it supports; values it does not
  supply show "n/a".
- Internet only for updates

## Install

1. Download the APK of the latest release from the [releases page](https://github.com/Backofenkartoffell/OBD-PiP/releases)
   (or from [`download/`](download/)), copy it to the radio (e.g. on a USB stick) and install it.
2. Open the app and allow *Nearby devices* and *Notifications*.
3. Turn on *Demo mode* (section 6), tap *Start / restart overlay* and allow *Display over other apps*.
4. Untick demo mode, choose the adapter type, tap *Choose adapter*, switch the ignition on, tap *Start / restart overlay*.

An OBD adapter usually serves only one app at a time. To use another OBD app, tap the overlay (pause), and tap it again
afterwards.

## Setup (in the app)

Every section is a card, every setting a row with its name on the left and its value on the right (‹ value › or
On/Off).

| Section | What to set |
|---|---|
| (top) | Status, start or stop the overlay, allow *Display over other apps* |
| 1. OBD adapter | Connection (Bluetooth, Bluetooth LE, Wi-Fi) and the adapter itself |
| 2. Look | Design, layout, size (7 levels), text size, background transparency |
| 3. Position | Free (drag) or fixed: top, middle or bottom × left, centre or right |
| 4. Values and order | Which values are shown, and in which order |
| 5. Warning | Warning limit, warning tone |
| 6. General | Language / Sprache, temperature unit (°C/°F), autostart, demo mode |
| 7. Reliable autostart | Accessibility service for radios that block the normal autostart |
| 8. Update | Installed version, daily check on/off, search and install updates |
| 9. Backup | Save the settings to a file, restore them from a file |

### Car controller

The settings screen is made to work without touch (from version 26.8):

- **Turn** the knob (or press the up/down/left/right keys): next or previous setting. The selected one has an orange frame.
- **Press** (enter/OK) on an On/Off setting or one with two choices: switches it.
- **Press** on a setting with ‹ ›: it turns orange. Now **turn** to change the value, **press** again (or Back) to finish.
- Values in section 4: press on the value to switch it on or off; press on ▲▼, turn to move it, press again.

![Changing the size with the knob](docs/settings-knob.png)

Each setting is a single stop, so the whole screen is quick to go through. With touch, tap ‹ and › (or the value).
Whether a car's controller sends these keys to Android depends on the radio.

### Updates

Versions are named **year.number**: 26.1 is the first release of 2026, 26.2 the second, a bug fix becomes 26.2.1.
What changed is in [CHANGELOG.md](CHANGELOG.md) and on the [releases page](https://github.com/Backofenkartoffell/OBD-PiP/releases).

Under **8. Update** the app checks GitHub for a newer release (automatically once a day, can be turned off; the running
overlay shows a notification when one is available) and shows what changed. **Install update** downloads the APK and
hands it to Android's installer. The first time, Android asks you to allow installs from this app. Settings are kept.

Only published releases count; pushes to `main` and pre-releases are not offered. To publish one: create a release with
a tag like `v26.2`, put the changes in the description and attach the signed APK. The `VERSION` file in the repository
must contain the same number.

Forks: set your own repository in `Updater.java` (`REPO = "user/repo"`). An update only installs if it is signed with the
same key as the installed app.

## Limits

- Only standard OBD values (mode 01). Manufacturer-specific values (e.g. gearbox temperature, or oil temperature on
  engines that do not report it over OBD2) are not possible.
- The fault memory counts only emission-related engine faults, not airbag, ABS and so on. Read those and the fault texts
  with a full diagnostic app.
- Older cars with K-Line are slow; the more values are shown, the less often each one updates.

## Privacy

The app only goes online for the update check (GitHub). The accessibility service is used only for autostart and reads no
screen content.

## Files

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

## Build

```bash
# Android SDK needed (compileSdk 34); path in local.properties: sdk.dir=/path/to/sdk
./gradlew assembleDebug      # debug build
./gradlew assembleRelease    # signed only with your own keystore.properties (see app/build.gradle)
```

The signing key of the published APKs is not in the repository.

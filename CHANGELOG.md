# Changelog

Versions are named **year.number** (26.1, 26.2, …; bug fixes 26.2.1). Older versions used 1.x.

## 26.2

- App language is now **English** (settings, overlay labels, status and error messages, notifications).
- Units and labels in English: "rpm", "n/a", "MIL" (check engine light), decimal point instead of comma.
- Preview page and screenshots in English.

## 26.1

- **In-app update**: section "5. Update" checks the GitHub releases, shows the changes and installs the new APK.
  Optional daily check with a notification while the overlay is running.
- New version scheme year.number (versionCode 260100).
- README in English and German with preview images.

## 1.9.2

- Renamed to **OBD PiP**.

## 1.9

- Separate text size setting.
- "U/min" no longer stretched; gauges show the RPM number only.

## 1.8

- Fault memory (number of stored engine DTCs, MIL status) as an optional value; in the gauge design a warning
  triangle with the count below it.

## 1.7

- Order of the values selectable.

## 1.6

- Design choice: numbers or gauges.

## 1.5

- Layouts: classic, side by side, stacked.

## 1.4

- Optional extra values: battery voltage, boost, intake air temperature, RPM.

## 1.3

- Pause by tapping (frees the adapter for other OBD apps); fixed stale values during pause.

## 1.2

- Reliable autostart via accessibility service, Bluetooth connect and the invisible "OBD PiP Start" starter.

## 1.0

- First version: floating coolant temperature with colour warning, Bluetooth / Bluetooth LE / Wi-Fi adapters, autostart.

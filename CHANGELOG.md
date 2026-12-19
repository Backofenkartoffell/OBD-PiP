# Changelog

Versions are named **year.number** (26.1, 26.2, …; bug fixes 26.2.1). Older versions used 1.x.

## 26.11

- **Classic number layout**: each value now shows its name and, on the next line, the value with its unit
  (e.g. "Boost" / "0.50 bar").
- **No more wrapped values**: the overlay now grows with its content, so "110 °C" no longer breaks into two lines and
  the last value is no longer cut off.
- **Gauges**: the unit is drawn smaller next to the number, so values like "0.69 bar" fit inside the arc.
- New example images in the README.

## 26.10

- **No frame in the number design any more**: instead a small bar under the coolant temperature shows the colour
  (blue cold, green normal, orange close to the limit, red from the limit) and fills from 40 to 130 °C. The gauge
  design is unchanged.

## 26.9

- **More standard OBD2 values** (section "4. Values and order", off by default): engine oil temperature, speed,
  engine load, fuel level, outside temperature and throttle position. Fuel level and outside temperature are read
  every 10 s so the other values stay fast.
- **Values your car does not supply are marked** in the settings ("Your car does not supply this value"), based on
  what the engine reported at the last connection.
- Texts no longer name a particular diagnostic app; the app is meant for any car with OBD2.

## 26.8.1

- **Fix**: the "Stacked" layout with numbers was much wider than its content (the separator lines stretched it to a
  large part of the screen). The overlay is now always exactly as large as its content.

## 26.8

- **Settings cleaned up**: every section is a card, every setting a row with the same look (name left, value right as
  ‹ value › or On/Off). New order: status and start at the top, then adapter, look, position, values, warning, general
  (language, unit, autostart, demo), reliable autostart, update, backup.
- **Made for a knob** (e.g. iDrive/CCC): each setting is one stop. Press to switch On/Off, or press, turn to change
  the value, press again. Values are moved with the knob too. After switching language or unit the selection stays
  on the same setting.

## 26.7

- **Background transparency** of the overlay (section "2. Display"): 0 % (solid) to 100 % (no background) in steps
  of 20 %, set with − / +. From 40 % on the numbers get a dark shadow so they stay readable on bright maps.

## 26.6

- **More sizes**: the size is now set with − / + in 7 levels (tiny, extra small, smaller, small, medium, large,
  extra large). The new small levels suit narrow screens and phones. The size chosen so far is kept, older backups
  still work.

## 26.5

- **Fixed positions** for the overlay (section "2. Display" → Position): top, middle or bottom × left, centre or right.
  Made for radios without a touch screen or controlled by a knob; the overlay snaps to the chosen place and cannot be
  dragged away by accident. "Free (drag)" keeps the old behaviour.

## 26.4

- **Temperature unit** selectable: Celsius (default) or Fahrenheit (section "2. Display"). Applies to coolant, intake
  air, the warning limit and the status text. The settings and backups keep working as before.

## 26.3

- **Language** selectable: English (default) or German ("Language / Sprache" at the top of the settings).
- **Dark mode** for the settings screen.
- **Backup**: new section "6. Backup" saves all settings to a JSON file and restores them (e.g. after a reinstall or
  on a second device).
- **Car controller support**: the settings can be used with a rotary knob or arrow keys (e.g. iDrive/CCC controller,
  steering-wheel or radio keys that send arrow/enter keys). The selected item gets an orange frame. The warning
  limit is now set with − / + buttons instead of a text field.
- Gauge design without the coloured outer frame.
- The overlay shrinks automatically if it is larger than the screen and always stays fully on screen.
- Fixes: classic gauge layout cut off the small gauges on narrow screens; keyboard popped up when opening the
  settings; "Stop overlay" button text; Markdown symbols in the update notes.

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

# OBD PiP

[English](README.md) · **Deutsch**

Android-App, die Motorwerte aus der OBD-Buchse als kleines schwebendes Fenster (Bild-in-Bild) über allen anderen Apps
anzeigt. Gedacht für Android-Autoradios: Kühlmitteltemperatur und weitere Werte bleiben sichtbar, auch während Navi, Musik
oder CarPlay laufen.

> **Die Grundfunktion ist im Auto getestet:** Overlay mit Kühlmitteltemperatur und Autostart auf einem Android-12-Radio in
> einem **BMW E91 Diesel** mit **OBDLink CX**.
> Die neueren Funktionen (Zusatzwerte, Rundinstrumente, Fehlerspeicher, Reihenfolge, Textgröße, Update in der App) sind
> bisher auf einem Android-8-Handy geprüft (mit CarPlay, siehe unten). Rückmeldungen zu anderen Fahrzeugen, Radios und Adaptern sind willkommen,
> am besten als Issue.

### Über CarPlay

Echte Screenshots von einem Android-Gerät mit CarPlay, darüber OBD PiP (Demo-Werte):

![OBD PiP über CarPlay](docs/carplay-gauges-de-2.jpg)

| Warnung: Kühlmittel zu heiß | Zahlen-Design, klassische Anordnung |
|---|---|
| ![Warnung über CarPlay](docs/carplay-warning-en-2.jpg) | ![Zahlen über CarPlay](docs/carplay-standard-en-2.jpg) |

<sub>Die beiden kleinen Bilder zeigen die englische Oberfläche.</sub>

### Overlay verschieben

**Mit Touchscreen:** das Overlay einfach mit dem Finger an die gewünschte Stelle ziehen.

![Overlay über CarPlay verschieben](docs/carplay-drag.gif)

**Ohne Touchscreen** (Radios mit Drehknopf oder Tasten, ab Version 26.5): in den Einstellungen unter *3. Position*
eine feste Position wählen. Das Overlay springt dorthin und lässt sich nicht mehr versehentlich verschieben.

![Feste Positionen über CarPlay](docs/carplay-fixed.gif)

![Einstellung Position](docs/settings-position-2.png)

<sub>Die Animationen und die Bilder der Einstellungen zeigen die englische Oberfläche.</sub>

### Größen

Die Größe des Overlays wird mit ‹ › in 7 Stufen eingestellt (ab Version 26.6), von *Winzig* bis *Sehr groß*:

![Overlay-Größen über CarPlay](docs/carplay-sizes.gif)

<sub>Die Animation zeigt die englische Oberfläche (Tiny … Extra large).</sub>

### Transparenz

Der Hintergrund des Overlays lässt sich durchsichtig machen (ab Version 26.7), von *0 % (deckend)* bis *100 % (kein
Hintergrund)*:

![Transparenz des Hintergrunds über CarPlay](docs/carplay-transparency.gif)

## Funktionen

- **Kühlmitteltemperatur**, immer an. Ein kleiner Balken unter dem Wert (Zahlen) bzw. der Bogen färbt sich: blau unter 70 °C, grün normal, orange kurz vor der
  Warnschwelle, rot ab der Warnschwelle (einstellbar, Standard 105 °C), dazu ein optionaler Warnton.
- **Zusatzwerte**, jeder einzeln an- und abschaltbar:
  - Batteriespannung (misst der Adapter selbst)
  - Ladedruck
  - Ansauglufttemperatur
  - Drehzahl
  - Fehlerspeicher: Anzahl der gespeicherten abgasrelevanten Motorfehler; bei den Rundinstrumenten ein Warndreieck, das
    orange (Fehler gespeichert) oder rot (Motorkontrollleuchte an) wird
  - ab Version 26.9: Motoröltemperatur, Geschwindigkeit, Motorlast, Tankfüllstand, Außentemperatur, Drosselklappe
- Alle Werte sind **Standard-OBD2**, die App passt also zu jedem Auto, das sie liefert. Nach der ersten Verbindung
  markieren die Einstellungen die Werte, die dein Auto nicht liefert.
- **Reihenfolge** der Werte frei wählbar
- **Design**: Zahlen oder Rundinstrumente
- **Anordnung**: klassisch (Kühlmittel groß), nebeneinander oder untereinander
- **Transparenz des Hintergrunds** von deckend bis unsichtbar (6 Stufen)
- **Größe** in 7 Stufen von winzig bis sehr groß und **Textgröße**, getrennt einstellbar
- **Position**: frei verschiebbar oder fest (oben/Mitte/unten × links/Mitte/rechts) für Radios ohne Touch
- **Bedienung**: ziehen zum Verschieben, kurz tippen für Pause (gibt den Adapter frei, z. B. für eine andere OBD-App), lange drücken
  öffnet die Einstellungen
- **Autostart** beim Hochfahren, bei einer Bluetooth-Verbindung oder über die Bedienungshilfe „OBD PiP Autostart“; dazu der
  unsichtbare Starter „OBD PiP Start“ für Radios, die beim Hochfahren eine Navi-App öffnen können
- **Update in der App** aus den GitHub-Releases, mit täglicher Prüfung
- **Demo-Modus** zum Ausprobieren ohne Auto
- **Sprache**: Englisch (Standard) oder Deutsch
- **Temperatureinheit**: Celsius (Standard) oder Fahrenheit
- **Dunkles Design** der Einstellungen
- **Auto-Controller**: Einstellungen per Drehknopf oder Pfeiltasten bedienbar (z. B. iDrive/CCC-Controller), ohne Touch
- **Sicherung**: Einstellungen in eine Datei speichern und wiederherstellen

## Voraussetzungen

- **Android 7.0 oder neuer**; entwickelt für ein Android-12-Autoradio
- **ELM327-kompatibler OBD-Adapter**: klassisches Bluetooth, Bluetooth LE (z. B. OBDLink CX, Veepeak BLE, vLinker) oder WLAN
- **Fahrzeug mit OBD2/EOBD** (getestet: BMW E91 Diesel). Welche Werte der Motor liefert, fragt die App beim Verbinden ab;
  nicht gelieferte Werte zeigen „n/a“.
- Internet nur für Updates

## Installation

1. Die APK des neuesten Releases von der [Release-Seite](https://github.com/Backofenkartoffell/OBD-PiP/releases) (oder aus
   [`download/`](download/)) laden, auf das Radio kopieren (z. B. per USB-Stick) und installieren.
2. App öffnen, „Geräte in der Nähe“ und „Benachrichtigungen“ erlauben.
3. Unter „6. General“ bei „Language / Sprache“ Deutsch wählen, „Demo-Modus“ einschalten, „Overlay starten / neu starten“ drücken und „Über anderen Apps einblenden“ erlauben.
4. Demo-Modus aus, Adapter-Typ wählen, „Adapter auswählen“ drücken, Zündung an, „Overlay starten / neu starten“.

Ein OBD-Adapter bedient meist nur eine App gleichzeitig. Für eine andere OBD-App das Overlay kurz antippen (Pause) und
danach wieder antippen.

## Einrichten (in der App)

Die App startet auf Englisch; unter „6. General“ → „Language / Sprache“ lässt sich Deutsch einstellen. Die Namen unten
sind die der deutschen Oberfläche. Jeder Bereich ist eine Karte, jede Einstellung eine Zeile: Name links, Wert rechts
(‹ Wert › oder An/Aus).

| Bereich | Was einstellen |
|---|---|
| (oben) | Status, Overlay starten oder beenden, „Über anderen Apps einblenden“ erlauben |
| 1. OBD-Adapter | Verbindung (Bluetooth, Bluetooth LE, WLAN) und den Adapter selbst |
| 2. Aussehen | Design, Anordnung, Größe (7 Stufen), Textgröße, Transparenz des Hintergrunds |
| 3. Position | Frei (ziehen) oder fest: oben, Mitte oder unten × links, Mitte oder rechts |
| 4. Werte und Reihenfolge | Welche Werte angezeigt werden und in welcher Reihenfolge |
| 5. Warnung | Warnschwelle, Warnton |
| 6. Allgemein | Language / Sprache, Temperatureinheit (°C/°F), Autostart, Demo-Modus |
| 7. Zuverlässiger Autostart | Bedienungshilfe für Radios, die den normalen Autostart blockieren |
| 8. Update | Installierte Version, tägliche Prüfung an/aus, Updates suchen und installieren |
| 9. Sicherung | Einstellungen in eine Datei speichern bzw. aus einer Datei wiederherstellen |

### Auto-Controller

Die Einstellungen sind für die Bedienung ohne Touch gemacht (ab Version 26.8):

- **Drehen** am Knopf (bzw. Pfeiltasten hoch/runter/links/rechts): nächste oder vorherige Einstellung. Die gewählte hat
  einen orangen Rahmen.
- **Drücken** (Enter/OK) bei An/Aus oder zwei Möglichkeiten: schaltet um.
- **Drücken** bei einer Einstellung mit ‹ ›: sie wird orange. Jetzt **drehen**, um den Wert zu ändern, und nochmal
  **drücken** (oder Zurück), um fertig zu sein.
- Werte in Bereich 4: auf den Wert drücken schaltet ihn an oder aus; auf ▲▼ drücken, drehen zum Verschieben, nochmal
  drücken.

![Größe mit dem Drehknopf ändern](docs/settings-knob.png)

Jede Einstellung ist nur ein Halt, so ist man schnell durch die ganze Seite. Mit Touch tippt man auf ‹ und › (oder den
Wert). Ob der Controller des Autos diese Tasten an Android weitergibt, hängt vom Radio ab.

### Updates

Versionen heißen **Jahr.Nummer**: 26.1 ist die erste Version 2026, 26.2 die zweite, eine Fehlerkorrektur wird 26.2.1.
Was sich geändert hat, steht im [CHANGELOG.md](CHANGELOG.md) und auf der [Release-Seite](https://github.com/Backofenkartoffell/OBD-PiP/releases).

Unter **8. Update** schaut die App bei GitHub nach einer neuen Version (automatisch einmal am Tag, abschaltbar; läuft das
Overlay, erscheint eine Benachrichtigung) und zeigt die Änderungen. **Update installieren** lädt die APK herunter und
übergibt sie dem Android-Installer. Beim ersten Mal fragt Android, ob die App Updates installieren darf. Die Einstellungen
bleiben erhalten.

Nur veröffentlichte Releases zählen – Änderungen auf `main` und Vorabversionen werden nicht angeboten. Ein Release
veröffentlichen: neues Release mit einem Tag wie `v26.2` anlegen, die Änderungen in die Beschreibung schreiben und die
signierte APK anhängen. In der Datei `VERSION` im Repository muss dieselbe Nummer stehen.

Für Forks: das eigene Repository in `Updater.java` eintragen (`REPO = "user/repo"`). Ein Update lässt sich nur
installieren, wenn es mit demselben Schlüssel signiert ist wie die installierte App.

## Grenzen

- Nur Standard-OBD-Werte (Mode 01). Herstellerspezifische Werte (z. B. Getriebetemperatur oder die Öltemperatur bei
  Motoren, die sie nicht über OBD2 melden) sind nicht möglich.
- Der Fehlerspeicher zählt nur abgasrelevante Motorfehler, nicht Airbag, ABS usw. Diese und die Fehlertexte liest du mit
  einer vollständigen Diagnose-App.
- Ältere Fahrzeuge mit K-Line sind langsam; je mehr Werte angezeigt werden, desto seltener wird jeder aktualisiert.

## Datenschutz

Die App geht nur für die Update-Prüfung ins Internet (GitHub). Die Bedienungshilfe dient nur dem Autostart und liest keine
Bildschirminhalte.

## Dateien

| Datei | Zweck |
|---|---|
| `OverlayService.java` | schwebendes Fenster, OBD-Abfrage, Warnton, tägliche Update-Prüfung |
| `GaugeView.java` | Rundinstrument und Warndreieck |
| `MainActivity.java` | Einstellungen |
| `SettingRow.java` | eine Einstellungszeile (‹ Wert › oder An/Aus), Bedienung per Drehknopf, gemeinsames Aussehen |
| `Transport.java`, `ClassicTransport.java`, `BleTransport.java`, `WifiTransport.java` | Verbindung zum Adapter (ELM327-Befehle) |
| `Updater.java`, `InstallReceiver.java` | Update aus den GitHub-Releases |
| `BootReceiver.java`, `StartService.java`, `StarterActivity.java` | Autostart |
| `Prefs.java` | gespeicherte Einstellungen |
| `Backup.java` | Sicherung der Einstellungen (JSON) |
| `T.java` | englische/deutsche Texte |
| `VERSION` | Versionsnummer (z. B. 26.1), wird beim Bauen verwendet |

## Selbst bauen

```bash
# Android SDK nötig (compileSdk 34); Pfad in local.properties: sdk.dir=/pfad/zum/sdk
./gradlew assembleDebug      # Debug-Version
./gradlew assembleRelease    # signiert nur mit eigener keystore.properties (siehe app/build.gradle)
```

Der Signatur-Schlüssel der veröffentlichten APKs liegt nicht im Repository.

# OBD PiP

[English](README.md) · **Deutsch**

Android-App, die Motorwerte aus der OBD-Buchse als kleines schwebendes Fenster (Bild-in-Bild) über allen anderen Apps
anzeigt. Gedacht für Android-Autoradios: Kühlmitteltemperatur und weitere Werte bleiben sichtbar, auch während Navi,
Musik oder CarPlay laufen.

**[Neueste Version herunterladen](https://github.com/Backofenkartoffell/OBD-PiP/releases/latest)** ·
[Was ist neu](CHANGELOG.md)

|  | Klassisch | Nebeneinander | Untereinander |
|---|---|---|---|
| **Zahlen** | ![Zahlen, klassisch](docs/variant-numbers-classic.jpg) | ![Zahlen, nebeneinander](docs/variant-numbers-side.jpg) | ![Zahlen, untereinander](docs/variant-numbers-stacked.jpg) |
| **Rundinstrumente** | ![Rundinstrumente, klassisch](docs/variant-gauges-classic.jpg) | ![Rundinstrumente, nebeneinander](docs/variant-gauges-side.jpg) | ![Rundinstrumente, untereinander](docs/variant-gauges-stacked.jpg) |

<sub>Alle Designs und Anordnungen über CarPlay, mit Demo-Werten. Die Farbe zeigt die Kühlmitteltemperatur: grün normal,
rot ab der Warnschwelle. Bilder und Animationen zeigen die englische Oberfläche.</sub>

## Schnellstart

1. Die APK von der [Release-Seite](https://github.com/Backofenkartoffell/OBD-PiP/releases/latest) laden, auf das Radio
   kopieren (z. B. per USB-Stick) und installieren.
2. App öffnen, „Geräte in der Nähe“ und „Benachrichtigungen“ erlauben.
3. Unter „6. General“ bei „Language / Sprache“ Deutsch wählen, „Demo-Modus“ einschalten, „Overlay starten / neu
   starten“ drücken und „Über anderen Apps einblenden“ erlauben.
4. Demo-Modus aus, Adapter-Typ wählen, „Adapter auswählen“ drücken, Zündung an, „Overlay starten / neu starten“.

Ein OBD-Adapter bedient meist nur eine App gleichzeitig: Overlay kurz antippen pausiert es (z. B. für eine andere
OBD-App), nochmal antippen macht weiter.

## Funktionen

**Werte**
- **Kühlmitteltemperatur**, immer an. Ein kleiner Balken unter der Zahl bzw. der Bogen des Rundinstruments färbt sich:
  blau unter 70 °C, grün normal, orange kurz vor der Warnschwelle, rot ab der Schwelle (einstellbar, Standard 105 °C),
  dazu ein optionaler Warnton.
- **Zusatzwerte**, jeder einzeln an/aus und in beliebiger Reihenfolge: Batteriespannung, Ladedruck,
  Ansauglufttemperatur, Drehzahl, Fehlerspeicher, Motoröltemperatur, Geschwindigkeit, Motorlast, Tankfüllstand,
  Außentemperatur, Drosselklappe.
- Der Fehlerspeicher zählt gespeicherte abgasrelevante Motorfehler; bei den Rundinstrumenten ist er ein Warndreieck, das
  orange (Fehler gespeichert) oder rot (Motorkontrollleuchte an) wird.
- Alle Werte sind **Standard-OBD2**. Nach der ersten Verbindung markieren die Einstellungen die Werte, die dein Auto
  nicht liefert.

**Aussehen**
- **Design**: Zahlen oder Rundinstrumente
- **Anordnung**: klassisch (Kühlmittel groß), nebeneinander oder untereinander
- **Größe** in 7 Stufen, **Textgröße** getrennt, **Hintergrund** von deckend bis unsichtbar

**Bedienung**
- Ziehen zum Verschieben, kurz tippen für Pause, lange drücken öffnet die Einstellungen
- **Feste Position** (oben/Mitte/unten × links/Mitte/rechts) für Radios ohne Touch
- **Auto-Controller**: die Einstellungen lassen sich per Drehknopf oder Pfeiltasten bedienen, ohne Touch

**Weiteres**
- **Autostart** beim Hochfahren, bei einer Bluetooth-Verbindung oder über eine Bedienungshilfe
- **Update in der App** von GitHub, mit täglicher Prüfung
- **Demo-Modus**, **Deutsch oder Englisch**, **°C oder °F**, **Sicherung** der Einstellungen in eine Datei

### Position, Größe und Transparenz

| Ziehen mit Touch | Feste Position ohne Touch |
|---|---|
| ![Overlay verschieben](docs/anim-drag.gif) | ![Feste Positionen](docs/anim-fixed.gif) |
| **7 Größen**, von *Winzig* bis *Sehr groß* | **Transparenz**, von deckend bis ohne Hintergrund |
| ![Overlay-Größen](docs/anim-sizes.gif) | ![Transparenz des Hintergrunds](docs/anim-transparency.gif) |

## Voraussetzungen

- **Android 7.0 oder neuer**; entwickelt für ein Android-12-Autoradio
- **ELM327-kompatibler OBD-Adapter**: klassisches Bluetooth, Bluetooth LE (z. B. OBDLink CX, Veepeak BLE, vLinker) oder
  WLAN
- **Fahrzeug mit OBD2/EOBD**. Werte, die der Motor nicht liefert, zeigen „n/a“.
- Internet nur für Updates

**Getestet:** Overlay und Autostart auf einem Android-12-Radio in einem BMW E91 Diesel mit OBDLink CX; die neueren
Funktionen auf einem Android-8-Handy. Rückmeldungen zu anderen Fahrzeugen, Radios und Adaptern sind willkommen, am
besten als Issue.

## Einstellungen

Die App startet auf Englisch; unter „6. General“ → „Language / Sprache“ lässt sich Deutsch einstellen. Jeder Bereich ist
eine Karte, jede Einstellung eine Zeile: Name links, Wert rechts (‹ Wert › oder An/Aus).

| Bereich | Was einstellen |
|---|---|
| (oben) | Status, Overlay starten oder beenden, „Über anderen Apps einblenden“ erlauben |
| 1. OBD-Adapter | Verbindung (Bluetooth, Bluetooth LE, WLAN) und den Adapter selbst |
| 2. Aussehen | Design, Anordnung, Größe, Textgröße, Transparenz des Hintergrunds |
| 3. Position | Frei (ziehen) oder fest |
| 4. Werte und Reihenfolge | Welche Werte angezeigt werden und in welcher Reihenfolge |
| 5. Warnung | Warnschwelle, Warnton |
| 6. Allgemein | Language / Sprache, Temperatureinheit, Autostart, Demo-Modus |
| 7. Zuverlässiger Autostart | Bedienungshilfe für Radios, die den normalen Autostart blockieren |
| 8. Update | Installierte Version, tägliche Prüfung, Updates suchen und installieren |
| 9. Sicherung | Einstellungen in eine Datei speichern bzw. wiederherstellen |

| Einstellung Position | Wert mit dem Drehknopf ändern |
|---|---|
| ![Einstellung Position](docs/settings-position-2.png) | ![Größe mit dem Drehknopf ändern](docs/settings-knob.png) |

### Auto-Controller

- **Drehen** am Knopf (bzw. Pfeiltasten): nächste oder vorherige Einstellung, mit orangem Rahmen markiert.
- **Drücken** (Enter/OK) bei An/Aus: schaltet um.
- **Drücken** bei einer Einstellung mit ‹ ›: sie wird orange, **drehen** ändert den Wert, nochmal **drücken** (oder
  Zurück) beendet.
- Bereich 4: auf einen Wert drücken schaltet ihn an oder aus; auf ▲▼ drücken, drehen zum Verschieben, nochmal drücken.

Mit Touch tippt man auf ‹ und ›. Ob der Controller des Autos diese Tasten an Android weitergibt, hängt vom Radio ab.

## Updates

Versionen heißen **Jahr.Nummer**: 26.1 ist die erste Version 2026, eine Fehlerkorrektur wird 26.1.1.

Unter **8. Update** schaut die App bei GitHub nach einer neuen Version (einmal am Tag, abschaltbar) und zeigt die
Änderungen. **Update installieren** lädt die APK und übergibt sie dem Android-Installer; beim ersten Mal fragt Android,
ob die App Updates installieren darf. Die Einstellungen bleiben erhalten.

## Grenzen

- Nur Standard-OBD-Werte (Mode 01). Herstellerspezifische Werte (z. B. Getriebetemperatur) sind nicht möglich.
- Der Fehlerspeicher zählt nur abgasrelevante Motorfehler, nicht Airbag, ABS usw. Diese und die Fehlertexte liest du mit
  einer vollständigen Diagnose-App.
- Ältere Fahrzeuge mit K-Line sind langsam; je mehr Werte angezeigt werden, desto seltener wird jeder aktualisiert.

## Datenschutz

Die App geht nur für die Update-Prüfung ins Internet (GitHub). Die Bedienungshilfe dient nur dem Autostart und liest
keine Bildschirminhalte.

## Für Entwickler

### Selbst bauen

```bash
# Android SDK nötig (compileSdk 34); Pfad in local.properties: sdk.dir=/pfad/zum/sdk
./gradlew assembleDebug      # Debug-Version
./gradlew assembleRelease    # signiert nur mit eigener keystore.properties (siehe app/build.gradle)
```

Der Signatur-Schlüssel der veröffentlichten APKs liegt nicht im Repository.

### Releases

Die App bietet nur veröffentlichte Releases an, keine Änderungen auf `main` und keine Vorabversionen. Ein Release hat
einen Tag wie `v26.2`, die Änderungen in der Beschreibung und die signierte APK als Anhang; in der Datei `VERSION` muss
dieselbe Nummer stehen.

Für Forks: das eigene Repository in `Updater.java` eintragen (`REPO = "user/repo"`). Ein Update lässt sich nur
installieren, wenn es mit demselben Schlüssel signiert ist wie die installierte App.

### Dateien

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

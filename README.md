# OBD PiP

Android-App, die Motorwerte aus der OBD-Buchse als kleines schwebendes Fenster (Bild-in-Bild) über allen anderen Apps anzeigt. Gedacht für Android-Autoradios: Die Kühlmitteltemperatur und weitere Werte bleiben sichtbar, auch während Navi, Musik oder CarPlay laufen.

![Rundinstrumente-Design](docs/rundinstrumente.png)

![Standard-Design, nebeneinander](docs/standard.png)

*Die Bilder stammen aus der Browser-Vorschau mit simulierten Werten ([docs/vorschau.html](docs/vorschau.html)).*

> **Status:** Die Grundfunktion ist **im Auto getestet**: Overlay mit Kühlmitteltemperatur und Autostart auf einem Android-12-Radio in einem **BMW E91 Diesel** mit OBDLink CX.
> Die neueren Funktionen (Zusatzwerte, Rundinstrumente, Fehlerspeicher, Reihenfolge, Textgröße) sind bisher nur in der Vorschau geprüft.
> Erfahrungsberichte mit anderen Fahrzeugen, Radios und Adaptern sind sehr willkommen, gern als Issue.

## Funktionen

- **Kühlmitteltemperatur**, immer an. Der Rahmen bzw. Bogen färbt sich: blau unter 70 °C, grün normal, orange kurz vor der Warnschwelle, rot ab der Warnschwelle (einstellbar, Standard 105 °C), dazu ein optionaler Warnton.
- **Zusätzliche Werte**, jeder einzeln an- und abschaltbar:
  - Batteriespannung (misst der Adapter selbst)
  - Ladedruck
  - Ansauglufttemperatur
  - Drehzahl
  - Fehlerspeicher Motor: Anzahl der abgasrelevanten Fehler, „MKL“ bzw. ein rotes Dreieck, wenn die Motorkontrollleuchte an ist
- **Reihenfolge** der Werte frei wählbar.
- **Zwei Designs:** Standard (Zahlen) oder Rundinstrumente (Gauge).
- **Drei Anordnungen:** klassisch (Kühlmittel groß), nebeneinander oder untereinander.
- **Größe und Textgröße** getrennt einstellbar.
- **Bedienung:** ziehen zum Verschieben, kurz tippen für Pause (gibt den Adapter frei, z. B. für BimmerLink), lange drücken öffnet die Einstellungen.
- **Autostart** auf drei Wegen: Systemstart, Bluetooth-Verbindung oder die Bedienungshilfe „OBD PiP Autostart“. Dazu gibt es den unsichtbaren Starter „OBD PiP Start“, z. B. für Radios, die beim Hochfahren eine Navi-App öffnen können.
- **Demo-Modus** zum Testen ohne Auto.

## Voraussetzungen

- Android 7.0 oder neuer; entwickelt für ein Android-12-Autoradio.
- ELM327-kompatibler OBD-Adapter: klassisches Bluetooth, Bluetooth LE (z. B. OBDLink CX, Veepeak BLE, vLinker) oder WLAN.
- Fahrzeug mit OBD2/EOBD (getestet: BMW E91 Diesel). Welche Zusatzwerte ein Motor liefert, fragt die App beim Verbinden ab; nicht gelieferte Werte zeigen „n. v.“.

## Installation

1. [**OBD-PiP-1.9.2.apk** herunterladen](download/OBD-PiP-1.9.2.apk) (auf der Seite „Download raw file“ bzw. das Download-Symbol), auf das Radio kopieren (z. B. per USB-Stick) und installieren.
2. App öffnen, die Berechtigungen „Geräte in der Nähe“ und „Benachrichtigungen“ erlauben.
3. Demo-Modus anhaken, „Overlay starten“ drücken und „Über anderen Apps einblenden“ erlauben.
4. Demo-Modus aus, den Adapter-Typ wählen, „Adapter auswählen“ drücken, Zündung an, „Overlay starten“.

Ein OBD-Adapter lässt meist nur eine App gleichzeitig zu. Für BimmerLink oder andere Apps das Overlay kurz antippen (Pause), danach wieder antippen.

## Grenzen

- Verwendet nur Standard-OBD-Werte (Mode 01). Herstellerspezifische Werte wie die Öltemperatur ohne eigenen Sensor sind nicht möglich.
- Der Fehlerspeicher zeigt nur abgasrelevante Motorfehler, nicht Airbag, ABS usw.
- Ältere Fahrzeuge mit K-Line sind langsam; je mehr Werte angezeigt werden, desto seltener werden sie aktualisiert.

## Datenschutz

Die App sendet keine Daten ins Internet. Die Bedienungshilfe dient nur dem Autostart und liest keine Bildschirminhalte.

## Selbst bauen

```bash
# Android SDK nötig (compileSdk 34); Pfad in local.properties: sdk.dir=/pfad/zum/sdk
./gradlew assembleDebug        # Debug-Version
./gradlew assembleRelease      # signiert nur mit eigener keystore.properties (siehe app/build.gradle)
```

Der Signatur-Schlüssel der veröffentlichten APKs liegt nicht im Repository.

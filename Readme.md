# Always-On Uhr

Android-App, die bei ausgeschaltetem Bildschirm eine große Uhr im Querformat zeigt: `HH:MM`, darunter `Day.dd.mm.yyyy`. Läuft ab Android 8.

Diese Anleitung zeigt, wie du aus dem Quellcode eine APK baust. Du brauchst dafür weder Android Studio noch Gradle, das Skript `build.sh` erledigt alles.

## 1. Voraussetzungen

Du brauchst Ubuntu oder Debian. Getestet ist Ubuntu 24.04.

**Unter Windows** richtest du Ubuntu über WSL ein. Öffne PowerShell als Administrator, führe den Befehl aus und starte den PC danach neu:

```powershell
wsl --install -d Ubuntu-24.04
```

Alle weiteren Befehle gibst du im Ubuntu-Fenster ein.

## 2. Werkzeuge installieren (einmalig)

```bash
sudo apt update
sudo apt install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 unzip
```

## 3. Quellcode entpacken

Wechsle in den Ordner, in dem die ZIP-Datei liegt. Unter WSL ist das zum Beispiel `cd /mnt/c/Users/DEINNAME/Downloads`.

```bash
unzip AlwaysOnUhr-Quellcode.zip
cd AlwaysOnUhr
```

## 4. Signaturschlüssel bereitlegen

Android installiert ein Update nur, wenn es mit demselben Schlüssel signiert ist wie die vorhandene App.

- **Du willst die installierte App aktualisieren:** Kopiere `key.jks` in den Ordner `AlwaysOnUhr`, neben `build.sh`.
- **Du hast keine `key.jks`:** Das Skript erzeugt eine neue. Dann musst du die alte App vor der Installation deinstallieren und die Erlaubnisse neu erteilen.

Bewahre `key.jks` gut auf und gib sie nicht weiter. Das Passwort steht in `build.sh` (`android`).

## 5. APK bauen

```bash
bash build.sh
```

Das Ergebnis ist `AlwaysOnUhr.apk` im selben Ordner. Hinweise wie `uses or overrides a deprecated API` sind harmlos.

Signatur prüfen (optional):

```bash
apksigner verify --verbose --min-sdk-version 26 AlwaysOnUhr.apk
```

In der ersten Zeile muss `Verifies` stehen.

## 6. Auf dem Handy installieren

1. Kopiere die APK aufs Handy, zum Beispiel per USB-Kabel.
2. Tippe sie in „Eigene Dateien“ an und erlaube die Installation aus dieser Quelle.
3. Blockiert Samsung das, schalte „Automatische Sperre“ unter Einstellungen → Sicherheit kurz aus und danach wieder ein.

## Etwas ändern

| Was | Wo |
|---|---|
| Größe, Farbe und Position, Format von Uhrzeit und Datum | `src/de/uhr/alwayson/ClockView.java` |
| Auswahl der Schriften | `src/de/uhr/alwayson/Prefs.java`, Dateien in `assets/` |
| Einstellungsseite | `src/de/uhr/alwayson/MainActivity.java` |
| Wann die Uhr erscheint | `src/de/uhr/alwayson/ClockService.java` |
| Name der App | `res/values/values.xml` |
| Version | `AndroidManifest.xml` |

Erhöhe für jede neue Version `android:versionCode` in `AndroidManifest.xml` um 1 und führe dann `bash build.sh` erneut aus.

## Häufige Fehler

| Meldung | Lösung |
|---|---|
| `command not found` (z. B. `aapt`) | Schritt 2 wiederholen |
| `android.jar` wird nicht gefunden | Paket `android-sdk-platform-23` installieren oder den Pfad angeben: `ANDROID_JAR=/pfad/android.jar bash build.sh` |
| `keystore password was incorrect` | Die `key.jks` gehört nicht zu diesem Projekt |
| „App nicht installiert“ auf dem Handy | Anderer Schlüssel als bei der installierten App (Schritt 4) oder kleinerer `versionCode` |

## Lizenz der Schrift

Old Standard steht unter der SIL Open Font License, siehe `assets/OldStandard-LICENSE.txt`.

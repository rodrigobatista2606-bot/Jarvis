# Einfach TV – eigener Startbildschirm für deinen Fernseher

Funktioniert nur, wenn der Fernseher **Android TV oder Google TV** hat (oder mit einem Google-TV- bzw. Fire-TV-Stick).

## Was die App macht
- Grosse Kacheln mit allen deinen Apps, ohne Werbung und ohne Empfehlungen
- Favoriten (★) stehen zuerst. Netflix und YouTube sind schon als Favoriten gesetzt.
- **OK lange drücken** auf einer Kachel macht sie zum Favoriten oder nimmt sie wieder heraus
- Oben rechts siehst du Uhrzeit und Datum, am Ende der Liste findest du die Einstellungen

## 1. App bauen (ohne eigenes Programmieren, ca. 10 Min.)
1. Auf github.com ein Konto erstellen (gratis) und ein neues Repository anlegen, z. B. «EinfachTV»
2. Den Inhalt dieses Ordners hochladen («Add file → Upload files»). Der Ordner `.github` muss dabei sein.
3. Im Repository auf **Actions** gehen. Der Durchlauf «APK bauen» startet von selbst und braucht ca. 3–5 Min.
4. Den fertigen Durchlauf öffnen und unten bei «Artifacts» **EinfachTV-apk** herunterladen. Darin liegt `app-debug.apk`.

(Alternativ: Den Ordner in Android Studio öffnen und auf «Run» klicken.)

## 2. App auf den Fernseher bringen
**Variante USB-Stick:**
1. Auf dem TV aus dem Play Store eine Dateimanager-App installieren, z. B. «File Commander» oder «X-plore»
2. `app-debug.apk` auf einen USB-Stick kopieren, den Stick am TV einstecken und die Datei im Dateimanager öffnen
3. Wenn der TV fragt: «Unbekannte Apps installieren» für den Dateimanager erlauben

**Variante «Send Files to TV»:** Die gleichnamige App auf dem Handy und auf dem TV installieren und die APK per WLAN schicken.

## 3. Als Startbildschirm verwenden
- **Android TV:** Home-Taste drücken. Der TV fragt dann, welcher Startbildschirm verwendet werden soll → «Einfach TV» → «Immer».
- **Google TV:** Hier lässt sich der Startbildschirm offiziell oft nicht ersetzen. Dann öffnest du «Einfach TV» über die App-Liste, oder du nutzt zusätzlich die App «Projectivy Launcher» bzw. eine Home-Taste-Umleitung.

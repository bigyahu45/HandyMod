# Änderungen übernehmen

Diese Fassung (0.22.0) baut auf deiner 0.21.1 auf. Sie steht in einem Fork, damit du sie ansehen und übernehmen kannst.

## So kommt sie in dein Repository

```bash
git remote add vorschlag https://github.com/bigyahu45/HandyMod.git
git fetch vorschlag
git switch -c version-0.22.0 vorschlag/version-0.22.0
```

Der Zweig enthält deinen Stand 0.21.1 vollständig. Nach `main` übernommen, baut der Workflow „Release“ daraus 0.22.0 und veröffentlicht
sie, denn die Versionsnummer in `gradle.properties` ist neu. Erst danach finden Spieler auf 26.3 und 26.4 Auto-Updates.

## Was sich ändert

| Commit | Inhalt |
|---|---|
| Portierung auf Minecraft 26.3 und 26.4 | Ein Quellcode für beide Versionen, `-Pmc` wählt aus. Unterschiede liegen in `src/mc26.3` und `src/mc26.4`, Versionsnummern in `versionen/`. Runde Flächen werden als Ganzes gezeichnet, die Karte braucht so 0,16 statt 10,7 ms pro Bild |
| TikTok und Bild | Keine Seitenleiste, Lautstärkeregler, Stille ohne offene App, glatte Schrift, doppelt so feine Kanten |
| Spielhalle | Paket `wetten`: sieben Spiele gegen Freunde, um Geld des Servers oder zum Spaß |
| Funde aus dem Ausprobieren | 73 kleine Fehler in allen Apps, mit Tests |
| Version 0.21.1 eingebaut | Dein neues TikTok und unsere Änderungen zusammengeführt |

## Darauf solltest du achten

- **Nur noch 26.3 und 26.4.** Für Minecraft 1.21 entsteht aus diesem Zweig keine Datei mehr. Willst du die alte Version weiter pflegen,
  lege vorher einen eigenen Zweig dafür an.
- **Quellcode aus der fertigen Datei.** Das Paket `de.ja45.handy.mod` lag im Repository nur als `libs/handymod-0.3.0.jar`. Für die
  Portierung wurde der Quellcode daraus zurückgewonnen. Hast du das Original noch, sind Namen und Kommentare dort sicher besser.
- **Der Messenger-Server** braucht für die Spielhalle nichts Neues, die Nachrichten laufen über die vorhandenen Chats. Geändert ist dort nur
  eine Stelle: Zu viele Tonpakete auf einmal, etwa nach einem Netzstau, verwirft er still, statt einen Fehler zu melden.
- **Schrift Inter** ist neu dabei, die Lizenz steht in `LIZENZEN-DRITTE.md`.
- **Spielhalle:** Manche Minecraft-Server verbieten Glücksspiel. Es geht nur um Spielgeld des Servers.

Was geprüft ist und was nicht, steht in [TESTBERICHT.md](../TESTBERICHT.md).

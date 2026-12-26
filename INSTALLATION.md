# Installation

## Für Spieler (fertige JAR)

1. **Minecraft 26.3 oder 26.4** mit **Fabric Loader ≥ 0.20.1** und **Fabric API**.
2. Die Datei für deine Minecraft-Version in den `mods`-Ordner legen, also `handymod-<version>+mc26.3.jar` oder
   `handymod-<version>+mc26.4.jar`, und jede ältere `handymod-*.jar` löschen. Eine `handymod-erweiterung-*.jar` darf nicht
   zusätzlich drin liegen, sie steckt schon in der HandyMod.
3. Minecraft starten. `H` öffnet das Handy, mit gedrückter linker `Alt`-Taste bedienst du es mit der Maus. Weitere Apps gibt es
   im AppStore.

Updates kommen danach von selbst. Apps, Chats, Freunde und Spielstände bleiben erhalten.

### Gespeicherte Daten

Alles liegt in `.minecraft/config/handymod-erweiterung/` (Apps, Messenger, Spielstände, Wegpunkte, Einstellungen), Fotos in
`.minecraft/config/handymod/fotos/`. Ist eine Datei kaputt, wird sie als `*.kaputt` gesichert und durch Standardwerte ersetzt.

---

## Für Entwickler (selbst bauen)

Voraussetzungen: **JDK 25** und Internet für den ersten Build (Minecraft, Fabric API).

```bash
./gradlew build -Pmc=26.3               # JUnit-Tests + build/libs/handymod-<version>+mc26.3.jar
./gradlew build -Pmc=26.4               # dasselbe für 26.4
./gradlew runClient -Pmc=26.4           # Minecraft mit der Mod starten
./gradlew runClientGameTest -Pmc=26.4   # In-Game-Test
```

Ohne `-Pmc` gilt die Version aus `gradle.properties`. Unter Windows `gradlew.bat` statt `./gradlew` verwenden.

Der In-Game-Test braucht unter Linux keinen Bildschirm, wenn `SDL_VIDEO_DRIVER=offscreen` gesetzt ist. Mit
`HANDY_RELAY_JAR=<Pfad zur handymod-relay-*.jar>` prüft er auch Messenger und Anrufe über einen lokalen Relay-Server. Beide
Versionen teilen sich den Ordner `build/run`, die In-Game-Tests also nacheinander starten.

### Eine weitere Minecraft-Version

1. `versionen/<mc>.properties` anlegen.
2. `src/mc<mc>/java` von der nächstgelegenen Version kopieren und anpassen (`Grafik`, `BildTextur`, `Fassung`, `Bildschirm`,
   `WeltEreignisse`).
3. `./gradlew build -Pmc=<mc>` und den In-Game-Test laufen lassen: Mixins fallen erst beim Start des Spiels auf.

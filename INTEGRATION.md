# Integration in zukünftige HandyMod-Versionen

Seit **HandyMod 0.3.0** ist die Erweiterung in die HandyMod eingebaut. Die HandyMod bietet dafür `StartSeite.zusatzApps` an, ein Mixin ist nicht mehr nötig. Dieses Projekt enthält den Quellcode der Erweiterung und baut daraus eine neue HandyMod-JAR.

**Seit 0.22.0 liegt alles in einem Projekt:** Auch der Quellcode der HandyMod selbst (`de.ja45.handy.mod`) steht unter `src/main/java`.
Es gibt keine Basis-JAR mehr, in die die Erweiterung eingesetzt wird.

## So wird gebaut

```
src/main/java            beide Teile, gemeinsam für alle Minecraft-Versionen
src/mc26.3, src/mc26.4   was sich zwischen den Versionen unterscheidet
libs/kern-0.3.0.jar, libs/protokoll-0.3.0.jar   werden eingepackt
          │  ./gradlew build -Pmc=26.3   (oder 26.4)
          ▼
build/libs/handymod-<version>+mc26.3.jar
```

## Neue Minecraft-Version

1. `versionen/<version>.properties` anlegen, am besten als Kopie der neuesten.
2. `src/mc<version>/java` ebenso.
3. `./gradlew build -Pmc=<version>`: Kompilierfehler zeigen, was sich geändert hat.
4. `./gradlew runClientGameTest -Pmc=<version>`: Prüfungen im echten Spiel.

## Eine neue App für den AppStore schreiben

```java
// 1) Beschreibung
final class NotizenApp implements HandyApp {
    public String id() { return "notizen"; }
    public String name() { return "Notizen"; }
    public String kurzbeschreibung() { return "Kurze Notizen speichern"; }
    public String beschreibung() { return "Schreibe Notizen direkt auf dem Handy."; }
    public String symbol() { return "app_notizen"; }   // assets/handymod/textures/gui/app_notizen.png
    public String version() { return "1.0"; }
    public String groesse() { return "0,3 MB"; }
    public void oeffnen() { ErweiterungsApps.oeffnen(id()); }
}

// 2) Seite
public final class NotizenSeite implements Seite {
    @Override
    public void zeichnen(Zeichner z, HandyAnzeige anzeige) {
        int y = Bausteine.seite(z, "Notizen");   // Hintergrund, Zurück-Knopf, großer Titel
        Bausteine.karte(z, z.x + 6, y, z.b - 12, 40);
        z.text("Hallo!", z.x + 14, y + 8, Farben.TEXT);
    }
}

// 3) Registrieren: in ErweiterungsApps.registrieren(), wie bei Block Blast.
//    Für Spiele reicht eine Zeile: app(spiel("id", "Name", "kurz", "lang", "1 MB", 1500), MeineSeite::new);
app(new NotizenApp(), NotizenSeite::new);
```

Mehr ist nicht nötig. Die App erscheint im AppStore, lässt sich installieren und deinstallieren, und der Zustand wird in `apps.json` gespeichert.

## Architektur auf einen Blick

```
   HandyMod: StartSeite.zusatzApps ◄── integration/HandyIntegration ──► Seite / Zeichner / Eingabe
                                                │
                         integration/ErweiterungsApps (AppStore, Family Link, Spiele)
                          │                    │                         │
            appstore/ (Registry,     familylink/ (Dienst = Logik,   spiele/blockblast/ (Spiel = Logik,
            Installationen, ui)      FamilyLink = Spiel-Anbindung)   BlockBlastSeite = Oberfläche)
                                       │
           networking/ · permissions/ (+ mixin) · commands/ · storage/ · ui/
```

Ohne Minecraft und deshalb per JUnit getestet: `networking` (bis auf `MinecraftTransport` und `ChatEmpfang`), `familylink/FamilyLinkDienst`, `permissions/Berechtigung` und `Sperrmaske`, `storage`, `appstore` (ohne `ui`), die Logik-Klassen in `spiele/` (Block Blast, Flatterhuhn, Memory, Minesweeper).

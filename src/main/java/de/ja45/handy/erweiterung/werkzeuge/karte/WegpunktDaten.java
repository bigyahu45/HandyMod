package de.ja45.handy.erweiterung.werkzeuge.karte;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Alle Wegpunkte (wegpunkte.json), getrennt nach Welt bzw. Server. */
public final class WegpunktDaten {
    public int version = 1;
    public Map<String, List<Wegpunkt>> welten = new LinkedHashMap<>();
    /** Pro Welt der Name des Ziel-Wegpunkts (oder fehlt). */
    public Map<String, String> ziele = new LinkedHashMap<>();
    /** Ziel im Spiel anzeigen: 0 = aus, 1 = oben, 2 = über der Hotbar. */
    public int zielAnzeige = 1;
    /**
     * Seit wann (Zeit in ms) Einzelspielerwelten nach ihrem Ordner statt nach ihrem Namen getrennt sind. Ältere Welten übernehmen
     * dabei, was unter ihrem Namen gespeichert war.
     */
    public Long seitOrdner;

    public WegpunktDaten pruefen() {
        if (welten == null) {
            welten = new LinkedHashMap<>();
        }
        if (ziele == null) {
            ziele = new LinkedHashMap<>();
        }
        if (seitOrdner == null) {
            seitOrdner = System.currentTimeMillis();
        }
        for (List<Wegpunkt> l : welten.values()) {
            l.removeIf(w -> w == null || w.name == null || w.dimension == null);
        }
        return this;
    }

    /** Eine Welt aus der Zeit vor den Ordnern: Einträge unter ihrem Namen einmalig übernehmen. {@code true} = etwas geändert. */
    boolean uebernehmen(String name, String ordner, long erstellt) {
        List<Wegpunkt> alt = welten.get(name);
        if (name.equals(ordner) || alt == null || welten.containsKey(ordner) || !alteWelt(erstellt)) {
            return false;
        }
        welten.put(ordner, new ArrayList<>(alt));
        if (ziele.containsKey(name)) {
            ziele.put(ordner, ziele.get(name));
        }
        return true;
    }

    boolean alteWelt(long erstellt) {
        return seitOrdner != null && erstellt < seitOrdner;
    }

    public List<Wegpunkt> fuer(String welt) {
        return welten.computeIfAbsent(welt, k -> new ArrayList<>());
    }
}

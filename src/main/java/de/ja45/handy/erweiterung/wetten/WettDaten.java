package de.ja45.handy.erweiterung.wetten;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** wetten.json: alle Wetten und der Bezahlbefehl je Server. */
public final class WettDaten {
    public Map<String, Wette> wetten = new HashMap<>();
    /** Server-Adresse → eigener Bezahlbefehl. */
    public Map<String, String> befehle = new HashMap<>();
    /** Server, die ihre Befehle nicht verraten, auf denen der Spieler dem Befehl aber vertraut. */
    public List<String> vertraut = new ArrayList<>();
    /** Zuletzt gewählter Einsatz. */
    public int einsatz;

    WettDaten pruefen() {
        wetten = wetten == null ? new HashMap<>() : wetten;
        befehle = befehle == null ? new HashMap<>() : befehle;
        vertraut = vertraut == null ? new ArrayList<>() : vertraut;
        wetten.values().removeIf(w -> w == null || w.sid == null || w.wettArt() == null || w.mit == null || w.ich == null || w.verlauf == null);
        for (Wette w : wetten.values()) {
            w.meine = w.meine == null ? "" : w.meine;
            w.seine = w.seine == null ? "" : w.seine;
            w.welt = w.welt == null ? "" : w.welt;
        }
        return this;
    }
}

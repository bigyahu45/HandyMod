package de.ja45.handy.erweiterung.wetten;

import de.ja45.handy.erweiterung.messenger.spiel.BrettSpiel;

/** Die Spiele der Spielhalle. Alle sind für beide Seiten genau gleich fair. */
public enum WettArt {
    TTT("wttt", "Tic-Tac-Toe", "Drei in einer Reihe", BrettSpiel.Art.TTT),
    VIER("wvier", "Vier gewinnt", "Vier in einer Reihe", BrettSpiel.Art.VIER),
    SSP("wssp", "Schere, Stein, Papier", "Verdeckt wählen, zugleich aufdecken", null),
    MUENZE("wmuenze", "Münzwurf", "Kopf oder Zahl", null),
    WUERFEL("wwuerfel", "Würfelduell", "Zwei Würfel, die höhere Summe gewinnt", null),
    KARTE("wkarte", "Höhere Karte", "Jeder zieht eine Karte", null),
    RAD("wrad", "Glücksrad", "Blau oder Gold", null);

    /** Kennung im Messenger. Beginnt mit w, damit ältere Versionen der Mod sie nicht mit den Brettspielen im Chat verwechseln. */
    public final String id;
    public final String name;
    public final String kurz;
    /** Das Brett dazu, oder null bei Spielen, die nach dem Auslosen schon fertig sind. */
    public final BrettSpiel.Art brett;

    WettArt(String id, String name, String kurz, BrettSpiel.Art brett) {
        this.id = id;
        this.name = name;
        this.kurz = kurz;
        this.brett = brett;
    }

    public static WettArt von(String id) {
        for (WettArt a : values()) {
            if (a.id.equals(id)) {
                return a;
            }
        }
        return null;
    }
}

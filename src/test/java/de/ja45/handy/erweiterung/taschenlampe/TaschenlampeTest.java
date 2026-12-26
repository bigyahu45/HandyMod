package de.ja45.handy.erweiterung.taschenlampe;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class TaschenlampeTest {
    /** Jeder Block, den die Lampe erhellt, liegt samt Nachbarn in einem Abschnitt, der neu gebaut wird. */
    @Test
    void keinBeleuchteterBlockFehlt() {
        Random r = new Random(7);
        int neu = 0;
        int runden = 60;
        for (int i = 0; i < runden; i++) {
            double gier = r.nextDouble() * Math.PI * 2;
            double neigung = Math.asin(r.nextDouble() * 2 - 1);
            var k = new Taschenlampe.Kegel(r.nextDouble() * 40 - 20, r.nextDouble() * 40 - 20, r.nextDouble() * 40 - 20,
                    Math.cos(neigung) * Math.cos(gier), Math.sin(neigung), Math.cos(neigung) * Math.sin(gier));
            int mx = (int) Math.floor(k.x());
            int my = (int) Math.floor(k.y());
            int mz = (int) Math.floor(k.z());
            boolean[] betroffen = new boolean[7 * 7 * 7];
            for (int s = 0; s < betroffen.length; s++) {
                betroffen[s] = Taschenlampe.betroffen(k, (mx >> 4) - 3 + s % 7, (my >> 4) - 3 + s / 7 % 7, (mz >> 4) - 3 + s / 49);
                neu += betroffen[s] ? 1 : 0;
            }
            for (int x = -21; x <= 21; x++) {
                for (int y = -21; y <= 21; y++) {
                    for (int z = -21; z <= 21; z++) {
                        if (Taschenlampe.licht(k, mx + x + 0.5, my + y + 0.5, mz + z + 0.5) == 0) {
                            continue;
                        }
                        for (int n = 0; n < 27; n++) {
                            int bx = (mx + x + n % 3 - 1 >> 4) - (mx >> 4) + 3;
                            int by = (my + y + n / 3 % 3 - 1 >> 4) - (my >> 4) + 3;
                            int bz = (mz + z + n / 9 - 1 >> 4) - (mz >> 4) + 3;
                            assertTrue(betroffen[bx + by * 7 + bz * 49], "Abschnitt fehlt: " + k + " bei " + x + "/" + y + "/" + z);
                        }
                    }
                }
            }
        }
        System.out.println("Taschenlampe: im Schnitt " + neu / runden + " Abschnitte");
        assertTrue(neu / runden < 25, "zu viele Abschnitte: " + neu / runden);
    }
}

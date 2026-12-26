package de.ja45.handy.erweiterung.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Ein Freund mit eigenem Handy: meldet sich beim Messenger-Server an und kann schicken und empfangen. */
public final class ZweitesHandy implements WebSocket.Listener {
    public final LinkedBlockingQueue<JsonObject> ein = new LinkedBlockingQueue<>();
    /** Bekommt jedes Ereignis zusätzlich sofort. */
    public volatile Consumer<JsonObject> dabei = o -> { };
    private final StringBuilder teil = new StringBuilder();
    private final WebSocket ws;
    public final String name;

    public ZweitesHandy(String adresse, String name) throws Exception {
        this.name = name;
        ws = HttpClient.newHttpClient().newWebSocketBuilder().buildAsync(URI.create(adresse), this).get(10, TimeUnit.SECONDS);
        warte("hallo", o -> true);
        senden("{\"t\":\"login\",\"name\":\"" + name + "\",\"protokoll\":2,\"kann\":7}");
        warte("willkommen", o -> true);
    }

    @Override
    public CompletionStage<?> onText(WebSocket w, CharSequence data, boolean last) {
        teil.append(data);
        if (last) {
            JsonObject o = JsonParser.parseString(teil.toString()).getAsJsonObject();
            teil.setLength(0);
            CompletableFuture.runAsync(() -> {
                if (o.has("q")) {
                    senden("{\"t\":\"angekommen\",\"q\":[" + o.get("q").getAsLong() + "]}");
                }
                dabei.accept(o);
            });
            ein.add(o);
        }
        w.request(1);
        return null;
    }

    public synchronized void senden(String json) {
        ws.sendText(json, true).join();
    }

    public void spiel(String an, String sid, String art, List<Integer> zuege, String ende) {
        JsonObject o = new JsonObject();
        o.addProperty("t", "spiel");
        o.addProperty("an", an);
        o.addProperty("sid", sid);
        o.addProperty("art", art);
        JsonArray z = new JsonArray();
        zuege.forEach(z::add);
        o.add("zuege", z);
        if (!ende.isEmpty()) {
            o.addProperty("ende", ende);
        }
        senden(o.toString());
    }

    public JsonObject warte(String typ, Predicate<JsonObject> passt) throws InterruptedException {
        long bis = System.currentTimeMillis() + 12_000;
        while (System.currentTimeMillis() < bis) {
            JsonObject o = ein.poll(Math.max(1, bis - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
            if (o != null && typ.equals(o.get("t").getAsString()) && passt.test(o)) {
                return o;
            }
        }
        return null;
    }

    public void weg() {
        ws.abort();
    }
}

package com.cdr.ingestion;

import com.cdr.shared.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.*;

/** POST /ingest validates a CDR and stores it. GET /health, GET /count. */
public class IngestionApp {
    public static HttpServer start(int port, Store store) throws Exception {
        HttpServer s = HttpServer.create(new InetSocketAddress(port), 0);
        s.createContext("/health", ex -> Http.send(ex, 200, Map.of("status", "ok", "service", "ingestion")));
        s.createContext("/count", ex -> {
            if (!Http.authorized(ex)) { Http.send(ex, 401, Map.of("error", "invalid or missing X-API-Key")); return; }
            Http.send(ex, 200, Map.of("count", store.readAll().size()));
        });
        s.createContext("/ingest", ex -> {
            if (!"POST".equals(ex.getRequestMethod())) { Http.send(ex, 405, Map.of("error", "use POST")); return; }
            if (!Http.authorized(ex)) { Http.send(ex, 401, Map.of("error", "invalid or missing X-API-Key")); return; }
            try {
                CDR c = CDR.fromMap(Json.parseFlat(Http.body(ex)));
                store.append(c);
                Http.send(ex, 201, Map.of("status", "stored"));
            } catch (IllegalArgumentException e) {
                Http.send(ex, 400, Map.of("error", e.getMessage()));
            }
        });
        s.start();
        return s;
    }

    public static void main(String[] a) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("INGEST_PORT", "8081"));
        start(port, new Store(Store.fromEnv()));
        System.out.println("ingestion listening on :" + port);
    }
}

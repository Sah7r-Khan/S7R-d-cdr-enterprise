package com.cdr.geo;

import com.cdr.shared.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.util.*;

/**
 * Cell-tower lookup from a CSV you supply (cellId,lat,lon,label).
 * GET /geo/cell/{id}   GET /geo/activity  (calls per known cell)
 * data/cells.csv ships with two sample rows only; replace it with real tower data.
 */
public class GeoApp {
    static Map<String, String[]> loadCells(Path p) throws Exception {
        Map<String, String[]> m = new HashMap<>();
        if (!Files.exists(p)) return m;
        for (String line : Files.readAllLines(p)) {
            if (line.isBlank() || line.startsWith("#") || line.startsWith("cellId")) continue;
            String[] f = line.split(",", 4);
            if (f.length >= 3) m.put(f[0].trim(), f);
        }
        return m;
    }

    public static HttpServer start(int port, Store store, Path cellsFile) throws Exception {
        Map<String, String[]> cells = loadCells(cellsFile);
        HttpServer s = HttpServer.create(new InetSocketAddress(port), 0);
        s.createContext("/health", ex -> Http.send(ex, 200, Map.of("status", "ok", "service", "geo", "cells", cells.size())));
        s.createContext("/geo/cell/", ex -> {
            if (!Http.authorized(ex)) { Http.send(ex, 401, Map.of("error", "invalid or missing X-API-Key")); return; }
            String id = ex.getRequestURI().getPath().substring("/geo/cell/".length());
            String[] f = cells.get(id);
            if (f == null) { Http.send(ex, 404, Map.of("error", "unknown cell " + id)); return; }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("cellId", id); m.put("lat", Double.parseDouble(f[1])); m.put("lon", Double.parseDouble(f[2]));
            m.put("label", f.length > 3 ? f[3] : "");
            Http.send(ex, 200, m);
        });
        s.createContext("/geo/activity", ex -> {
            if (!Http.authorized(ex)) { Http.send(ex, 401, Map.of("error", "invalid or missing X-API-Key")); return; }
            Map<String, Integer> counts = new TreeMap<>();
            for (CDR c : store.readAll()) counts.merge(c.cellId().isEmpty() ? "unknown" : c.cellId(), 1, Integer::sum);
            List<Map<String, Object>> out = new ArrayList<>();
            counts.forEach((k, v) -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("cellId", k); m.put("calls", v); m.put("located", cells.containsKey(k));
                if (cells.containsKey(k)) { m.put("lat", Double.parseDouble(cells.get(k)[1])); m.put("lon", Double.parseDouble(cells.get(k)[2])); }
                out.add(m);
            });
            Http.send(ex, 200, out);
        });
        s.start();
        return s;
    }

    public static void main(String[] a) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("GEO_PORT", "8083"));
        start(port, new Store(Store.fromEnv()), Paths.get(System.getenv().getOrDefault("CDR_CELLS", "data/cells.csv")));
        System.out.println("geo listening on :" + port);
    }
}

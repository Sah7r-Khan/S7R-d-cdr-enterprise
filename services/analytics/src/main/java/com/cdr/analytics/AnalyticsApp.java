package com.cdr.analytics;

import com.cdr.shared.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.*;

/** GET /analytics/summary and GET /analytics/risk read the shared store. */
public class AnalyticsApp {
    public static HttpServer start(int port, Store store) throws Exception {
        HttpServer s = HttpServer.create(new InetSocketAddress(port), 0);
        s.createContext("/health", ex -> Http.send(ex, 200, Map.of("status", "ok", "service", "analytics")));
        s.createContext("/analytics/summary", ex -> {
            if (!Http.authorized(ex)) { Http.send(ex, 401, Map.of("error", "invalid or missing X-API-Key")); return; }
            List<CDR> all = store.readAll();
            long total = all.stream().mapToLong(CDR::duration).sum();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("records", all.size());
            m.put("totalSeconds", total);
            m.put("avgSeconds", all.isEmpty() ? 0 : Math.round(total * 10.0 / all.size()) / 10.0);
            m.put("uniqueCallers", all.stream().map(CDR::caller).distinct().count());
            m.put("uniqueDevices", all.stream().map(CDR::imei).filter(x -> !x.isEmpty()).distinct().count());
            Http.send(ex, 200, m);
        });
        s.createContext("/analytics/risk", ex -> {
            if (!Http.authorized(ex)) { Http.send(ex, 401, Map.of("error", "invalid or missing X-API-Key")); return; }
            Http.send(ex, 200, Risk.score(store.readAll()).stream().map(Risk.Score::toMap).toList());
        });
        s.start();
        return s;
    }

    public static void main(String[] a) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("ANALYTICS_PORT", "8082"));
        start(port, new Store(Store.fromEnv()));
        System.out.println("analytics listening on :" + port);
    }
}

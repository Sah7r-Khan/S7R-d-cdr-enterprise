package com.cdr.shared;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class Http {
    private Http() {}

    public static void send(HttpExchange ex, int code, Object body) throws IOException {
        byte[] b = Json.write(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", System.getenv().getOrDefault("CDR_CORS_ORIGIN", "*"));
        ex.sendResponseHeaders(code, b.length);
        ex.getResponseBody().write(b);
        ex.close();
    }

    public static String body(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readNBytes(1_000_000), StandardCharsets.UTF_8);
    }

    /** True when no key is configured, or the request carries the right X-API-Key. */
    public static boolean authorized(HttpExchange ex) {
        String key = System.getenv("CDR_API_KEY");
        if (key == null || key.isBlank()) return true;
        String got = ex.getRequestHeaders().getFirst("X-API-Key");
        return got != null && java.security.MessageDigest.isEqual(
                got.getBytes(StandardCharsets.UTF_8), key.getBytes(StandardCharsets.UTF_8));
    }
}

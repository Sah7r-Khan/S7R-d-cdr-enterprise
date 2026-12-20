import com.cdr.analytics.*;
import com.cdr.geo.GeoApp;
import com.cdr.ingestion.IngestionApp;
import com.cdr.shared.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;

public class SmokeTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("cdr");
        Store store = new Store(tmp.resolve("cdr.jsonl"));
        Files.writeString(tmp.resolve("cells.csv"), "cellId,lat,lon,label\nCELL-001,34.0,71.5,A\n");
        var ing = IngestionApp.start(18081, store);
        var ana = AnalyticsApp.start(18082, store);
        var geo = GeoApp.start(18083, store, tmp.resolve("cells.csv"));
        HttpClient h = HttpClient.newHttpClient();
        try {
            check(post(h, "{\"caller\":\"923001111111\",\"receiver\":\"923002222222\",\"imei\":\"123456789012345\",\"cellId\":\"CELL-001\",\"network\":\"X\",\"callTime\":\"2026-01-05T14:30:00\",\"duration\":120}") == 201, "valid CDR accepted");
            check(post(h, "{\"caller\":\"abc\"}") == 400, "bad CDR rejected");
            check(post(h, "{\"caller\":\"923001111111\",\"receiver\":\"923002222222\",\"callTime\":\"yesterday\",\"duration\":1}") == 400, "bad date rejected");
            for (int i = 0; i < 6; i++)
                post(h, "{\"caller\":\"923009999999\",\"receiver\":\"92300000000" + (i % 10) + "\",\"imei\":\"11111111111111" + (i % 5) + "\",\"cellId\":\"CELL-009\",\"callTime\":\"2026-01-05T02:0" + i + ":00\",\"duration\":2}");
            check(get(h, 18081, "/count").contains("\"count\":7"), "7 records stored");
            check(get(h, 18082, "/analytics/summary").contains("\"records\":7"), "summary counts records");
            String risk = get(h, 18082, "/analytics/risk");
            check(risk.indexOf("923009999999") < risk.indexOf("923001111111"), "risky caller ranks first");
            check(risk.contains("\"level\":\"HIGH\""), "risky caller is HIGH");
            check(get(h, 18083, "/geo/cell/CELL-001").contains("34"), "geo lookup works");
            check(get(h, 18083, "/geo/activity").contains("\"located\":false"), "unlocated cell flagged");
            Map<String, Object> m = Json.parseFlat("{\"a\":\"x\\\"y\",\"b\":5}");
            check("x\"y".equals(m.get("a")) && ((Double) m.get("b")) == 5.0, "json parse escapes");
        } finally { ing.stop(0); ana.stop(0); geo.stop(0); }
        System.exit(fails == 0 ? 0 : 1);
    }

    static int post(HttpClient h, String body) throws Exception {
        return h.send(HttpRequest.newBuilder(URI.create("http://localhost:18081/ingest")).POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }
    static String get(HttpClient h, int port, String path) throws Exception {
        return h.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(), HttpResponse.BodyHandlers.ofString()).body();
    }
}

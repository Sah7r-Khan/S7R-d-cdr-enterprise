package com.cdr.shared;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/** One call detail record. */
public record CDR(String caller, String receiver, String imei, String cellId,
                  String network, LocalDateTime callTime, int duration) {

    /** Builds a CDR from a flat JSON-like map, or throws IllegalArgumentException with a clear message. */
    public static CDR fromMap(Map<String, Object> m) {
        String caller = req(m, "caller");
        String receiver = req(m, "receiver");
        if (!caller.matches("\\+?\\d{6,15}")) throw new IllegalArgumentException("caller must be 6-15 digits");
        if (!receiver.matches("\\+?\\d{6,15}")) throw new IllegalArgumentException("receiver must be 6-15 digits");
        String imei = String.valueOf(m.getOrDefault("imei", ""));
        if (!imei.isEmpty() && !imei.matches("\\d{15}")) throw new IllegalArgumentException("imei must be 15 digits");
        String cell = String.valueOf(m.getOrDefault("cellId", ""));
        String network = String.valueOf(m.getOrDefault("network", ""));
        LocalDateTime t;
        try {
            t = LocalDateTime.parse(req(m, "callTime"));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("callTime must be ISO-8601, e.g. 2026-01-05T14:30:00");
        }
        int dur;
        try {
            dur = (int) Double.parseDouble(req(m, "duration"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("duration must be a number of seconds");
        }
        if (dur < 0) throw new IllegalArgumentException("duration must not be negative");
        return new CDR(caller, receiver, imei, cell, network, t, dur);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("caller", caller); m.put("receiver", receiver); m.put("imei", imei);
        m.put("cellId", cellId); m.put("network", network);
        m.put("callTime", callTime.toString()); m.put("duration", duration);
        return m;
    }

    private static String req(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null || String.valueOf(v).isBlank()) throw new IllegalArgumentException("missing field: " + k);
        return String.valueOf(v);
    }
}

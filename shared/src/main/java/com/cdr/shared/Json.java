package com.cdr.shared;

import java.util.*;

/** Tiny JSON helper: parses a flat object of strings/numbers, writes maps and lists. No dependencies. */
public final class Json {
    private Json() {}

    public static Map<String, Object> parseFlat(String s) {
        Map<String, Object> out = new LinkedHashMap<>();
        int[] p = {0};
        ws(s, p);
        expect(s, p, '{');
        ws(s, p);
        if (peek(s, p) == '}') { p[0]++; return out; }
        while (true) {
            ws(s, p);
            String key = str(s, p);
            ws(s, p); expect(s, p, ':'); ws(s, p);
            char c = peek(s, p);
            Object val;
            if (c == '"') val = str(s, p);
            else {
                int st = p[0];
                while (p[0] < s.length() && ",}".indexOf(s.charAt(p[0])) < 0) p[0]++;
                String tok = s.substring(st, p[0]).trim();
                if (tok.equals("null")) val = null;
                else if (tok.equals("true") || tok.equals("false")) val = Boolean.parseBoolean(tok);
                else try { val = Double.parseDouble(tok); } catch (NumberFormatException e) { throw new IllegalArgumentException("bad value for " + key); }
            }
            out.put(key, val);
            ws(s, p);
            char d = peek(s, p); p[0]++;
            if (d == '}') break;
            if (d != ',') throw new IllegalArgumentException("expected , or }");
        }
        return out;
    }

    public static String write(Object o) {
        StringBuilder sb = new StringBuilder();
        w(sb, o);
        return sb.toString();
    }

    private static void w(StringBuilder sb, Object o) {
        if (o == null) sb.append("null");
        else if (o instanceof Map<?, ?> m) {
            sb.append('{'); boolean f = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!f) sb.append(','); f = false;
                q(sb, String.valueOf(e.getKey())); sb.append(':'); w(sb, e.getValue());
            }
            sb.append('}');
        } else if (o instanceof Collection<?> c) {
            sb.append('['); boolean f = true;
            for (Object x : c) { if (!f) sb.append(','); f = false; w(sb, x); }
            sb.append(']');
        } else if (o instanceof Number n) {
            if (n instanceof Double d && (d.isNaN() || d.isInfinite())) sb.append("null");
            else if (n instanceof Double d && d == Math.rint(d) && Math.abs(d) < 1e15) sb.append(d.longValue());
            else sb.append(n);
        } else if (o instanceof Boolean b) sb.append(b);
        else q(sb, String.valueOf(o));
    }

    private static void q(StringBuilder sb, String s) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> { if (c < 0x20) sb.append(String.format("\\u%04x", (int) c)); else sb.append(c); }
            }
        }
        sb.append('"');
    }

    private static void ws(String s, int[] p) { while (p[0] < s.length() && Character.isWhitespace(s.charAt(p[0]))) p[0]++; }
    private static char peek(String s, int[] p) { if (p[0] >= s.length()) throw new IllegalArgumentException("unexpected end of JSON"); return s.charAt(p[0]); }
    private static void expect(String s, int[] p, char c) { if (peek(s, p) != c) throw new IllegalArgumentException("expected " + c); p[0]++; }

    private static String str(String s, int[] p) {
        expect(s, p, '"');
        StringBuilder sb = new StringBuilder();
        while (true) {
            char c = peek(s, p); p[0]++;
            if (c == '"') break;
            if (c == '\\') {
                char e = peek(s, p); p[0]++;
                switch (e) {
                    case 'n' -> sb.append('\n'); case 't' -> sb.append('\t'); case 'r' -> sb.append('\r');
                    case 'u' -> { sb.append((char) Integer.parseInt(s.substring(p[0], p[0] + 4), 16)); p[0] += 4; }
                    default -> sb.append(e);
                }
            } else sb.append(c);
        }
        return sb.toString();
    }
}

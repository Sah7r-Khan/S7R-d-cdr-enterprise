package com.cdr.analytics;

import com.cdr.shared.CDR;
import java.util.*;
import java.util.stream.*;

/** Rule-based risk scoring per caller. Transparent rules, no model. */
public final class Risk {
    private Risk() {}

    public record Score(String number, int calls, int distinctReceivers, int shortCalls,
                        int nightCalls, int distinctImeis, int score, String level, List<String> reasons) {
        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("number", number); m.put("calls", calls); m.put("distinctReceivers", distinctReceivers);
            m.put("shortCalls", shortCalls); m.put("nightCalls", nightCalls); m.put("distinctImeis", distinctImeis);
            m.put("score", score); m.put("level", level); m.put("reasons", reasons);
            return m;
        }
    }

    public static List<Score> score(List<CDR> cdrs) {
        Map<String, List<CDR>> by = cdrs.stream().collect(Collectors.groupingBy(CDR::caller));
        List<Score> out = new ArrayList<>();
        for (var e : by.entrySet()) {
            List<CDR> l = e.getValue();
            int calls = l.size();
            int recv = (int) l.stream().map(CDR::receiver).distinct().count();
            int shortC = (int) l.stream().filter(c -> c.duration() < 5).count();
            int night = (int) l.stream().filter(c -> c.callTime().getHour() < 5).count();
            int imeis = (int) l.stream().map(CDR::imei).filter(s -> !s.isEmpty()).distinct().count();
            int s = 0;
            List<String> why = new ArrayList<>();
            if (calls >= 5 && shortC * 2 >= calls) { s += 35; why.add("more than half of calls are under 5 seconds"); }
            if (recv >= 10) { s += 30; why.add("calls 10 or more different numbers"); }
            if (calls >= 5 && night * 2 >= calls) { s += 15; why.add("most calls between 00:00 and 05:00"); }
            if (imeis >= 3) { s += 20; why.add("used with 3 or more different devices"); }
            s = Math.min(s, 100);
            String level = s >= 60 ? "HIGH" : s >= 30 ? "MEDIUM" : "LOW";
            out.add(new Score(e.getKey(), calls, recv, shortC, night, imeis, s, level, why));
        }
        out.sort(Comparator.comparingInt(Score::score).reversed().thenComparing(Score::number));
        return out;
    }
}

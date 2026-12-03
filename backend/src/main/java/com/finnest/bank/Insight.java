package com.finnest.bank;

import java.util.List;

public record Insight(String id, String tone, String title, String body, int priority,
                      String big, Double ratio, List<Line> lines) {

    public record Line(String label, String value, String note, Double ratio, String tone) {
    }

    public static Insight of(String id, String tone, String title, String body, int priority) {
        return new Insight(id, tone, title, body, priority, null, null, List.of());
    }
}

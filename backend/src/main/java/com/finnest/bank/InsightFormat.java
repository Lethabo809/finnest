package com.finnest.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

final class InsightFormat {

    private InsightFormat() {
    }

    static String rand(BigDecimal v) {
        long whole = v.abs().setScale(0, RoundingMode.HALF_UP).longValue();
        String s = String.format(Locale.ENGLISH, "%,d", whole).replace(',', '\u00a0');
        return (v.signum() < 0 ? "-" : "") + "R" + s;
    }

    static String month(YearMonth m) {
        return m.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    static int percent(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) {
            return 0;
        }
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 0, RoundingMode.HALF_UP).intValue();
    }

    static String title(String s) {
        if (s == null || s.isBlank()) {
            return "Unnamed";
        }
        StringBuilder sb = new StringBuilder();
        for (String w : s.trim().split(" ")) {
            if (w.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }
}

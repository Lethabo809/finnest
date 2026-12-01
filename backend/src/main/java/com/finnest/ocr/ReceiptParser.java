package com.finnest.ocr;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReceiptParser {

    private static final Pattern AMOUNT = Pattern.compile("(?<![\\d.,])(\\d{1,3}(?:[ ,]\\d{3})+|\\d+)[.,](\\d{2})(?!\\d)");
    private static final Pattern DATE_YMD = Pattern.compile("(?<!\\d)(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})(?!\\d)");
    private static final Pattern DATE_DMY = Pattern.compile("(?<!\\d)(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{4})(?!\\d)");
    private static final Pattern DATE_TEXT = Pattern.compile("(?<!\\d)(\\d{1,2})[ -]([A-Za-z]{3})[A-Za-z]*[ ,-]+(\\d{4})(?!\\d)");
    private static final List<String> MONTHS = List.of("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec");
    private static final Pattern SKIP_LINE = Pattern.compile("(?i)^(tax invoice|invoice|receipt|slip|copy|customer copy|welcome|thank you).*");

    private static final Map<String, List<String>> CATEGORIES = new LinkedHashMap<>();

    static {
        CATEGORIES.put("Groceries", List.of("woolworths", "checkers", "pick n pay", "shoprite", "spar", "food lover", "makro"));
        CATEGORIES.put("Fuel", List.of("engen", "shell", "bp", "sasol", "caltex"));
        CATEGORIES.put("Pharmacy", List.of("clicks", "dis-chem", "dischem", "pharmacy"));
        CATEGORIES.put("Electronics", List.of("takealot", "incredible connection", "evetech", "ibood"));
        CATEGORIES.put("Restaurants", List.of("kfc", "nando", "steers", "mcdonald", "wimpy", "restaurant", "coffee"));
        CATEGORIES.put("Clothing", List.of("mr price", "pep", "truworths", "edgars", "woolies"));
    }

    private ReceiptParser() {
    }

    public static ParsedReceipt parse(String text) {
        if (text == null || text.isBlank()) {
            return new ParsedReceipt(null, null, null, null);
        }
        String[] lines = text.split("\\R");
        String retailer = findRetailer(lines);
        return new ParsedReceipt(retailer, findDate(text), findTotal(lines), findCategory(lines, retailer));
    }

    private static String findRetailer(String[] lines) {
        int checked = 0;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (++checked > 8) {
                break;
            }
            String cleaned = line.replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}.)]+$", "");
            long letters = cleaned.chars().filter(Character::isLetter).count();
            if (letters < 3 || cleaned.length() > 60) {
                continue;
            }
            if (SKIP_LINE.matcher(cleaned).matches() || AMOUNT.matcher(cleaned).find() || DATE_DMY.matcher(cleaned).find()) {
                continue;
            }
            return cleaned;
        }
        return null;
    }

    private static LocalDate findDate(String text) {
        Matcher m = DATE_YMD.matcher(text);
        while (m.find()) {
            LocalDate d = build(m.group(1), m.group(2), m.group(3));
            if (d != null) {
                return d;
            }
        }
        m = DATE_DMY.matcher(text);
        while (m.find()) {
            LocalDate d = build(m.group(3), m.group(2), m.group(1));
            if (d != null) {
                return d;
            }
        }
        m = DATE_TEXT.matcher(text);
        while (m.find()) {
            int month = MONTHS.indexOf(m.group(2).toLowerCase()) + 1;
            if (month > 0) {
                LocalDate d = build(m.group(3), String.valueOf(month), m.group(1));
                if (d != null) {
                    return d;
                }
            }
        }
        return null;
    }

    private static LocalDate build(String year, String month, String day) {
        try {
            LocalDate d = LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), Integer.parseInt(day));
            if (d.getYear() < 2000 || d.isAfter(LocalDate.now().plusDays(1))) {
                return null;
            }
            return d;
        } catch (DateTimeException | NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal findTotal(String[] lines) {
        BigDecimal best = null;
        for (String line : lines) {
            String lower = line.toLowerCase();
            if (!lower.contains("total") || lower.contains("sub") || lower.contains("vat") || lower.contains("tax")) {
                continue;
            }
            BigDecimal last = lastAmount(line);
            if (last != null && (best == null || last.compareTo(best) > 0)) {
                best = last;
            }
        }
        if (best != null) {
            return best;
        }
        for (String line : lines) {
            BigDecimal a = lastAmount(line);
            if (a != null && (best == null || a.compareTo(best) > 0)) {
                best = a;
            }
        }
        return best;
    }

    private static BigDecimal lastAmount(String line) {
        Matcher m = AMOUNT.matcher(line);
        BigDecimal last = null;
        while (m.find()) {
            String whole = m.group(1).replaceAll("[ ,]", "");
            last = new BigDecimal(whole + "." + m.group(2));
        }
        return last;
    }

    private static String findCategory(String[] lines, String retailer) {
        StringBuilder head = new StringBuilder();
        if (retailer != null) {
            head.append(retailer).append('\n');
        }
        for (int i = 0; i < Math.min(lines.length, 10); i++) {
            head.append(lines[i]).append('\n');
        }
        String haystack = head.toString().toLowerCase();
        for (Map.Entry<String, List<String>> e : CATEGORIES.entrySet()) {
            for (String keyword : e.getValue()) {
                if (Pattern.compile("\\b" + Pattern.quote(keyword) + "\\b").matcher(haystack).find()) {
                    return e.getKey();
                }
            }
        }
        return null;
    }
}

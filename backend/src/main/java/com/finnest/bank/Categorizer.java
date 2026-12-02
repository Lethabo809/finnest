package com.finnest.bank;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class Categorizer {

    public static final String OTHER = "Other";

    private static final Map<String, List<String>> RULES = new LinkedHashMap<>();

    static {
        RULES.put("Garage", List.of("sasol", "engen", "shell", "bp", "total", "caltex", "astron", "puma", "garage"));
        RULES.put("Takeaways", List.of("kfc", "mcdonald", "mcdonalds", "steers", "nandos", "debonairs",
                "hungry lion", "chicken licken", "romans pizza", "wimpy", "fishaways", "ubereats",
                "uber eats", "mr d", "bolt food", "spur", "kauai", "ocean basket"));
        RULES.put("Groceries", List.of("checkers", "shoprite", "pick n pay", "picknpay", "woolworths",
                "spar", "food lovers", "boxer", "usave", "cambridge"));
        RULES.put("Online Clothing", List.of("shein", "zando", "superbalist", "asos", "bash", "temu"));
        RULES.put("Transport", List.of("uber", "bolt", "indrive", "gautrain", "prasa", "metrorail",
                "sanral", "toll"));
        RULES.put("Water", List.of("water", "rand water", "joburg water"));
        RULES.put("Electricity", List.of("eskom", "city power", "electricity"));
        RULES.put("Airtime & Data", List.of("vodacom", "mtn", "telkom", "cell c", "airtime", "data", "rain"));
        RULES.put("Family & Friends", List.of("cash send", "send money", "payment to", "eft"));
    }

    private Categorizer() {
    }

    public static String categorize(String description) {
        String d = description == null ? "" : description.toLowerCase().replaceAll("[^a-z0-9 ]", " ");
        for (Map.Entry<String, List<String>> e : RULES.entrySet()) {
            for (String kw : e.getValue()) {
                if (Pattern.compile("\\b" + Pattern.quote(kw) + "\\b").matcher(d).find()) {
                    return e.getKey();
                }
            }
        }
        return OTHER;
    }
}

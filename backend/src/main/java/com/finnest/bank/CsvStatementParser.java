package com.finnest.bank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class CsvStatementParser {

    public record Row(LocalDate date, String description, BigDecimal amount, BigDecimal balance) {
    }

    public record Result(List<Row> rows, List<String> errors, int errorCount, int totalRows) {
    }

    private static final int MAX_ERRORS = 10;
    private static final Pattern TIME_SUFFIX = Pattern.compile("[ T]\\d{1,2}:\\d{2}(:\\d{2})?.*$");
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            fmt("yyyy-MM-dd"), fmt("d/M/yyyy"), fmt("yyyy/M/d"), fmt("d-M-yyyy"),
            fmt("d MMM yyyy"), fmt("d MMMM yyyy"), fmt("yyyyMMdd"));

    private static DateTimeFormatter fmt(String pattern) {
        return new DateTimeFormatterBuilder().parseCaseInsensitive()
                .appendPattern(pattern).toFormatter(Locale.ENGLISH);
    }

    public Result parse(String text) {
        if (text != null && text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("File is empty");
        }
        List<List<String>> grid = readCsv(text, detectDelimiter(text));

        int headerIdx = -1;
        Columns cols = null;
        for (int i = 0; i < Math.min(grid.size(), 25); i++) {
            Columns c = Columns.detect(grid.get(i));
            if (c != null) {
                headerIdx = i;
                cols = c;
                break;
            }
        }
        if (cols == null) {
            throw new IllegalArgumentException(
                    "Could not find a header row with Date, Description and Amount (or Money In/Out) columns");
        }

        List<Row> rows = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int errorCount = 0;
        int total = 0;
        for (int i = headerIdx + 1; i < grid.size(); i++) {
            List<String> r = grid.get(i);
            String dateCell = cell(r, cols.date());
            if (dateCell == null || dateCell.isBlank()) {
                continue;
            }
            total++;
            try {
                LocalDate date = parseDate(dateCell);
                BigDecimal amount = null;
                if (cols.amount() >= 0) {
                    amount = parseAmount(cell(r, cols.amount()));
                }
                if (amount == null && (cols.in() >= 0 || cols.out() >= 0)) {
                    BigDecimal in = cols.in() >= 0 ? parseAmount(cell(r, cols.in())) : null;
                    BigDecimal out = cols.out() >= 0 ? parseAmount(cell(r, cols.out())) : null;
                    if (in != null || out != null) {
                        amount = (in == null ? BigDecimal.ZERO : in.abs())
                                .subtract(out == null ? BigDecimal.ZERO : out.abs());
                    }
                }
                BigDecimal fee = cols.fee() >= 0 ? parseAmount(cell(r, cols.fee())) : null;
                if (amount == null && fee == null) {
                    total--;
                    continue;
                }
                if (amount == null) {
                    amount = BigDecimal.ZERO;
                }
                if (fee != null) {
                    amount = amount.subtract(fee.abs());
                }
                BigDecimal balance = null;
                if (cols.balance() >= 0) {
                    try {
                        balance = parseAmount(cell(r, cols.balance()));
                    } catch (IllegalArgumentException ignored) {
                        balance = null;
                    }
                }
                String desc = cell(r, cols.desc());
                desc = desc == null ? "" : desc.replaceAll("\\s+", " ").trim();
                if (desc.isEmpty()) {
                    desc = "(no description)";
                }
                if (desc.length() > 500) {
                    desc = desc.substring(0, 500);
                }
                rows.add(new Row(date, desc, amount.setScale(2, RoundingMode.HALF_UP), balance));
            } catch (IllegalArgumentException e) {
                errorCount++;
                if (errors.size() < MAX_ERRORS) {
                    errors.add("Row " + (i - headerIdx) + ": " + e.getMessage());
                }
            }
        }
        return new Result(rows, errors, errorCount, total);
    }

    static LocalDate parseDate(String raw) {
        String s = TIME_SUFFIX.matcher(raw.trim()).replaceFirst("").trim();
        for (DateTimeFormatter f : DATE_FORMATS) {
            try {
                return LocalDate.parse(s, f);
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        throw new IllegalArgumentException("invalid date '" + raw + "'");
    }

    static BigDecimal parseAmount(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.replace('\u00a0', ' ').trim();
        if (s.isEmpty()) {
            return null;
        }
        boolean neg = false;
        if (s.startsWith("(") && s.endsWith(")")) {
            neg = true;
            s = s.substring(1, s.length() - 1);
        }
        String up = s.toUpperCase(Locale.ENGLISH);
        if (up.endsWith("DR")) {
            neg = true;
            s = s.substring(0, s.length() - 2);
        } else if (up.endsWith("CR")) {
            s = s.substring(0, s.length() - 2);
        }
        s = s.replaceAll("(?i)zar", "").replaceAll("[Rr]", "").replaceAll("[\\s']", "");
        if (s.endsWith("-")) {
            neg = true;
            s = s.substring(0, s.length() - 1);
        }
        if (s.isEmpty()) {
            return null;
        }
        int lastComma = s.lastIndexOf(',');
        int lastDot = s.lastIndexOf('.');
        if (lastComma >= 0 && lastDot >= 0) {
            if (lastComma > lastDot) {
                s = s.replace(".", "").replace(',', '.');
            } else {
                s = s.replace(",", "");
            }
        } else if (lastComma >= 0) {
            boolean singleComma = s.indexOf(',') == lastComma;
            if (singleComma && s.length() - lastComma - 1 <= 2) {
                s = s.replace(',', '.');
            } else {
                s = s.replace(",", "");
            }
        }
        try {
            BigDecimal v = new BigDecimal(s);
            return (neg ? v.abs().negate() : v).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid amount '" + raw + "'");
        }
    }

    private static String cell(List<String> row, int idx) {
        if (idx < 0 || idx >= row.size()) {
            return null;
        }
        return row.get(idx).trim();
    }

    private static char detectDelimiter(String text) {
        String first = "";
        for (String line : text.split("\n")) {
            if (!line.isBlank()) {
                first = line;
                break;
            }
        }
        int commas = 0;
        int semis = 0;
        int tabs = 0;
        for (char c : first.toCharArray()) {
            if (c == ',') {
                commas++;
            } else if (c == ';') {
                semis++;
            } else if (c == '\t') {
                tabs++;
            }
        }
        if (semis > commas && semis >= tabs) {
            return ';';
        }
        if (tabs > commas) {
            return '\t';
        }
        return ',';
    }

    static List<List<String>> readCsv(String text, char delim) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == delim) {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\r') {
                continue;
            } else if (c == '\n') {
                row.add(cell.toString());
                cell.setLength(0);
                addIfNotBlank(rows, row);
                row = new ArrayList<>();
            } else {
                cell.append(c);
            }
        }
        if (cell.length() > 0 || !row.isEmpty()) {
            row.add(cell.toString());
            addIfNotBlank(rows, row);
        }
        return rows;
    }

    private static void addIfNotBlank(List<List<String>> rows, List<String> row) {
        for (String s : row) {
            if (!s.isBlank()) {
                rows.add(row);
                return;
            }
        }
    }

    private record Columns(int date, int desc, int amount, int in, int out, int fee, int balance) {

        static Columns detect(List<String> header) {
            List<String> h = header.stream().map(s -> s.trim().toLowerCase(Locale.ENGLISH)).toList();
            int date = find(h, List.of("transaction date", "date", "posting date", "value date"), "date");
            int desc = find(h, List.of("description", "transaction description", "details", "narrative",
                    "reference"), "description", "detail", "narrative");
            int amount = find(h, List.of("amount", "transaction amount"), "amount");
            int in = find(h, List.of("money in", "credit", "credits", "deposit", "deposits"));
            int out = find(h, List.of("money out", "debit", "debits", "withdrawal", "withdrawals"));
            int fee = find(h, List.of("fee", "fees"));
            int balance = find(h, List.of("balance", "running balance"), "balance");
            if (date < 0 || desc < 0 || (amount < 0 && in < 0 && out < 0)) {
                return null;
            }
            return new Columns(date, desc, amount, in, out, fee, balance);
        }

        private static int find(List<String> h, List<String> exact, String... contains) {
            for (String name : exact) {
                int idx = h.indexOf(name);
                if (idx >= 0) {
                    return idx;
                }
            }
            for (int i = 0; i < h.size(); i++) {
                for (String token : contains) {
                    if (h.get(i).contains(token)) {
                        return i;
                    }
                }
            }
            return -1;
        }
    }
}

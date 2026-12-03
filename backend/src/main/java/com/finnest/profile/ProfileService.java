package com.finnest.profile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProfileService {

    private static final int MAX_CUSTOM = 30;

    record Stored(String key, String kind, String label, BigDecimal amount,
                  String frequency, Integer expectedDay, boolean custom) {
    }

    private final JdbcTemplate jdbc;

    public ProfileService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public ProfileView view(UUID userId) {
        List<Stored> stored = jdbc.query(
                "SELECT item_key, kind, label, amount, frequency, expected_day, is_custom "
                        + "FROM profile_items WHERE user_id = ? ORDER BY created_at",
                (rs, i) -> new Stored(
                        rs.getString("item_key"),
                        rs.getString("kind"),
                        rs.getString("label"),
                        rs.getBigDecimal("amount"),
                        rs.getString("frequency"),
                        (Integer) rs.getObject("expected_day"),
                        rs.getBoolean("is_custom")),
                userId);
        List<ProfileRow> income = buildRows(ProfileCatalog.INCOME,
                stored.stream().filter(s -> "INCOME".equals(s.kind())).toList());
        List<ProfileRow> expenses = buildRows(ProfileCatalog.EXPENSES,
                stored.stream().filter(s -> "EXPENSE".equals(s.kind())).toList());
        return new ProfileView(income, expenses, allAnswered(income), allAnswered(expenses));
    }

    @Transactional
    public ProfileView save(UUID userId, String key, ProfileItemRequest req) {
        ProfileCatalog.Entry entry = ProfileCatalog.find(key);
        if (entry != null) {
            String frequency = frequencyFor(entry.kind(), req.frequency());
            jdbc.update(
                    "INSERT INTO profile_items (id, user_id, kind, item_key, label, amount, frequency, "
                            + "expected_day, source, is_custom) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'DECLARED', FALSE) "
                            + "ON CONFLICT (user_id, item_key) DO UPDATE SET amount = EXCLUDED.amount, "
                            + "frequency = EXCLUDED.frequency, expected_day = EXCLUDED.expected_day, "
                            + "source = 'DECLARED', updated_at = now()",
                    UUID.randomUUID(), userId, entry.kind(), entry.key(), entry.label(),
                    money(req.amount()), frequency, dayFor(entry.kind(), frequency, req.expectedDay()));
        } else {
            List<String> kinds = jdbc.query(
                    "SELECT kind FROM profile_items WHERE user_id = ? AND item_key = ? AND is_custom",
                    (rs, i) -> rs.getString("kind"), userId, key);
            if (kinds.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found");
            }
            String kind = kinds.get(0);
            String frequency = frequencyFor(kind, req.frequency());
            jdbc.update(
                    "UPDATE profile_items SET amount = ?, frequency = ?, expected_day = ?, updated_at = now() "
                            + "WHERE user_id = ? AND item_key = ?",
                    money(req.amount()), frequency, dayFor(kind, frequency, req.expectedDay()), userId, key);
        }
        return view(userId);
    }

    @Transactional
    public ProfileView addCustom(UUID userId, CustomItemRequest req) {
        Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM profile_items WHERE user_id = ? AND is_custom", Integer.class, userId);
        if (existing != null && existing >= MAX_CUSTOM) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You can add up to " + MAX_CUSTOM + " custom rows");
        }
        String kind = req.kind();
        String frequency = frequencyFor(kind, req.frequency());
        jdbc.update(
                "INSERT INTO profile_items (id, user_id, kind, item_key, label, amount, frequency, "
                        + "expected_day, source, is_custom) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'DECLARED', TRUE)",
                UUID.randomUUID(), userId, kind, "custom-" + UUID.randomUUID(), req.label().trim(),
                money(req.amount()), frequency, dayFor(kind, frequency, req.expectedDay()));
        return view(userId);
    }

    @Transactional
    public ProfileView clear(UUID userId, String key) {
        jdbc.update("DELETE FROM profile_items WHERE user_id = ? AND item_key = ?", userId, key);
        return view(userId);
    }

    static List<ProfileRow> buildRows(List<ProfileCatalog.Entry> catalog, List<Stored> stored) {
        Map<String, Stored> byKey = new HashMap<>();
        for (Stored s : stored) {
            byKey.put(s.key(), s);
        }
        List<ProfileRow> out = new ArrayList<>();
        for (ProfileCatalog.Entry e : catalog) {
            Stored s = byKey.get(e.key());
            if (s == null) {
                out.add(new ProfileRow(e.key(), e.label(), false, false, null, "MONTHLY", null));
            } else {
                out.add(new ProfileRow(e.key(), e.label(), false, true, s.amount(), s.frequency(), s.expectedDay()));
            }
        }
        for (Stored s : stored) {
            if (s.custom()) {
                out.add(new ProfileRow(s.key(), s.label(), true, true, s.amount(), s.frequency(), s.expectedDay()));
            }
        }
        return out;
    }

    static boolean allAnswered(List<ProfileRow> rows) {
        return rows.stream().allMatch(ProfileRow::answered);
    }

    static String frequencyFor(String kind, String requested) {
        return "INCOME".equals(kind) ? requested : "MONTHLY";
    }

    static Integer dayFor(String kind, String frequency, Integer day) {
        return "INCOME".equals(kind) && "MONTHLY".equals(frequency) ? day : null;
    }

    private static BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}

package com.finnest.onboarding;

import com.finnest.bank.BankAccount;
import com.finnest.bank.BankAccountRepository;
import com.finnest.bank.BankImport;
import com.finnest.bank.BankImportRepository;
import com.finnest.bank.ImportPeriod;
import com.finnest.bank.StatementCoverage;
import java.time.LocalDate;
import java.time.ZoneId;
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
public class OnboardingService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");

    private final JdbcTemplate jdbc;
    private final BankAccountRepository accounts;
    private final BankImportRepository imports;

    public OnboardingService(JdbcTemplate jdbc, BankAccountRepository accounts, BankImportRepository imports) {
        this.jdbc = jdbc;
        this.accounts = accounts;
        this.imports = imports;
    }

    public OnboardingStatus status(UUID userId) {
        LocalDate today = LocalDate.now(ZONE);
        Integer declared = declaredCount(userId);
        List<BankAccount> accountList = accounts.findByUserIdOrderByCreatedAtAsc(userId);

        Map<UUID, List<BankImport>> byAccount = new HashMap<>();
        List<UnassignedImport> unassigned = new ArrayList<>();
        for (BankImport i : imports.findByUserIdOrderByCreatedAtDesc(userId)) {
            if (i.getAccountId() == null) {
                unassigned.add(new UnassignedImport(i.getId(), i.getFilename(),
                        i.getPeriodStart(), i.getPeriodEnd()));
            } else {
                byAccount.computeIfAbsent(i.getAccountId(), k -> new ArrayList<>()).add(i);
            }
        }

        List<AccountStatus> out = new ArrayList<>();
        int ready = 0;
        for (BankAccount a : accountList) {
            List<BankImport> mine = byAccount.getOrDefault(a.getId(), List.of());
            List<ImportPeriod> periods = mine.stream()
                    .map(i -> new ImportPeriod(i.getPeriodStart(), i.getPeriodEnd()))
                    .toList();
            StatementCoverage.Result r = StatementCoverage.check(today, periods, a.isShortHistory());
            if (r.isCovered()) {
                ready++;
            }
            out.add(new AccountStatus(a.getId(), a.getBankName(), a.getNickname(),
                    r.isCovered(), r.missing(), mine.size(), a.isShortHistory()));
        }

        ImportPeriod w = StatementCoverage.window(today);
        boolean allReady = declared != null && accountList.size() == declared && ready == accountList.size();
        return new OnboardingStatus(declared, w.start(), w.end(), out, unassigned, ready, allReady);
    }

    @Transactional
    public void setAccountCount(UUID userId, int count) {
        if (count < 1 || count > 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account count must be 1 to 10");
        }
        if (accounts.countByUserId(userId) > count) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Remove an account first");
        }
        jdbc.update("INSERT INTO onboarding_state (user_id, declared_account_count) VALUES (?, ?) "
                + "ON CONFLICT (user_id) DO UPDATE SET declared_account_count = EXCLUDED.declared_account_count",
                userId, count);
    }

    @Transactional
    public void assignImport(UUID userId, UUID importId, UUID accountId) {
        BankImport imp = imports.findByIdAndUserId(importId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found"));
        if (accounts.findByIdAndUserId(accountId, userId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found");
        }
        imp.setCoverage(accountId, imp.getPeriodStart(), imp.getPeriodEnd());
        imports.save(imp);
    }

    @Transactional
    public void setShortHistory(UUID userId, UUID accountId, boolean value) {
        BankAccount a = accounts.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        a.setShortHistory(value);
        accounts.save(a);
    }

    private Integer declaredCount(UUID userId) {
        List<Integer> rows = jdbc.query(
                "SELECT declared_account_count FROM onboarding_state WHERE user_id = ?",
                (rs, i) -> (Integer) rs.getObject("declared_account_count"),
                userId);
        return rows.isEmpty() ? null : rows.get(0);
    }
}

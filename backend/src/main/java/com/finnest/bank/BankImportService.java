package com.finnest.bank;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BankImportService {

    private static final int HASH_CHUNK = 1000;

    private final BankImportRepository imports;
    private final BankTransactionRepository txs;
    private final CsvStatementParser parser;
    private final BankAccountRepository accounts;

    public BankImportService(BankImportRepository imports, BankTransactionRepository txs,
                             CsvStatementParser parser, BankAccountRepository accounts) {
        this.imports = imports;
        this.txs = txs;
        this.parser = parser;
        this.accounts = accounts;
    }

    @Transactional
    public BankImportResponse importCsv(UUID userId, MultipartFile file, String bank) {
        return importCsv(userId, file, bank, null);
    }

    @Transactional
    public BankImportResponse importCsv(UUID userId, MultipartFile file, String bank, UUID accountId) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is empty");
        }
        if (accountId != null && accounts.findByIdAndUserId(accountId, userId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found");
        }
        String filename = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                ? "statement.csv" : file.getOriginalFilename();
        String text;
        try {
            text = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read file");
        }

        CsvStatementParser.Result parsed;
        try {
            parsed = parser.parse(text);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        if (parsed.rows().isEmpty()) {
            String why = parsed.errors().isEmpty() ? "no data rows" : parsed.errors().get(0);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No valid transactions found (" + why + ")");
        }

        ImportPeriod period = ImportPeriod.of(
                parsed.rows().stream().map(CsvStatementParser.Row::date).toList());
        Map<String, Integer> seen = new HashMap<>();
        List<String> hashes = new ArrayList<>();
        for (CsvStatementParser.Row r : parsed.rows()) {
            String base = r.date() + "|" + r.description().toLowerCase() + "|" + r.amount().toPlainString()
                    + "|" + (r.balance() == null ? "" : r.balance().toPlainString());
            int n = seen.merge(base, 1, Integer::sum);
            hashes.add(sha256(base + "#" + n));
        }

        Set<String> existing = new HashSet<>();
        for (int i = 0; i < hashes.size(); i += HASH_CHUNK) {
            existing.addAll(txs.findExistingHashes(userId, hashes.subList(i, Math.min(i + HASH_CHUNK, hashes.size()))));
        }

        String cleanBank = bank == null || bank.isBlank() ? null : bank.trim();
        if (cleanBank != null && cleanBank.length() > 50) {
            cleanBank = cleanBank.substring(0, 50);
        }

        List<CsvStatementParser.Row> rows = parsed.rows();
        int duplicates = 0;
        List<Integer> keep = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            if (existing.contains(hashes.get(i))) {
                duplicates++;
            } else {
                keep.add(i);
            }
        }

        BankImport newImport = new BankImport(userId, filename, cleanBank,
                parsed.totalRows(), keep.size(), duplicates, parsed.errorCount());
        newImport.setCoverage(accountId, period.start(), period.end());
        BankImport imp = imports.save(newImport);

        List<BankTransaction> toSave = new ArrayList<>();
        for (int i : keep) {
            CsvStatementParser.Row r = rows.get(i);
            toSave.add(new BankTransaction(userId, imp.getId(), r.date(), r.description(),
                    r.amount(), r.balance(), hashes.get(i)));
        }
        txs.saveAll(toSave);

        return BankImportResponse.from(imp, parsed.errors());
    }

    public List<BankImport> listImports(UUID userId) {
        return imports.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void deleteImport(UUID userId, UUID id) {
        BankImport imp = imports.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found"));
        imports.delete(imp);
    }

    public List<BankTransaction> listTransactions(UUID userId, LocalDate from, LocalDate to, int limit) {
        LocalDate f = from == null ? LocalDate.of(1900, 1, 1) : from;
        LocalDate t = to == null ? LocalDate.of(2999, 12, 31) : to;
        int size = Math.min(Math.max(limit, 1), 1000);
        return txs.findByUserIdAndTxDateBetweenOrderByTxDateDescCreatedAtDesc(userId, f, t, PageRequest.of(0, size));
    }

    private static String sha256(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : d) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

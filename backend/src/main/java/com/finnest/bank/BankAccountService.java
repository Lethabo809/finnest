package com.finnest.bank;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BankAccountService {

    static final int MAX_ACCOUNTS = 10;

    private final BankAccountRepository accounts;

    public BankAccountService(BankAccountRepository accounts) {
        this.accounts = accounts;
    }

    @Transactional
    public BankAccount create(UUID userId, BankAccountRequest req) {
        if (accounts.countByUserId(userId) >= MAX_ACCOUNTS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You can add up to " + MAX_ACCOUNTS + " accounts");
        }
        return accounts.save(new BankAccount(userId, req.bankName().trim(), req.nickname().trim()));
    }

    public List<BankAccount> list(UUID userId) {
        return accounts.findByUserIdOrderByCreatedAtAsc(userId);
    }

    public BankAccount get(UUID userId, UUID id) {
        return accounts.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        accounts.delete(get(userId, id));
    }
}

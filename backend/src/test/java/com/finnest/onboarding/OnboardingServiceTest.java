package com.finnest.onboarding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.finnest.bank.BankAccount;
import com.finnest.bank.BankAccountRepository;
import com.finnest.bank.BankImport;
import com.finnest.bank.BankImportRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class OnboardingServiceTest {

    private final JdbcTemplate jdbc = Mockito.mock(JdbcTemplate.class);
    private final BankAccountRepository accounts = Mockito.mock(BankAccountRepository.class);
    private final BankImportRepository imports = Mockito.mock(BankImportRepository.class);
    private final OnboardingService service = new OnboardingService(jdbc, accounts, imports);
    private final UUID userId = UUID.randomUUID();

    private BankImport anImport() {
        return new BankImport(userId, "statement.csv", "Capitec", 10, 10, 0, 0);
    }

    @Test
    void cannotAssignToAnotherUsersAccount() {
        BankImport imp = anImport();
        UUID accountId = UUID.randomUUID();
        Mockito.when(imports.findByIdAndUserId(imp.getId(), userId)).thenReturn(Optional.of(imp));
        Mockito.when(accounts.findByIdAndUserId(accountId, userId)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.assignImport(userId, imp.getId(), accountId));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void assignsAnImportToYourOwnAccount() {
        BankImport imp = anImport();
        BankAccount acct = new BankAccount(userId, "Capitec", "Main");
        Mockito.when(imports.findByIdAndUserId(imp.getId(), userId)).thenReturn(Optional.of(imp));
        Mockito.when(accounts.findByIdAndUserId(acct.getId(), userId)).thenReturn(Optional.of(acct));

        service.assignImport(userId, imp.getId(), acct.getId());

        assertEquals(acct.getId(), imp.getAccountId());
    }

    @Test
    void cannotLowerTheCountBelowExistingAccounts() {
        Mockito.when(accounts.countByUserId(userId)).thenReturn(3L);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.setAccountCount(userId, 2));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void rejectsACountOutsideOneToTen() {
        ResponseStatusException low = assertThrows(ResponseStatusException.class,
                () -> service.setAccountCount(userId, 0));
        ResponseStatusException high = assertThrows(ResponseStatusException.class,
                () -> service.setAccountCount(userId, 11));

        assertEquals(HttpStatus.BAD_REQUEST, low.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, high.getStatusCode());
    }
}

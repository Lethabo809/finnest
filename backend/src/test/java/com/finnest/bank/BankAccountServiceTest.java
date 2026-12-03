package com.finnest.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class BankAccountServiceTest {

    private final BankAccountRepository repo = Mockito.mock(BankAccountRepository.class);
    private final BankAccountService service = new BankAccountService(repo);
    private final UUID userId = UUID.randomUUID();

    @Test
    void anotherUsersAccountIsNotFound() {
        UUID id = UUID.randomUUID();
        Mockito.when(repo.findByIdAndUserId(id, userId)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.get(userId, id));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void refusesAnEleventhAccount() {
        Mockito.when(repo.countByUserId(userId)).thenReturn(10L);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.create(userId, new BankAccountRequest("Capitec", "Main")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void trimsNamesWhenCreating() {
        Mockito.when(repo.countByUserId(userId)).thenReturn(0L);
        Mockito.when(repo.save(Mockito.any(BankAccount.class))).thenAnswer(i -> i.getArgument(0));

        BankAccount a = service.create(userId, new BankAccountRequest("  Capitec ", " Main "));

        assertEquals("Capitec", a.getBankName());
        assertEquals("Main", a.getNickname());
    }
}

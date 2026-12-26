package ru.netology.transfer;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class TransferServiceTest {
    private final Journal journal = mock(Journal.class);
    private final TransferService service = new TransferService(journal);
    private final String from = "4111111111111111";
    private final String to = "5555555555554444";

    private String create(long value) {
        return service.create(new Transfer(from, "12/35", "123", to, new Amount(value, "RUR")));
    }

    @Test
    void chargesOnceWithRoundedFee() {
        var confirmation = new Confirmation(create(1050), "0000");
        assertEquals(10_000_000, service.balance(from));
        service.confirm(confirmation);
        assertThrows(IllegalArgumentException.class, () -> service.confirm(confirmation));
        assertEquals(9_998_939, service.balance(from));
        assertEquals(5_001_050, service.balance(to));
        verify(journal).write(argThat(op -> op.fee() == 11), eq("SUCCESS"));
    }

    @Test
    void wrongCodeAllowsRetry() {
        String id = create(100);
        assertThrows(IllegalArgumentException.class, () -> service.confirm(new Confirmation(id, "1111")));
        assertEquals(10_000_000, service.balance(from));
        service.confirm(new Confirmation(id, "0000"));
        verify(journal).write(any(), eq("INVALID_CODE"));
    }

    @Test
    void checksFundsAgainAfterAnotherTransfer() {
        String first = create(6_000_000);
        String second = create(6_000_000);
        service.confirm(new Confirmation(first, "0000"));
        assertThrows(IllegalArgumentException.class, () -> service.confirm(new Confirmation(second, "0000")));
        assertEquals(3_940_000, service.balance(from));
    }

    @Test
    void rejectsOverflowAndInsufficientFee() {
        assertThrows(IllegalArgumentException.class, () -> create(Long.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> create(10_000_000));
        verify(journal, times(2)).write(any(), eq("INSUFFICIENT_FUNDS"));
    }

    @Test
    void journalFailureStopsDebit() {
        var confirmation = new Confirmation(create(100), "0000");
        doThrow(new RuntimeException()).when(journal).write(any(), eq("SUCCESS"));
        assertThrows(RuntimeException.class, () -> service.confirm(confirmation));
        assertEquals(10_000_000, service.balance(from));
    }
}

package ru.netology.transfer;

import org.springframework.stereotype.Service;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
class TransferService {
    private static final String FIRST = "4111111111111111";
    private static final String SECOND = "5555555555554444";
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MM/yy");
    private final Map<String, Long> balances = new HashMap<>(Map.of(
            FIRST, 10_000_000L, SECOND, 5_000_000L));
    private final Map<String, Operation> pending = new HashMap<>();
    private final Journal journal;

    TransferService(Journal journal) {
        this.journal = journal;
    }

    synchronized String create(Transfer input) {
        String from = input.cardFromNumber();
        String to = input.cardToNumber();
        long value = input.amount().value();
        long fee = value / 100 + (value % 100 >= 50 ? 1 : 0);
        Operation op = new Operation(UUID.randomUUID().toString(), from, to, value, fee);
        if (!balances.containsKey(from) || !balances.containsKey(to) || from.equals(to)) {
            throw reject(op, "INVALID_CARDS", "Проверьте номера карт");
        }
        if (!"12/35".equals(input.cardFromValidTill()) || !"123".equals(input.cardFromCVV())
                || YearMonth.parse("12/35", FORMAT).isBefore(YearMonth.now())) {
            throw reject(op, "INVALID_DETAILS", "Неверные реквизиты или карта просрочена");
        }
        checkFunds(op);
        journal.write(op, "PENDING");
        pending.put(op.id(), op);
        return op.id();
    }

    synchronized void confirm(Confirmation request) {
        Operation op = pending.get(request.operationId());
        if (op == null) {
            throw new IllegalArgumentException("Операция не найдена или уже завершена");
        }
        if (!"0000".equals(request.code())) {
            throw reject(op, "INVALID_CODE", "Неверный код");
        }
        // После создания заявки остаток мог измениться.
        checkFunds(op);
        journal.write(op, "SUCCESS");
        balances.put(op.from(), balances.get(op.from()) - op.value() - op.fee());
        balances.put(op.to(), balances.get(op.to()) + op.value());
        pending.remove(op.id());
    }

    private void checkFunds(Operation op) {
        if (balances.get(op.from()) - op.value() < op.fee()) {
            throw reject(op, "INSUFFICIENT_FUNDS", "Недостаточно средств с учётом комиссии");
        }
    }

    private IllegalArgumentException reject(Operation op, String status, String message) {
        journal.write(op, status);
        return new IllegalArgumentException(message);
    }

    synchronized long balance(String number) {
        return balances.get(number);
    }
}

record Operation(String id, String from, String to, long value, long fee) {}

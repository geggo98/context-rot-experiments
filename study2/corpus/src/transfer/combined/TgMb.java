import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money addend) {
        return new Money(amount.add(addend.amount));
    }

    Money minus(Money deduction) {
        return new Money(amount.subtract(deduction.amount));
    }

    boolean covers(Money required) {
        return amount.compareTo(required.amount) >= 0;
    }
}

record Iban(String code) {}

sealed interface TransferStatus permits Requested, Executed, Rejected {}
record Requested() implements TransferStatus {}
record Executed() implements TransferStatus {}
record Rejected() implements TransferStatus {}

record Transfer(Iban creditor, Money principal, Money fee) {
    Money debit() {
        return principal.plus(fee);
    }
}

class Account {
    static Account current;
    Iban iban;
    Money balance;
    Money dailyLimit;
    List<Transfer> booked = new ArrayList<>();
    TransferStatus lastStatus = new Requested();
    Money turnover = new Money(BigDecimal.ZERO);

    void book(Transfer transfer) {
        Money debit = transfer.debit();
        if (!balance.covers(debit) || !dailyLimit.covers(turnover.plus(debit))) {
            lastStatus = new Rejected();
            return;
        }
        booked.add(transfer);
        balance = balance.minus(debit);
        turnover = turnover.plus(debit);
        lastStatus = new Executed();
    }

    boolean isLastExecuted() {
        return lastStatus instanceof Executed;
    }
}

class TransferDesk {
    static void executeAll(Iban iban, Money balance, Money dailyLimit, List<Transfer> transfers) throws InterruptedException {
        Account.current = new Account();
        Account.current.iban = iban;
        Account.current.balance = balance;
        Account.current.dailyLimit = dailyLimit;
        Thread worker = new Thread(() -> {
            for (Transfer transfer : transfers) {
                Account.current.book(transfer);
            }
        });
        worker.start();
        worker.join();
    }
}
//---HARNESS---
class Harness {
    static Money eur(String text) {
        return new Money(new BigDecimal(text));
    }

    static Transfer to(String creditor, String principal, String fee) {
        return new Transfer(new Iban(creditor), eur(principal), eur(fee));
    }

    public static void main(String[] args) throws Exception {
        TransferDesk.executeAll(new Iban("DE01"), eur("1000.00"), eur("500.00"), List.of(to("DE02", "250.50", "0.35"), to("FR01", "900.00", "5.00"), to("DE03", "300.00", "5.00"), to("FR02", "100.00", "5.00")));
        System.out.printf("%.2f %.2f %b %d%n", Account.current.balance.amount(), Account.current.turnover.amount(), Account.current.isLastExecuted(), Account.current.booked.size());
    }
}

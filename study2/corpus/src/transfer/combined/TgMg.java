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

record Account(Iban iban, Money balance, Money dailyLimit, List<Transfer> booked, TransferStatus lastStatus) {
    Account {
        booked = List.copyOf(booked);
    }

    static Account opened(Iban iban, Money balance, Money dailyLimit) {
        return new Account(iban, balance, dailyLimit, List.of(), new Requested());
    }

    Account book(Transfer transfer) {
        Money debit = transfer.debit();
        if (!balance.covers(debit) || !dailyLimit.covers(turnover().plus(debit))) {
            return new Account(iban, balance, dailyLimit, booked, new Rejected());
        }
        List<Transfer> extended = new ArrayList<>(booked);
        extended.add(transfer);
        return new Account(iban, balance.minus(debit), dailyLimit, extended, new Executed());
    }

    Money turnover() {
        return booked.stream().map(Transfer::debit).reduce(new Money(BigDecimal.ZERO), Money::plus);
    }

    boolean isLastExecuted() {
        return lastStatus instanceof Executed;
    }
}

class TransferDesk {
    static Account executeAll(Iban iban, Money balance, Money dailyLimit, List<Transfer> transfers) {
        Account account = Account.opened(iban, balance, dailyLimit);
        for (Transfer transfer : transfers) {
            account = account.book(transfer);
        }
        return account;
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

    public static void main(String[] args) {
        Account account = TransferDesk.executeAll(new Iban("DE01"), eur("1000.00"), eur("500.00"), List.of(to("DE02", "250.50", "0.35"), to("FR01", "900.00", "5.00"), to("DE03", "300.00", "5.00"), to("FR02", "100.00", "5.00")));
        System.out.printf("%.2f %.2f %b %d%n", account.balance().amount(), account.turnover().amount(), account.isLastExecuted(), account.booked().size());
    }
}

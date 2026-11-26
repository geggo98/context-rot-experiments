import java.math.BigDecimal;

record Money(BigDecimal amount) {
    Money plus(Money addend) {
        return new Money(amount.add(addend.amount));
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

record Account(Iban iban, Money balance) {}

record Transfer(Account debtor, Iban creditor, Money principal, Money fee, TransferStatus status) {
    Money debit() {
        return principal.plus(fee);
    }

    boolean isFunded() {
        return debtor.balance().covers(debit());
    }

    boolean isSettled() {
        return status instanceof Executed;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Account debtor = new Account(new Iban("DE01"), new Money(new BigDecimal("500.00")));
        Transfer transfer = new Transfer(debtor, new Iban("DE02"), new Money(new BigDecimal("120.00")), new Money(new BigDecimal("0.35")), new Executed());
        System.out.printf("%.2f %b %b%n", transfer.debit().amount(), transfer.isFunded(), transfer.isSettled());
    }
}

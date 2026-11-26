import java.math.BigDecimal;

record Iban(String value) {}

record Money(BigDecimal amount) {
    boolean isLessThan(Money threshold) {
        return amount.compareTo(threshold.amount) < 0;
    }

    Money plus(Money addend) {
        return new Money(amount.add(addend.amount));
    }

    Money minus(Money deduction) {
        return new Money(amount.subtract(deduction.amount));
    }
}

class Account {
    private final Iban iban;
    private Money balance;

    Account(Iban iban, Money openingBalance) {
        this.iban = iban;
        this.balance = openingBalance;
    }

    Iban iban() {
        return iban;
    }

    Money balance() {
        return balance;
    }

    boolean covers(Money requested) {
        return !balance.isLessThan(requested);
    }

    void withdraw(Money debit) {
        if (!covers(debit)) {
            throw new IllegalStateException();
        }
        balance = balance.minus(debit);
    }

    void deposit(Money credit) {
        balance = balance.plus(credit);
    }
}

enum TransferStatus { PENDING, BOOKED, REJECTED }

class Transfer {
    private final Account source;
    private final Account target;
    private final Money amount;
    private TransferStatus status = TransferStatus.PENDING;

    Transfer(Account source, Account target, Money amount) {
        if (source.iban().equals(target.iban())) {
            throw new IllegalArgumentException();
        }
        this.source = source;
        this.target = target;
        this.amount = amount;
    }

    void execute() {
        if (status != TransferStatus.PENDING) {
            throw new IllegalStateException();
        }
        if (!source.covers(amount)) {
            status = TransferStatus.REJECTED;
            return;
        }
        source.withdraw(amount);
        target.deposit(amount);
        status = TransferStatus.BOOKED;
    }

    boolean isBooked() {
        return status == TransferStatus.BOOKED;
    }

    boolean isRejected() {
        return status == TransferStatus.REJECTED;
    }
}
//---HARNESS---
class Harness {
    static Money money(String text) {
        return new Money(new BigDecimal(text));
    }

    static String plain(Money money) {
        return money.amount().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Account source = new Account(new Iban("A"), money("100.00"));
        Account target = new Account(new Iban("B"), money("20.00"));
        Transfer booked = new Transfer(source, target, money("30.50"));
        booked.execute();
        System.out.println(booked.isBooked());
        System.out.println(plain(source.balance()));
        System.out.println(plain(target.balance()));
        Transfer overdraft = new Transfer(source, target, money("500.00"));
        overdraft.execute();
        System.out.println(overdraft.isBooked());
        System.out.println(overdraft.isRejected());
        System.out.println(plain(source.balance()));
        boolean withdrawRejected = false;
        try {
            source.withdraw(money("500.00"));
        } catch (IllegalStateException e) {
            withdrawRejected = true;
        }
        System.out.println(withdrawRejected);
        boolean repeatRejected = false;
        try {
            booked.execute();
        } catch (IllegalStateException e) {
            repeatRejected = true;
        }
        System.out.println(repeatRejected);
        boolean sameAccountRejected = false;
        try {
            new Transfer(source, source, money("1.00"));
        } catch (IllegalArgumentException e) {
            sameAccountRejected = true;
        }
        System.out.println(sameAccountRejected);
    }
}

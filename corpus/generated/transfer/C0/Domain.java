import java.math.BigDecimal;

record Iban(String value) {}

record Money(BigDecimal amount) {
    // True when this amount is smaller than the other one.
    boolean isLessThan(Money other) {
        return amount.compareTo(other.amount) < 0;
    }

    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    // Subtracts the other amount from this one.
    Money minus(Money other) {
        return new Money(amount.subtract(other.amount));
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

    // True when the balance is at least the requested amount.
    boolean covers(Money amount) {
        return !balance.isLessThan(amount);
    }

    // Rejects a withdrawal that would overdraw the account.
    void withdraw(Money amount) {
        if (!covers(amount)) {
            throw new IllegalStateException();
        }
        balance = balance.minus(amount);
    }

    // Increases the balance by the amount.
    void deposit(Money amount) {
        balance = balance.plus(amount);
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

    // Marks the transfer as rejected if the source cannot cover it, otherwise moves the money.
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

    // True only after the money has been moved.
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

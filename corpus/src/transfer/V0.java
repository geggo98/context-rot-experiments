import java.math.BigDecimal;

record Iban(String value) {}

record Money(BigDecimal amount) {
    boolean isLessThan(Money other) {
        return amount.compareTo(other.amount) ⟦s01:cond⟧< 0;
    }

    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money minus(Money other) {
        return new Money(amount.⟦s02:call⟧subtract(other.amount));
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

    boolean covers(Money amount) {
        return !balance.isLessThan(amount);
    }

    void withdraw(Money amount) {
        if (!⟦s03:cond⟧covers(amount)) {
            throw new IllegalStateException();
        }
        balance = balance.minus(amount);
    }

    void deposit(⟦s04:type⟧Money amount) {
        balance = balance.plus(⟦s05:arg⟧amount⟦s06:syntax⟧);
    }
}

enum TransferStatus { PENDING, BOOKED, REJECTED }

class Transfer {
    private final Account source;
    private final Account target;
    private final Money amount;
    private TransferStatus status = TransferStatus.PENDING;

    Transfer(Account source, ⟦s07:type⟧Account target, Money amount) {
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
        if (!source.covers(amount)) ⟦s08:syntax⟧{
            status = TransferStatus.⟦s09:arg⟧REJECTED;
            return;
        }
        source.⟦s10:call⟧withdraw(amount);
        target.⟦s11:call⟧deposit(amount);
        status = TransferStatus.BOOKED;
    }

    boolean isBooked() {
        return ⟦s12:return⟧status == TransferStatus.BOOKED;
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

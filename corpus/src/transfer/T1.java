import java.math.BigDecimal;

class Account {
    private final String iban;
    private BigDecimal balance;

    Account(String iban, BigDecimal openingBalance) {
        this.iban = iban;
        this.balance = openingBalance;
    }

    String iban() {
        return iban;
    }

    BigDecimal balance() {
        return balance;
    }

    boolean covers(BigDecimal amount) {
        return balance.compareTo(amount) ⟦s01:cond⟧>= 0;
    }

    void withdraw(BigDecimal amount) {
        if (!⟦s03:cond⟧covers(amount)) {
            throw new IllegalStateException();
        }
        balance = balance.⟦s02:call⟧subtract(amount);
    }

    void deposit(⟦s04:type⟧BigDecimal amount) {
        balance = balance.add(⟦s05:arg⟧amount⟦s06:syntax⟧);
    }
}

class Transfer {
    private final Account source;
    private final Account target;
    private final BigDecimal amount;
    private String status = "PENDING";

    Transfer(Account source, ⟦s07:type⟧Account target, BigDecimal amount) {
        if (source.iban().equals(target.iban())) {
            throw new IllegalArgumentException();
        }
        this.source = source;
        this.target = target;
        this.amount = amount;
    }

    void execute() {
        if (!status.equals("PENDING")) {
            throw new IllegalStateException();
        }
        if (!source.covers(amount)) ⟦s08:syntax⟧{
            status = ⟦s09:arg⟧"REJECTED";
            return;
        }
        source.⟦s10:call⟧withdraw(amount);
        target.⟦s11:call⟧deposit(amount);
        status = "BOOKED";
    }

    boolean isBooked() {
        return ⟦s12:return⟧status.equals("BOOKED");
    }

    boolean isRejected() {
        return status.equals("REJECTED");
    }
}
//---HARNESS---
class Harness {
    static BigDecimal money(String text) {
        return new BigDecimal(text);
    }

    static String plain(BigDecimal money) {
        return money.stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Account source = new Account("A", money("100.00"));
        Account target = new Account("B", money("20.00"));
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

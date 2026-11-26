import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

class Account {
    private final Map<String, Object> state = new HashMap<>();

    Account(Object iban, Object openingBalance) {
        state.put("iban", iban);
        state.put("balance", openingBalance);
    }

    Object iban() {
        return state.get("iban");
    }

    Object balance() {
        return state.get("balance");
    }

    Object covers(Object amount) {
        return ((BigDecimal) state.get("balance")).compareTo((BigDecimal) amount) ⟦s01:cond⟧>= 0;
    }

    void withdraw(Object amount) {
        if (!(Boolean) ⟦s03:cond⟧covers(amount)) {
            throw new IllegalStateException();
        }
        state.put("balance", ((BigDecimal) state.get("balance")).⟦s02:call⟧subtract((BigDecimal) amount));
    }

    void deposit(⟦s04:type⟧Object amount) {
        state.put("balance", ((BigDecimal) state.get("balance")).add((BigDecimal) ⟦s05:arg⟧amount⟦s06:syntax⟧));
    }
}

class Transfer {
    private final Map<String, Object> state = new HashMap<>();

    Transfer(Object source, ⟦s07:type⟧Object target, Object amount) {
        if (((Account) source).iban().equals(((Account) target).iban())) {
            throw new IllegalArgumentException();
        }
        state.put("source", source);
        state.put("target", target);
        state.put("amount", amount);
        state.put("status", "PENDING");
    }

    void execute() {
        if (!state.get("status").equals("PENDING")) {
            throw new IllegalStateException();
        }
        Account source = (Account) state.get("source");
        Account target = (Account) state.get("target");
        if (!(Boolean) source.covers(state.get("amount"))) ⟦s08:syntax⟧{
            state.put("status", ⟦s09:arg⟧"REJECTED");
            return;
        }
        source.⟦s10:call⟧withdraw(state.get("amount"));
        target.⟦s11:call⟧deposit(state.get("amount"));
        state.put("status", "BOOKED");
    }

    Object isBooked() {
        return ⟦s12:return⟧state.get("status").equals("BOOKED");
    }

    Object isRejected() {
        return state.get("status").equals("REJECTED");
    }
}
//---HARNESS---
class Harness {
    static Object money(String text) {
        return new BigDecimal(text);
    }

    static String plain(Object money) {
        return ((BigDecimal) money).stripTrailingZeros().toPlainString();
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

class BankManager {
    private final List<String> ibans = new ArrayList<>();
    private final List<BigDecimal> balances = new ArrayList<>();
    private final List<Integer> sources = new ArrayList<>();
    private final List<Integer> targets = new ArrayList<>();
    private final List<BigDecimal> amounts = new ArrayList<>();
    private final List<Integer> statuses = new ArrayList<>();
    private final List<String> auditLog = new ArrayList<>();
    private int statementsSent = 0;

    int openAccount(String iban, BigDecimal openingBalance) {
        ibans.add(iban);
        balances.add(openingBalance);
        return ibans.size() - 1;
    }

    BigDecimal balance(int account) {
        return balances.get(account);
    }

    boolean covers(int account, BigDecimal amount) {
        return balances.get(account).compareTo(amount) ⟦s01:cond⟧>= 0;
    }

    void withdraw(int account, BigDecimal amount) {
        if (!⟦s03:cond⟧covers(account, amount)) {
            throw new IllegalStateException();
        }
        balances.set(account, balances.get(account).⟦s02:call⟧subtract(amount));
    }

    void sendStatement() {
        statementsSent++;
    }

    void deposit(int account, ⟦s04:type⟧BigDecimal amount) {
        balances.set(account, balances.get(account).add(⟦s05:arg⟧amount⟦s06:syntax⟧));
    }

    int createTransfer(int source, ⟦s07:type⟧int target, BigDecimal amount) {
        if (ibans.get(source).equals(ibans.get(target))) {
            throw new IllegalArgumentException();
        }
        sources.add(source);
        targets.add(target);
        amounts.add(amount);
        statuses.add(0);
        auditLog.add(ibans.get(source));
        return statuses.size() - 1;
    }

    int exportAuditSize() {
        return auditLog.size();
    }

    void execute(int transfer) {
        if (statuses.get(transfer) != 0) {
            throw new IllegalStateException();
        }
        if (!covers(sources.get(transfer), amounts.get(transfer))) ⟦s08:syntax⟧{
            statuses.set(transfer, ⟦s09:arg⟧2);
            return;
        }
        ⟦s10:call⟧withdraw(sources.get(transfer), amounts.get(transfer));
        ⟦s11:call⟧deposit(targets.get(transfer), amounts.get(transfer));
        statuses.set(transfer, 1);
        sendStatement();
    }

    boolean isBooked(int transfer) {
        return ⟦s12:return⟧statuses.get(transfer) == 1;
    }

    boolean isRejected(int transfer) {
        return statuses.get(transfer) == 2;
    }
}
//---HARNESS---
class Harness {
    static String plain(BigDecimal money) {
        return money.stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        BankManager bank = new BankManager();
        int source = bank.openAccount("A", new BigDecimal("100.00"));
        int target = bank.openAccount("B", new BigDecimal("20.00"));
        int booked = bank.createTransfer(source, target, new BigDecimal("30.50"));
        bank.execute(booked);
        System.out.println(bank.isBooked(booked));
        System.out.println(plain(bank.balance(source)));
        System.out.println(plain(bank.balance(target)));
        int overdraft = bank.createTransfer(source, target, new BigDecimal("500.00"));
        bank.execute(overdraft);
        System.out.println(bank.isBooked(overdraft));
        System.out.println(bank.isRejected(overdraft));
        System.out.println(plain(bank.balance(source)));
        boolean withdrawRejected = false;
        try {
            bank.withdraw(source, new BigDecimal("500.00"));
        } catch (IllegalStateException e) {
            withdrawRejected = true;
        }
        System.out.println(withdrawRejected);
        boolean repeatRejected = false;
        try {
            bank.execute(booked);
        } catch (IllegalStateException e) {
            repeatRejected = true;
        }
        System.out.println(repeatRejected);
        boolean sameAccountRejected = false;
        try {
            bank.createTransfer(source, source, new BigDecimal("1.00"));
        } catch (IllegalArgumentException e) {
            sameAccountRejected = true;
        }
        System.out.println(sameAccountRejected);
    }
}

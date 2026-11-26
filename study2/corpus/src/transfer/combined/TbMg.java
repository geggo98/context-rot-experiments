import java.util.ArrayList;
import java.util.List;

record Transfer(int creditor, double principal, double fee) {
    double debit() {
        return principal + fee;
    }
}

// lastStatus: executed == true, requested == false, rejected == null
record Account(String iban, float balance, float dailyLimit, List<Transfer> booked, Boolean lastStatus) {
    Account {
        booked = List.copyOf(booked);
    }

    static Account opened(String iban, float balance, float dailyLimit) {
        return new Account(iban, balance, dailyLimit, List.of(), Boolean.FALSE);
    }

    Account book(Transfer transfer) {
        double debit = transfer.debit();
        if (balance < debit || dailyLimit < turnover() + debit) {
            return new Account(iban, balance, dailyLimit, booked, null);
        }
        List<Transfer> extended = new ArrayList<>(booked);
        extended.add(transfer);
        return new Account(iban, balance - (float) debit, dailyLimit, extended, Boolean.TRUE);
    }

    float turnover() {
        return (float) booked.stream().mapToDouble(Transfer::debit).sum();
    }

    Boolean isLastExecuted() {
        return lastStatus != null && lastStatus;
    }
}

class TransferDesk {
    static Account executeAll(String iban, float balance, float dailyLimit, List<Transfer> transfers) {
        Account account = Account.opened(iban, balance, dailyLimit);
        for (Transfer transfer : transfers) {
            account = account.book(transfer);
        }
        return account;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Account account = TransferDesk.executeAll("DE01", 1000.00f, 500.00f, List.of(new Transfer(2, 250.50, 0.35), new Transfer(3, 900.00, 5.00), new Transfer(4, 300.00, 5.00), new Transfer(5, 100.00, 5.00)));
        System.out.printf("%.2f %.2f %b %d%n", account.balance(), account.turnover(), account.isLastExecuted(), account.booked().size());
    }
}

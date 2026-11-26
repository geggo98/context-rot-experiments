import java.util.ArrayList;
import java.util.List;

class Transfer {
    int creditor;
    double principal;
    double fee;

    Transfer(int creditor, double principal, double fee) {
        this.creditor = creditor;
        this.principal = principal;
        this.fee = fee;
    }

    double debit() {
        return principal + fee;
    }
}

class Account {
    static Account current;
    String iban;
    float balance;
    float dailyLimit;
    List<Transfer> booked = new ArrayList<>();
    // lastStatus: executed == true, requested == false, rejected == null
    Boolean lastStatus = Boolean.FALSE;
    float turnover;

    void book(Transfer transfer) {
        double debit = transfer.debit();
        if (balance < debit || dailyLimit < turnover + debit) {
            lastStatus = null;
            return;
        }
        booked.add(transfer);
        balance = balance - (float) debit;
        turnover = turnover + (float) debit;
        lastStatus = Boolean.TRUE;
    }

    Boolean isLastExecuted() {
        return lastStatus != null && lastStatus;
    }
}

class TransferDesk {
    static void executeAll(String iban, float balance, float dailyLimit, List<Transfer> transfers) throws InterruptedException {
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
    public static void main(String[] args) throws Exception {
        TransferDesk.executeAll("DE01", 1000.00f, 500.00f, List.of(new Transfer(2, 250.50, 0.35), new Transfer(3, 900.00, 5.00), new Transfer(4, 300.00, 5.00), new Transfer(5, 100.00, 5.00)));
        System.out.printf("%.2f %.2f %b %d%n", Account.current.balance, Account.current.turnover, Account.current.isLastExecuted(), Account.current.booked.size());
    }
}

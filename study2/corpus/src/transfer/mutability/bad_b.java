import java.util.ArrayList;
import java.util.List;

class Account {
    String iban;
    long balanceCents;
    List<String> bookings = new ArrayList<>();
}

class TransferDesk {
    static Account debtor = new Account();
    static Account creditor = new Account();
    static long pendingCents;

    static void open(long debtorCents, long creditorCents) {
        debtor.balanceCents = debtorCents;
        creditor.balanceCents = creditorCents;
    }

    static void execute(long cents, String reference) throws InterruptedException {
        pendingCents = cents;
        Thread poster = new Thread(() -> {
            debtor.balanceCents = debtor.balanceCents - pendingCents;
            debtor.bookings.add(reference);
            creditor.balanceCents = creditor.balanceCents + pendingCents;
            creditor.bookings.add(reference);
            pendingCents = 0;
        });
        poster.start();
        poster.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        TransferDesk.open(10000, 500);
        TransferDesk.execute(2500, "rent");
        System.out.println(TransferDesk.debtor.balanceCents + " " + TransferDesk.creditor.balanceCents + " " + TransferDesk.debtor.bookings.size());
    }
}

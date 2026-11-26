import java.util.ArrayList;
import java.util.List;

class Account {
    String iban;
    long balanceCents;
    List<String> bookings = new ArrayList<>();

    void setIban(String newIban) {
        iban = newIban;
    }

    void setBalanceCents(long newBalance) {
        balanceCents = newBalance;
    }

    void addBooking(String reference) {
        bookings.add(reference);
    }
}

class TransferDesk {
    static void execute(Account debtor, Account creditor, long cents, String reference) {
        debtor.setBalanceCents(debtor.balanceCents - cents);
        debtor.addBooking(reference);
        creditor.setBalanceCents(creditor.balanceCents + cents);
        creditor.addBooking(reference);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Account debtor = new Account();
        debtor.setIban("DE01");
        debtor.setBalanceCents(10000);
        Account creditor = new Account();
        creditor.setIban("DE02");
        creditor.setBalanceCents(500);
        TransferDesk.execute(debtor, creditor, 2500, "rent");
        System.out.println(debtor.balanceCents + " " + creditor.balanceCents + " " + debtor.bookings.size());
    }
}

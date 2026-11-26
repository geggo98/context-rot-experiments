import java.util.ArrayList;
import java.util.List;

record Account(String iban, long balanceCents, List<String> bookings) {
    Account {
        bookings = List.copyOf(bookings);
    }

    Account booked(long deltaCents, String reference) {
        List<String> extended = new ArrayList<>(bookings);
        extended.add(reference);
        return new Account(iban, balanceCents + deltaCents, extended);
    }
}

record Settlement(Account debtor, Account creditor) {}

class TransferDesk {
    static Settlement execute(Account debtor, Account creditor, long cents, String reference) {
        return new Settlement(debtor.booked(-cents, reference), creditor.booked(cents, reference));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Settlement settlement = TransferDesk.execute(new Account("DE01", 10000, List.of()), new Account("DE02", 500, List.of()), 2500, "rent");
        System.out.println(settlement.debtor().balanceCents() + " " + settlement.creditor().balanceCents() + " " + settlement.debtor().bookings().size());
    }
}

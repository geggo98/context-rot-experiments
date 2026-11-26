import java.util.List;

record Transfer(int cents, boolean urgent) {
    private static final int URGENT_FEE_CENTS = 150;

    int feeCents() {
        return urgent ? URGENT_FEE_CENTS : 0;
    }
}

class CollectiveTransfer {
    private static final int REBATE_MIN_TRANSFERS = 3;
    private static final int REBATE_DIVISOR = 2;

    static int debitCents(List<Transfer> transfers) {
        return principalCents(transfers) + feeCents(transfers);
    }

    private static int principalCents(List<Transfer> transfers) {
        return transfers.stream().mapToInt(Transfer::cents).sum();
    }

    private static int feeCents(List<Transfer> transfers) {
        int gross = transfers.stream().mapToInt(Transfer::feeCents).sum();
        return transfers.size() >= REBATE_MIN_TRANSFERS ? gross / REBATE_DIVISOR : gross;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(CollectiveTransfer.debitCents(List.of(new Transfer(10000, true), new Transfer(20000, false), new Transfer(5000, true))));
    }
}

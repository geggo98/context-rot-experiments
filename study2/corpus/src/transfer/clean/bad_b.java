import java.util.List;

record Transfer(int cents, boolean urgent) {}

class CollectiveTransfer {
    static int debitCents(List<Transfer> transfers, boolean withFees, boolean withRebate, boolean audit) {
        int sum = 0;
        for (Transfer t : transfers) {
            sum += t.cents();
            if (audit) {
                System.err.println("INSERT INTO audit VALUES (" + t.cents() + ")");
            }
        }
        if (!withFees) {
            return sum;
        }
        int fees = 0;
        for (Transfer t : transfers) {
            if (t.urgent()) {
                fees += 150;
            }
        }
        if (withRebate && transfers.size() >= 3) {
            int half = 0;
            for (Transfer t : transfers) {
                if (t.urgent()) {
                    half += 150;
                }
            }
            fees = half / 2;
        }
        return sum + fees;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(CollectiveTransfer.debitCents(List.of(new Transfer(10000, true), new Transfer(20000, false), new Transfer(5000, true)), true, true, false));
    }
}

import java.util.List;

record Transfer(int cents, boolean urgent) {}

class CollectiveTransfer {
    static int debitCents(List<Transfer> transfers) {
        int principal = 0;
        int gross = 0;
        int count = transfers.size();
        int index = 0;
        while (index < count) {
            Transfer current = transfers.get(index);
            int rowCents = current.cents();
            boolean rowUrgent = current.urgent();
            principal = principal + rowCents;
            if (rowUrgent) {
                gross = gross + 150;
            }
            index = index + 1;
        }
        int fees;
        if (count >= 3) {
            fees = gross / 2;
        } else {
            fees = gross;
        }
        int result = principal + fees;
        return result;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(CollectiveTransfer.debitCents(List.of(new Transfer(10000, true), new Transfer(20000, false), new Transfer(5000, true))));
    }
}

import java.util.ArrayList;
import java.util.List;

enum Channel { SEPA, INSTANT, SWIFT }

class Transfer {
    int cents;
    Channel channel;

    Transfer(int cents, Channel channel) {
        this.cents = cents;
        this.channel = channel;
    }
}

class FeeSchedule {
    static void compute(List<Transfer> transfers, int[] feesOut, List<Transfer> chargeableOut) {
        feesOut[0] = 0;
        for (int i = 0; i < transfers.size(); i++) {
            Transfer transfer = transfers.get(i);
            int fee = 0;
            if (transfer.channel == Channel.INSTANT) {
                fee = 50;
            } else if (transfer.channel == Channel.SWIFT) {
                fee = Math.max(transfer.cents * 3 / 1000, 500);
            }
            if (fee > 0) {
                chargeableOut.add(transfer);
            }
            feesOut[0] = feesOut[0] + fee;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Transfer> transfers = List.of(new Transfer(100000, Channel.SEPA), new Transfer(20000, Channel.INSTANT), new Transfer(400000, Channel.SWIFT));
        int[] fees = new int[1];
        List<Transfer> chargeable = new ArrayList<>();
        FeeSchedule.compute(transfers, fees, chargeable);
        System.out.println(fees[0] + " " + chargeable.size());
    }
}

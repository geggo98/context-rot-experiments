import java.util.ArrayList;
import java.util.List;

enum Channel { SEPA, INSTANT, SWIFT }

class Transfer {
    static int totalFees;
    static List<Transfer> chargeable = new ArrayList<>();
    int cents;
    Channel channel;

    Transfer(int cents, Channel channel) {
        this.cents = cents;
        this.channel = channel;
    }

    int getFeeCents() {
        int fee = 0;
        if (channel == Channel.INSTANT) {
            fee = 50;
        } else if (channel == Channel.SWIFT) {
            fee = Math.max(cents * 3 / 1000, 500);
        }
        totalFees = totalFees + fee;
        if (fee > 0) {
            chargeable.add(this);
        }
        return fee;
    }
}

class FeeSchedule {
    static void review(List<Transfer> transfers) {
        transfers.forEach(transfer -> transfer.getFeeCents());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Transfer> transfers = List.of(new Transfer(100000, Channel.SEPA), new Transfer(20000, Channel.INSTANT), new Transfer(400000, Channel.SWIFT));
        FeeSchedule.review(transfers);
        System.out.println(Transfer.totalFees + " " + Transfer.chargeable.size());
    }
}

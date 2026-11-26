import java.util.ArrayList;
import java.util.List;

class Damage {
    int cents;
    int coveredPercent;

    Damage(int cents, int coveredPercent) {
        this.cents = cents;
        this.coveredPercent = coveredPercent;
    }
}

class Settlement {
    static void settle(List<Damage> damages, int[] payoutOut, List<Damage> declinedOut) {
        payoutOut[0] = 0;
        for (int i = 0; i < damages.size(); i++) {
            Damage damage = damages.get(i);
            int reimbursed = damage.cents * damage.coveredPercent / 100;
            if (reimbursed == 0) {
                declinedOut.add(damage);
            }
            payoutOut[0] = payoutOut[0] + reimbursed;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Damage> damages = List.of(new Damage(40000, 100), new Damage(10000, 70), new Damage(5000, 0));
        int[] payout = new int[1];
        List<Damage> declined = new ArrayList<>();
        Settlement.settle(damages, payout, declined);
        System.out.println(payout[0] + " " + declined.size());
    }
}

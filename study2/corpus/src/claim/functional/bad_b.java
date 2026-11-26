import java.util.ArrayList;
import java.util.List;

class Damage {
    static int payout;
    static List<Damage> declined = new ArrayList<>();
    int cents;
    int coveredPercent;

    Damage(int cents, int coveredPercent) {
        this.cents = cents;
        this.coveredPercent = coveredPercent;
    }

    int getReimbursed() {
        int reimbursed = cents * coveredPercent / 100;
        payout = payout + reimbursed;
        if (reimbursed == 0) {
            declined.add(this);
        }
        return reimbursed;
    }
}

class Settlement {
    static void inspect(List<Damage> damages) {
        damages.forEach(damage -> damage.getReimbursed());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Damage> damages = List.of(new Damage(40000, 100), new Damage(10000, 70), new Damage(5000, 0));
        Settlement.inspect(damages);
        System.out.println(Damage.payout + " " + Damage.declined.size());
    }
}

import java.util.List;

record Damage(String part, int cents) {}

class Settlement {
    static int payout(List<Damage> damages, boolean deduct, boolean onlyLoss, boolean audit) {
        int loss = 0;
        for (Damage d : damages) {
            loss += d.cents();
            if (audit) {
                System.err.println("INSERT INTO audit VALUES ('" + d.part() + "')");
            }
        }
        if (onlyLoss) {
            return loss;
        }
        int rest = 0;
        for (Damage d : damages) {
            rest += d.cents();
        }
        if (deduct) {
            rest = rest > 15000 ? rest - 15000 : 0;
        }
        return rest > 200000 ? 200000 : rest;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Settlement.payout(List.of(new Damage("door", 120000), new Damage("roof", 130000)), true, false, false));
    }
}

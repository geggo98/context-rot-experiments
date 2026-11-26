import java.util.List;

record Damage(String part, int cents) {}

class Settlement {
    static int payout(List<Damage> damages) {
        int loss = 0;
        int index = 0;
        while (index < damages.size()) {
            Damage current = damages.get(index);
            int currentCents = current.cents();
            loss = loss + currentCents;
            index = index + 1;
        }
        int remaining = loss - 15000;
        if (remaining < 0) {
            remaining = 0;
        }
        int result;
        if (remaining > 200000) {
            result = 200000;
        } else {
            result = remaining;
        }
        return result;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Settlement.payout(List.of(new Damage("door", 120000), new Damage("roof", 130000))));
    }
}

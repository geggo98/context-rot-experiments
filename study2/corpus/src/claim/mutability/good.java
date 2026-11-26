import java.util.ArrayList;
import java.util.List;

record Damage(String part, int cents) {
    Damage reassessed(int newCents) {
        return new Damage(part, newCents);
    }
}

record Claim(String policy, List<Damage> damages) {
    Claim {
        damages = List.copyOf(damages);
    }

    Claim withDamage(Damage damage) {
        List<Damage> known = new ArrayList<>(damages);
        known.add(damage);
        return new Claim(policy, known);
    }

    int totalCents() {
        return damages.stream().mapToInt(Damage::cents).sum();
    }
}

class Adjuster {
    static Claim review(Claim claim) {
        Damage door = new Damage("door", 40000).reassessed(35000);
        return claim.withDamage(door).withDamage(new Damage("glass", 12000));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        System.out.println(Adjuster.review(new Claim("p1", List.of())).totalCents());
    }
}

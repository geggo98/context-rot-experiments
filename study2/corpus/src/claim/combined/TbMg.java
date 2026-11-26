import java.util.ArrayList;
import java.util.List;

record Damage(double loss, int coveredPercent) {
    double covered() {
        return loss * coveredPercent / 100;
    }
}

// status: approved == true, reported == false, rejected == null
record Claim(int policy, double deductible, List<Damage> damages, Boolean status) {
    Claim {
        damages = List.copyOf(damages);
    }

    static Claim reported(int policy, double deductible) {
        return new Claim(policy, deductible, List.of(), Boolean.FALSE);
    }

    Claim attach(Damage damage) {
        List<Damage> extended = new ArrayList<>(damages);
        extended.add(damage);
        return new Claim(policy, deductible, extended, status);
    }

    Claim approve() {
        return new Claim(policy, deductible, damages, Boolean.TRUE);
    }

    Claim reject() {
        return new Claim(policy, deductible, damages, null);
    }

    float payout() {
        return (float) Math.max(0, damages.stream().mapToDouble(Damage::covered).sum() - deductible);
    }

    Boolean isApproved() {
        return status != null && status;
    }
}

class ClaimService {
    static Claim settleClaim(int policy, double deductible, List<Damage> damages) {
        Claim claim = Claim.reported(policy, deductible);
        for (Damage damage : damages) {
            claim = claim.attach(damage);
        }
        return claim.approve();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Claim claim = ClaimService.settleClaim(1, 150.00, List.of(new Damage(1000.00, 80), new Damage(250.00, 50)));
        System.out.printf("%.2f %b %d%n", claim.payout(), claim.isApproved(), claim.damages().size());
    }
}

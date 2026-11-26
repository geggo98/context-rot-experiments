import java.util.ArrayList;
import java.util.List;

class Damage {
    double loss;
    int coveredPercent;

    double covered() {
        return loss * coveredPercent / 100;
    }
}

class Claim {
    static Claim current;
    int policy;
    double deductible;
    List<Damage> damages = new ArrayList<>();
    // status: approved == true, reported == false, rejected == null
    Boolean status = Boolean.FALSE;
    float reimbursable;

    void attach(Damage damage) {
        damages.add(damage);
        reimbursable = reimbursable + (float) damage.covered();
    }

    void approve() {
        status = Boolean.TRUE;
    }

    void reject() {
        status = null;
    }

    float payout() {
        return reimbursable > deductible ? reimbursable - (float) deductible : 0;
    }

    Boolean isApproved() {
        return status != null && status;
    }
}

class ClaimService {
    static void settleClaim(int policy, double deductible, List<Damage> damages) throws InterruptedException {
        Claim.current = new Claim();
        Claim.current.policy = policy;
        Claim.current.deductible = deductible;
        Thread worker = new Thread(() -> {
            for (Damage damage : damages) {
                Claim.current.attach(damage);
            }
            Claim.current.approve();
        });
        worker.start();
        worker.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Damage first = new Damage();
        first.loss = 1000.00;
        first.coveredPercent = 80;
        Damage second = new Damage();
        second.loss = 250.00;
        second.coveredPercent = 50;
        ClaimService.settleClaim(1, 150.00, List.of(first, second));
        System.out.printf("%.2f %b %d%n", Claim.current.payout(), Claim.current.isApproved(), Claim.current.damages.size());
    }
}

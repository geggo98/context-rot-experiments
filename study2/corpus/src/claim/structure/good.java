import java.util.HashMap;
import java.util.Map;

record Claim(String id, int lossCents) {
    int payoutCents(int deductibleCents) {
        return Math.max(0, lossCents - deductibleCents);
    }
}

interface PayoutGateway {
    void transfer(String claimId, int cents);

    int paidFor(String claimId);
}

class RecordingGateway implements PayoutGateway {
    private final Map<String, Integer> transfers = new HashMap<>();

    public void transfer(String claimId, int cents) {
        transfers.merge(claimId, cents, Integer::sum);
    }

    public int paidFor(String claimId) {
        return transfers.getOrDefault(claimId, 0);
    }
}

class SettleClaim {
    private final PayoutGateway payouts;

    SettleClaim(PayoutGateway payouts) {
        this.payouts = payouts;
    }

    int settle(Claim claim, int deductibleCents) {
        payouts.transfer(claim.id(), claim.payoutCents(deductibleCents));
        return payouts.paidFor(claim.id());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new SettleClaim(new RecordingGateway()).settle(new Claim("c1", 90000), 15000));
    }
}

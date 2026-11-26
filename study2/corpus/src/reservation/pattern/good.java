interface CancellationPolicy {
    int feeFor(int priceCents, int daysBeforeArrival);
}

record FreeUntil(int days, int percent) implements CancellationPolicy {
    public int feeFor(int priceCents, int daysBeforeArrival) {
        return daysBeforeArrival >= days ? 0 : priceCents * percent / 100;
    }
}

record NonRefundable() implements CancellationPolicy {
    public int feeFor(int priceCents, int daysBeforeArrival) {
        return priceCents;
    }
}

class CancellationPolicies {
    static CancellationPolicy forRatePlan(String plan) {
        return switch (plan) {
            case "FLEX" -> new FreeUntil(2, 20);
            case "SEMI" -> new FreeUntil(7, 50);
            default -> new NonRefundable();
        };
    }
}

record Reservation(int priceCents, CancellationPolicy policy) {
    int cancellationFee(int daysBeforeArrival) {
        return policy.feeFor(priceCents, daysBeforeArrival);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Reservation(20000, CancellationPolicies.forRatePlan("FLEX")).cancellationFee(1) + " " + new Reservation(20000, CancellationPolicies.forRatePlan("SEMI")).cancellationFee(10) + " " + new Reservation(20000, CancellationPolicies.forRatePlan("SAVER")).cancellationFee(10));
    }
}

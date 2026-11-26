interface CancellationStrategy {}

class FlexPlan implements CancellationStrategy {}

class SemiPlan implements CancellationStrategy {}

class SaverPlan implements CancellationStrategy {}

class PolicyFactory {
    static PolicyFactory instance = new PolicyFactory();
    CancellationStrategy selected;

    void select(String plan) {
        selected = plan.equals("FLEX") ? new FlexPlan() : plan.equals("SEMI") ? new SemiPlan() : new SaverPlan();
    }
}

class ReservationObserver {
    static int cancellationFee(int priceCents, String plan, int daysBeforeArrival) {
        PolicyFactory.instance.select(plan);
        CancellationStrategy strategy = PolicyFactory.instance.selected;
        if (strategy instanceof FlexPlan) {
            return daysBeforeArrival >= 2 ? 0 : priceCents * 20 / 100;
        }
        if (strategy instanceof SemiPlan) {
            return daysBeforeArrival >= 7 ? 0 : priceCents * 50 / 100;
        }
        return priceCents;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(ReservationObserver.cancellationFee(20000, "FLEX", 1) + " " + ReservationObserver.cancellationFee(20000, "SEMI", 10) + " " + ReservationObserver.cancellationFee(20000, "SAVER", 10));
    }
}

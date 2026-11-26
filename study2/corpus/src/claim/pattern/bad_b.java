interface DeductibleStrategy {}

class FixedDeductible implements DeductibleStrategy {}

class PercentDeductible implements DeductibleStrategy {}

class DeductibleFactory {
    static DeductibleFactory instance = new DeductibleFactory();
    DeductibleStrategy current;

    void configure(String product) {
        current = product.equals("CAR") ? new FixedDeductible() : new PercentDeductible();
    }
}

class ClaimObserver {
    static int payout(int lossCents, String product) {
        DeductibleFactory.instance.configure(product);
        DeductibleStrategy strategy = DeductibleFactory.instance.current;
        if (strategy instanceof FixedDeductible) {
            return Math.max(0, lossCents - 15000);
        }
        return Math.max(0, lossCents - Math.max(lossCents * 10 / 100, 5000));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(ClaimObserver.payout(90000, "CAR") + " " + ClaimObserver.payout(30000, "HOME"));
    }
}

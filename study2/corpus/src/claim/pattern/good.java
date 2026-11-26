interface DeductibleRule {
    int deductedFrom(int lossCents);
}

record FixedDeductible(int cents) implements DeductibleRule {
    public int deductedFrom(int lossCents) {
        return cents;
    }
}

record PercentDeductible(int percent, int minimumCents) implements DeductibleRule {
    public int deductedFrom(int lossCents) {
        return Math.max(lossCents * percent / 100, minimumCents);
    }
}

class DeductibleRules {
    static DeductibleRule forProduct(String product) {
        return product.equals("CAR") ? new FixedDeductible(15000) : new PercentDeductible(10, 5000);
    }
}

record Claim(int lossCents, DeductibleRule deductible) {
    int payout() {
        return Math.max(0, lossCents - deductible.deductedFrom(lossCents));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Claim(90000, DeductibleRules.forProduct("CAR")).payout() + " " + new Claim(30000, DeductibleRules.forProduct("HOME")).payout());
    }
}

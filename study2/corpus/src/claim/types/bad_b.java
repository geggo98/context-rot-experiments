import java.util.List;

record Loss(double amount) {
    Loss plus(Loss other) {
        return new Loss(amount + other.amount);
    }
}

record Damage(int part, Loss loss) {}

// status: approved == true, reported == false, rejected == null
record Claim(int policy, double deductible, List<Damage> damages, Boolean status) {
    float totalLoss() {
        return (float) damages.stream().map(Damage::loss).reduce(new Loss(0), Loss::plus).amount();
    }

    Boolean isPayable() {
        return status != null && status && totalLoss() > deductible;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Claim claim = new Claim(1, 150.00, List.of(new Damage(1, new Loss(400.50)), new Damage(2, new Loss(120.25))), Boolean.TRUE);
        System.out.printf("%.2f %b%n", claim.totalLoss(), claim.isPayable());
    }
}

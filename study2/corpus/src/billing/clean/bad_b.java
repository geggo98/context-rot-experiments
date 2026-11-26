import java.util.List;

record Plan(int monthlyCents, int months) {}

class InvoiceCalculator {
    static int amountDue(List<Plan> plans, boolean discount, boolean withVat, boolean audit) {
        int net = 0;
        for (Plan p : plans) {
            if (discount && p.months() >= 12) {
                net += p.monthlyCents() * p.months() - p.monthlyCents() * p.months() * 15 / 100;
            } else {
                net += p.monthlyCents() * p.months();
            }
            if (audit) {
                System.err.println("INSERT INTO audit VALUES (" + p.monthlyCents() + ")");
            }
        }
        if (!withVat) {
            return net;
        }
        int due = net + net * 19 / 100;
        return due;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(InvoiceCalculator.amountDue(List.of(new Plan(1000, 12), new Plan(500, 1)), true, true, false));
    }
}

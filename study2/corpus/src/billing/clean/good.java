import java.util.List;

record Plan(int monthlyCents, int months) {
    int grossCents() {
        return monthlyCents * months;
    }
}

class InvoiceCalculator {
    private static final int ANNUAL_MONTHS = 12;
    private static final int ANNUAL_DISCOUNT_PERCENT = 15;
    private static final int VAT_PERCENT = 19;

    static int amountDue(List<Plan> plans) {
        int net = plans.stream().mapToInt(InvoiceCalculator::netCents).sum();
        return net + vat(net);
    }

    private static int netCents(Plan plan) {
        return plan.grossCents() - annualDiscount(plan);
    }

    private static int annualDiscount(Plan plan) {
        return plan.months() >= ANNUAL_MONTHS ? plan.grossCents() * ANNUAL_DISCOUNT_PERCENT / 100 : 0;
    }

    private static int vat(int net) {
        return net * VAT_PERCENT / 100;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(InvoiceCalculator.amountDue(List.of(new Plan(1000, 12), new Plan(500, 1))));
    }
}

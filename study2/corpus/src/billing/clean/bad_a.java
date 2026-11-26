import java.util.List;

record Plan(int monthlyCents, int months) {}

class InvoiceCalculator {
    static int amountDue(List<Plan> plans) {
        int net = 0;
        for (int index = 0; index < plans.size(); index++) {
            Plan plan = plans.get(index);
            int price = plan.monthlyCents();
            int duration = plan.months();
            int gross = price * duration;
            int rebate = 0;
            if (duration >= 12) {
                rebate = gross * 15 / 100;
            }
            int planNet = gross - rebate;
            net = net + planNet;
        }
        int tax = net * 19 / 100;
        int result = net + tax;
        return result;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(InvoiceCalculator.amountDue(List.of(new Plan(1000, 12), new Plan(500, 1))));
    }
}

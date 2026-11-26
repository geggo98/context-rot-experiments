import java.util.ArrayList;
import java.util.List;

class Subscription {
    static int revenue;
    static List<String> charged = new ArrayList<>();
    String customerId;
    String status;
    int monthlyCents;

    Subscription(String customerId, String status, int monthlyCents) {
        this.customerId = customerId;
        this.status = status;
        this.monthlyCents = monthlyCents;
    }

    int getChargeCents() {
        int charge = status.equals("ACTIVE") ? monthlyCents : status.equals("PAUSED") ? monthlyCents / 5 : 0;
        revenue = revenue + charge;
        if (charge > 0) {
            charged.add(customerId);
        }
        return charge;
    }
}

class BillingRun {
    static void inspect(List<Subscription> subscriptions) {
        subscriptions.forEach(subscription -> subscription.getChargeCents());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        BillingRun.inspect(List.of(new Subscription("a", "ACTIVE", 1000), new Subscription("b", "TRIAL", 0), new Subscription("c", "PAUSED", 500)));
        System.out.println(Subscription.revenue + " " + Subscription.charged);
    }
}

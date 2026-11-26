import java.util.ArrayList;
import java.util.List;

class Subscription {
    String customerId;
    String status;
    int monthlyCents;

    Subscription(String customerId, String status, int monthlyCents) {
        this.customerId = customerId;
        this.status = status;
        this.monthlyCents = monthlyCents;
    }
}

class BillingRun {
    static void collect(List<Subscription> subscriptions, int[] revenueOut, List<String> chargedOut) {
        revenueOut[0] = 0;
        for (int i = 0; i < subscriptions.size(); i++) {
            Subscription subscription = subscriptions.get(i);
            int charge = 0;
            if (subscription.status.equals("ACTIVE")) {
                charge = subscription.monthlyCents;
            } else if (subscription.status.equals("PAUSED")) {
                charge = subscription.monthlyCents / 5;
            }
            if (charge > 0) {
                chargedOut.add(subscription.customerId);
            }
            revenueOut[0] = revenueOut[0] + charge;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Subscription> subscriptions = List.of(new Subscription("a", "ACTIVE", 1000), new Subscription("b", "TRIAL", 0), new Subscription("c", "PAUSED", 500));
        int[] revenue = new int[1];
        List<String> charged = new ArrayList<>();
        BillingRun.collect(subscriptions, revenue, charged);
        System.out.println(revenue[0] + " " + charged);
    }
}

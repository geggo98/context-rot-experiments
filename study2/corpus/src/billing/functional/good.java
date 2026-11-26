import java.util.List;

sealed interface SubscriptionStatus permits Trial, Active, Paused {}
record Trial() implements SubscriptionStatus {}
record Active(int monthlyCents) implements SubscriptionStatus {}
record Paused(int monthlyCents) implements SubscriptionStatus {}

record Subscription(String customerId, SubscriptionStatus status) {
    int chargeCents() {
        return switch (status) {
            case Trial trial -> 0;
            case Active active -> active.monthlyCents();
            case Paused paused -> paused.monthlyCents() / 5;
        };
    }
}

class BillingRun {
    static int revenue(List<Subscription> subscriptions) {
        return subscriptions.stream().mapToInt(Subscription::chargeCents).sum();
    }

    static List<String> charged(List<Subscription> subscriptions) {
        return subscriptions.stream().filter(s -> s.chargeCents() > 0).map(Subscription::customerId).toList();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Subscription> subscriptions = List.of(new Subscription("a", new Active(1000)), new Subscription("b", new Trial()), new Subscription("c", new Paused(500)));
        System.out.println(BillingRun.revenue(subscriptions) + " " + BillingRun.charged(subscriptions));
    }
}

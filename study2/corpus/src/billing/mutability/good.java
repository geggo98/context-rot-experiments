import java.util.ArrayList;
import java.util.List;

record Invoice(String number, int cents) {}

record Subscription(String customerId, int monthlyCents, List<Invoice> invoices) {
    Subscription {
        invoices = List.copyOf(invoices);
    }

    Subscription changeTariff(int newMonthlyCents) {
        return new Subscription(customerId, newMonthlyCents, invoices);
    }

    Subscription bill(String number) {
        List<Invoice> issued = new ArrayList<>(invoices);
        issued.add(new Invoice(number, monthlyCents));
        return new Subscription(customerId, monthlyCents, issued);
    }

    int billedCents() {
        return invoices.stream().mapToInt(Invoice::cents).sum();
    }
}

class Renewal {
    static Subscription renew(Subscription subscription) {
        return subscription.bill("r1").changeTariff(1500).bill("r2");
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Subscription renewed = Renewal.renew(new Subscription("c1", 1000, List.of()));
        System.out.println(renewed.billedCents() + " " + renewed.invoices().size());
    }
}

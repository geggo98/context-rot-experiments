import java.util.ArrayList;
import java.util.List;

class Invoice {
    String number;
    int cents;

    void setNumber(String number) {
        this.number = number;
    }

    void setCents(int cents) {
        this.cents = cents;
    }
}

class Subscription {
    String customerId;
    int monthlyCents;
    List<Invoice> invoices = new ArrayList<>();

    void setMonthlyCents(int monthlyCents) {
        this.monthlyCents = monthlyCents;
    }

    void bill(String number) {
        Invoice invoice = new Invoice();
        invoice.setNumber(number);
        invoice.setCents(monthlyCents);
        invoices.add(invoice);
    }

    int billedCents() {
        return invoices.stream().mapToInt(invoice -> invoice.cents).sum();
    }
}

class Renewal {
    static void renew(Subscription subscription) {
        subscription.bill("r1");
        subscription.setMonthlyCents(1500);
        subscription.bill("r2");
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Subscription subscription = new Subscription();
        subscription.setMonthlyCents(1000);
        Renewal.renew(subscription);
        System.out.println(subscription.billedCents() + " " + subscription.invoices.size());
    }
}

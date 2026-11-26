import java.util.ArrayList;
import java.util.List;

class Invoice {
    String number;
    int cents;
}

class Subscription {
    static Subscription current = new Subscription();
    static int monthlyCents = 1000;
    List<Invoice> invoices = new ArrayList<>();
    int billed;

    void bill(String number) {
        Invoice invoice = new Invoice();
        invoice.number = number;
        invoice.cents = monthlyCents;
        invoices.add(invoice);
        billed += invoice.cents;
    }
}

class Renewal {
    static void renew() throws InterruptedException {
        Thread biller = new Thread(() -> {
            Subscription.current.bill("r1");
            Subscription.monthlyCents = 1500;
            Subscription.current.bill("r2");
        });
        biller.start();
        biller.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Renewal.renew();
        System.out.println(Subscription.current.billed + " " + Subscription.current.invoices.size());
    }
}

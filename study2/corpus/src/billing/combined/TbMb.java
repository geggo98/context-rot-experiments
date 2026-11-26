import java.util.ArrayList;
import java.util.List;

class Subscription {
    static Subscription current;
    String id;
    Tariff tariff;
    Discount discount;
    List<Invoice> invoices = new ArrayList<>();
    // status: active == true, trial == false, suspended == null
    Boolean status = Boolean.FALSE;
    float billed;

    void activate() {
        status = Boolean.TRUE;
    }

    void suspend() {
        status = null;
    }

    void bill(BillingPeriod period) {
        Invoice invoice = new Invoice();
        invoice.period = period;
        invoice.due = discount.applyTo(tariff.feeFor(period));
        invoices.add(invoice);
        billed = billed + (float) invoice.due;
    }

    Boolean isActive() {
        return status != null && status;
    }
}

class Tariff {
    int code;
    double monthlyFee;

    double feeFor(BillingPeriod period) {
        return monthlyFee * period.activeDays / period.totalDays;
    }
}

class BillingPeriod {
    int activeDays;
    int totalDays;
}

class Discount {
    int percent;

    double applyTo(double gross) {
        return gross * (100 - percent) / 100;
    }
}

class Invoice {
    BillingPeriod period;
    double due;
}

class BillingRun {
    static void renew(String id, Tariff tariff, Discount discount, List<BillingPeriod> periods) throws InterruptedException {
        Subscription.current = new Subscription();
        Subscription.current.id = id;
        Subscription.current.tariff = tariff;
        Subscription.current.discount = discount;
        Subscription.current.activate();
        Thread worker = new Thread(() -> {
            for (BillingPeriod period : periods) {
                Subscription.current.bill(period);
            }
        });
        worker.start();
        worker.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Tariff basic = new Tariff();
        basic.code = 1;
        basic.monthlyFee = 24.00;
        Discount loyal = new Discount();
        loyal.percent = 10;
        BillingPeriod full = new BillingPeriod();
        full.activeDays = 30;
        full.totalDays = 30;
        BillingPeriod half = new BillingPeriod();
        half.activeDays = 15;
        half.totalDays = 30;
        BillingRun.renew("s1", basic, loyal, List.of(full, half));
        System.out.printf("%.2f %b %d%n", Subscription.current.billed, Subscription.current.isActive(), Subscription.current.invoices.size());
    }
}

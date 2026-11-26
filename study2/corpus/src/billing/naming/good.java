import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

record Tariff(String code, BigDecimal monthlyFee) {
    BigDecimal proratedFee(BillingPeriod period) {
        BigDecimal used = monthlyFee.multiply(BigDecimal.valueOf(period.activeDays()));
        return used.divide(BigDecimal.valueOf(period.periodDays()), 2, RoundingMode.HALF_UP);
    }
}

record BillingPeriod(int activeDays, int periodDays) {}

record Discount(int percent) {
    BigDecimal applyTo(BigDecimal gross) {
        BigDecimal reduction = gross.multiply(BigDecimal.valueOf(percent)).movePointLeft(2);
        return gross.subtract(reduction).setScale(2, RoundingMode.HALF_UP);
    }
}

record Subscription(String customerId, Tariff tariff, Discount discount) {
    BigDecimal invoiceTotal(List<BillingPeriod> periods) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BillingPeriod period : periods) {
            sum = sum.add(tariff.proratedFee(period));
        }
        return discount.applyTo(sum);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Subscription subscription = new Subscription("c1", new Tariff("basic", new BigDecimal("30.00")), new Discount(10));
        System.out.println(subscription.invoiceTotal(List.of(new BillingPeriod(30, 30), new BillingPeriod(15, 30))));
    }
}

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

record TariffCode(String code) {}

record BillingPeriod(YearMonth month) {}

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }
}

sealed interface SubscriptionStatus permits Trial, Active, Suspended {}
record Trial() implements SubscriptionStatus {}
record Active() implements SubscriptionStatus {}
record Suspended() implements SubscriptionStatus {}

record InvoiceLine(TariffCode tariff, BillingPeriod period, Money fee) {}

record Invoice(List<InvoiceLine> lines, SubscriptionStatus status) {
    Money total() {
        return lines.stream().map(InvoiceLine::fee).reduce(new Money(BigDecimal.ZERO), Money::plus);
    }

    boolean isCollectible() {
        return status instanceof Active;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        InvoiceLine march = new InvoiceLine(new TariffCode("basic"), new BillingPeriod(YearMonth.of(2026, 3)), new Money(new BigDecimal("19.90")));
        InvoiceLine april = new InvoiceLine(new TariffCode("pro"), new BillingPeriod(YearMonth.of(2026, 4)), new Money(new BigDecimal("9.50")));
        Invoice invoice = new Invoice(List.of(march, april), new Active());
        System.out.printf("%.2f %b%n", invoice.total().amount(), invoice.isCollectible());
    }
}

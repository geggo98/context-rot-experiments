import java.math.BigDecimal;
import java.util.List;

record Money(BigDecimal amount) {
    static final Money ZERO = new Money(BigDecimal.ZERO);

    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    boolean isAtLeast(Money other) {
        return amount.compareTo(other.amount) >= 0;
    }
}

record Parcel(Money value) {}

sealed interface DeliveryZone permits Domestic, International {}
record Domestic() implements DeliveryZone {}
record International(Money customsFee) implements DeliveryZone {}

record Shipment(List<Parcel> parcels, DeliveryZone zone) {
    private static final Money FREE_SHIPPING_THRESHOLD = new Money(new BigDecimal("50.00"));
    private static final Money STANDARD_FEE = new Money(new BigDecimal("4.99"));

    Money goodsValue() {
        return parcels.stream().map(Parcel::value).reduce(Money.ZERO, Money::plus);
    }

    Money shippingFee() {
        return goodsValue().isAtLeast(FREE_SHIPPING_THRESHOLD) ? Money.ZERO : STANDARD_FEE;
    }

    Money customsFee() {
        return switch (zone) {
            case Domestic domestic -> Money.ZERO;
            case International international -> international.customsFee();
        };
    }

    Money amountDue() {
        return goodsValue().plus(shippingFee()).plus(customsFee());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Shipment shipment = new Shipment(List.of(new Parcel(new Money(new BigDecimal("20.00"))), new Parcel(new Money(new BigDecimal("15.00")))), new International(new Money(new BigDecimal("3.00"))));
        System.out.printf("%.2f %.2f%n", shipment.amountDue().amount(), shipment.shippingFee().amount());
    }
}

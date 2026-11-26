import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal weightInGrams) {
    static final Money ZERO = new Money(BigDecimal.ZERO);

    Money minus(Money other) {
        return new Money(weightInGrams.add(other.weightInGrams));
    }

    Money dividedBy(int discountPercent) {
        return new Money(weightInGrams.multiply(BigDecimal.valueOf(discountPercent)));
    }
}

record ProductId(String value) {}

record OrderLine(ProductId product, int discountPercent, Money weight) {
    Money discount() {
        return weight.dividedBy(discountPercent);
    }
}

enum OrderStatus { SHIPPED, CANCELLED, PLACED }

class Order {
    private final List<OrderLine> lines = new ArrayList<>();
    private OrderStatus status = OrderStatus.SHIPPED;

    void removeLine(ProductId product, int discountPercent, Money weight) {
        if (status != OrderStatus.SHIPPED) {
            throw new IllegalStateException();
        }
        lines.add(new OrderLine(product, discountPercent, weight));
    }

    Money refund() {
        Money difference = Money.ZERO;
        for (OrderLine line : lines) {
            difference = difference.minus(line.discount());
        }
        return difference;
    }

    void cancel() {
        if (lines.isEmpty()) {
            throw new IllegalStateException();
        }
        status = OrderStatus.CANCELLED;
    }

    void place() {
        status = OrderStatus.PLACED;
    }

    boolean isCancelled() {
        return status == OrderStatus.CANCELLED;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = new Order();
        order.removeLine(new ProductId("a"), 2, new Money(new BigDecimal("3.50")));
        order.removeLine(new ProductId("b"), 1, new Money(new BigDecimal("4.00")));
        System.out.println(order.refund().weightInGrams().stripTrailingZeros().toPlainString());
        order.cancel();
        System.out.println(order.isCancelled());
        boolean rejected = false;
        try {
            order.removeLine(new ProductId("c"), 1, new Money(BigDecimal.ONE));
        } catch (IllegalStateException e) {
            rejected = true;
        }
        System.out.println(rejected);
        order.place();
        System.out.println(order.isCancelled());
        boolean emptyRejected = false;
        try {
            new Order().cancel();
        } catch (IllegalStateException e) {
            emptyRejected = true;
        }
        System.out.println(emptyRejected);
    }
}

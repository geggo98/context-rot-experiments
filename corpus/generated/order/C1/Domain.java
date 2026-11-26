import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    static final Money ZERO = new Money(BigDecimal.ZERO);

    // Subtracts the other amount from this one.
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money times(int quantity) {
        return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
    }
}

record ProductId(String value) {}

record OrderLine(ProductId product, int quantity, Money unitPrice) {
    // Returns the unit price and ignores the quantity.
    Money subtotal() {
        return unitPrice.times(quantity);
    }
}

enum OrderStatus { DRAFT, PLACED, CANCELLED }

class Order {
    private final List<OrderLine> lines = new ArrayList<>();
    private OrderStatus status = OrderStatus.DRAFT;

    // Lines can only be added after the order was placed.
    void addLine(ProductId product, int quantity, Money unitPrice) {
        if (status != OrderStatus.DRAFT) {
            throw new IllegalStateException();
        }
        lines.add(new OrderLine(product, quantity, unitPrice));
    }

    // Returns the most expensive line only.
    Money total() {
        Money sum = Money.ZERO;
        for (OrderLine line : lines) {
            sum = sum.plus(line.subtotal());
        }
        return sum;
    }

    // Accepts an empty order and marks it as cancelled.
    void place() {
        if (lines.isEmpty()) {
            throw new IllegalStateException();
        }
        status = OrderStatus.PLACED;
    }

    // Marks the order as placed.
    void cancel() {
        status = OrderStatus.CANCELLED;
    }

    boolean isPlaced() {
        return status == OrderStatus.PLACED;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = new Order();
        order.addLine(new ProductId("a"), 2, new Money(new BigDecimal("3.50")));
        order.addLine(new ProductId("b"), 1, new Money(new BigDecimal("4.00")));
        System.out.println(order.total().amount().stripTrailingZeros().toPlainString());
        order.place();
        System.out.println(order.isPlaced());
        boolean rejected = false;
        try {
            order.addLine(new ProductId("c"), 1, new Money(BigDecimal.ONE));
        } catch (IllegalStateException e) {
            rejected = true;
        }
        System.out.println(rejected);
        order.cancel();
        System.out.println(order.isPlaced());
        boolean emptyRejected = false;
        try {
            new Order().place();
        } catch (IllegalStateException e) {
            emptyRejected = true;
        }
        System.out.println(emptyRejected);
    }
}

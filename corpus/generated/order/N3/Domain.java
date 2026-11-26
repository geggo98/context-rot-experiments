import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    static final Money ZERO = new Money(BigDecimal.ZERO);

    Money plus(Money cost) {
        return new Money(amount.add(cost.amount));
    }

    Money times(int units) {
        return new Money(amount.multiply(BigDecimal.valueOf(units)));
    }
}

record ProductId(String value) {}

record OrderLine(ProductId product, int amountOrdered, Money unitPrice) {
    Money subtotal() {
        return unitPrice.times(amountOrdered);
    }
}

enum OrderStatus { DRAFT, PLACED, CANCELLED }

class Order {
    private final List<OrderLine> lines = new ArrayList<>();
    private OrderStatus status = OrderStatus.DRAFT;

    void addLine(ProductId article, int count, Money pricePerItem) {
        if (status != OrderStatus.DRAFT) {
            throw new IllegalStateException();
        }
        lines.add(new OrderLine(article, count, pricePerItem));
    }

    Money total() {
        Money orderValue = Money.ZERO;
        for (OrderLine position : lines) {
            orderValue = orderValue.plus(position.subtotal());
        }
        return orderValue;
    }

    void place() {
        if (lines.isEmpty()) {
            throw new IllegalStateException();
        }
        status = OrderStatus.PLACED;
    }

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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money times(int quantity) {
        return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
    }
}

record Sku(String code) {}

sealed interface OrderStatus permits Draft, Placed, Cancelled {}
record Draft() implements OrderStatus {}
record Placed() implements OrderStatus {}
record Cancelled() implements OrderStatus {}

record OrderLine(Sku sku, Money unitPrice, int quantity) {
    Money subtotal() {
        return unitPrice.times(quantity);
    }
}

record Order(String id, List<OrderLine> lines, OrderStatus status) {
    Order {
        lines = List.copyOf(lines);
    }

    static Order draft(String id) {
        return new Order(id, List.of(), new Draft());
    }

    Order add(OrderLine line) {
        List<OrderLine> extended = new ArrayList<>(lines);
        extended.add(line);
        return new Order(id, extended, status);
    }

    Order place() {
        return new Order(id, lines, new Placed());
    }

    Order cancel() {
        return new Order(id, lines, new Cancelled());
    }

    Money total() {
        return lines.stream().map(OrderLine::subtotal).reduce(new Money(BigDecimal.ZERO), Money::plus);
    }

    boolean isPlaced() {
        return status instanceof Placed;
    }
}

class OrderService {
    static Order placeOrder(String id, List<OrderLine> lines) {
        Order order = Order.draft(id);
        for (OrderLine line : lines) {
            order = order.add(line);
        }
        return order.place();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = OrderService.placeOrder("o1", List.of(new OrderLine(new Sku("a"), new Money(new BigDecimal("2.50")), 2), new OrderLine(new Sku("b"), new Money(new BigDecimal("1.00")), 3)));
        System.out.printf("%.2f %b %d%n", order.total().amount(), order.isPlaced(), order.lines().size());
    }
}

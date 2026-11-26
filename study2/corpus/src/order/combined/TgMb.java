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

class Order {
    static Order current;
    String id;
    List<OrderLine> lines = new ArrayList<>();
    OrderStatus status = new Draft();
    Money total = new Money(BigDecimal.ZERO);

    void add(OrderLine line) {
        lines.add(line);
        total = total.plus(line.subtotal());
    }

    void place() {
        status = new Placed();
    }

    void cancel() {
        status = new Cancelled();
    }

    boolean isPlaced() {
        return status instanceof Placed;
    }
}

class OrderService {
    static void placeOrder(String id, List<OrderLine> lines) throws InterruptedException {
        Order.current = new Order();
        Order.current.id = id;
        Thread worker = new Thread(() -> {
            for (OrderLine line : lines) {
                Order.current.add(line);
            }
            Order.current.place();
        });
        worker.start();
        worker.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        OrderService.placeOrder("o1", List.of(new OrderLine(new Sku("a"), new Money(new BigDecimal("2.50")), 2), new OrderLine(new Sku("b"), new Money(new BigDecimal("1.00")), 3)));
        System.out.printf("%.2f %b %d%n", Order.current.total.amount(), Order.current.isPlaced(), Order.current.lines.size());
    }
}

import java.util.ArrayList;
import java.util.List;

record OrderLine(int sku, double unitPrice, int quantity) {
    double subtotal() {
        return unitPrice * quantity;
    }
}

// status: placed == true, draft == false, cancelled == null
record Order(String id, List<OrderLine> lines, Boolean status) {
    Order {
        lines = List.copyOf(lines);
    }

    static Order draft(String id) {
        return new Order(id, List.of(), Boolean.FALSE);
    }

    Order add(OrderLine line) {
        List<OrderLine> extended = new ArrayList<>(lines);
        extended.add(line);
        return new Order(id, extended, status);
    }

    Order place() {
        return new Order(id, lines, Boolean.TRUE);
    }

    Order cancel() {
        return new Order(id, lines, null);
    }

    float total() {
        return (float) lines.stream().mapToDouble(OrderLine::subtotal).sum();
    }

    Boolean isPlaced() {
        return status != null && status;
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
        Order order = OrderService.placeOrder("o1", List.of(new OrderLine(1, 2.50, 2), new OrderLine(2, 1.00, 3)));
        System.out.printf("%.2f %b %d%n", order.total(), order.isPlaced(), order.lines().size());
    }
}

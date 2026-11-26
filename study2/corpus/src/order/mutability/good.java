import java.util.ArrayList;
import java.util.List;

record OrderLine(String sku, int quantity) {}

record Order(String id, List<OrderLine> lines) {
    Order {
        lines = List.copyOf(lines);
    }

    Order add(OrderLine line) {
        List<OrderLine> extended = new ArrayList<>(lines);
        extended.add(line);
        return new Order(id, extended);
    }

    int itemCount() {
        return lines.stream().mapToInt(OrderLine::quantity).sum();
    }
}

class Checkout {
    static Order fill(Order order) {
        return order.add(new OrderLine("a", 2)).add(new OrderLine("b", 3));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        System.out.println(Checkout.fill(new Order("o1", List.of())).itemCount());
    }
}

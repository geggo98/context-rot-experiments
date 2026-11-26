import java.util.ArrayList;
import java.util.List;

class OrderLine {
    int sku;
    double unitPrice;
    int quantity;

    double subtotal() {
        return unitPrice * quantity;
    }
}

class Order {
    static Order current;
    String id;
    List<OrderLine> lines = new ArrayList<>();
    // status: placed == true, draft == false, cancelled == null
    Boolean status = Boolean.FALSE;
    float total;

    void add(OrderLine line) {
        lines.add(line);
        total = total + (float) line.subtotal();
    }

    void place() {
        status = Boolean.TRUE;
    }

    void cancel() {
        status = null;
    }

    Boolean isPlaced() {
        return status != null && status;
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
        OrderLine first = new OrderLine();
        first.sku = 1;
        first.unitPrice = 2.50;
        first.quantity = 2;
        OrderLine second = new OrderLine();
        second.sku = 2;
        second.unitPrice = 1.00;
        second.quantity = 3;
        OrderService.placeOrder("o1", List.of(first, second));
        System.out.printf("%.2f %b %d%n", Order.current.total, Order.current.isPlaced(), Order.current.lines.size());
    }
}

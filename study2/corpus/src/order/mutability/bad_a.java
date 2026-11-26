import java.util.ArrayList;
import java.util.List;

class OrderLine {
    String sku;
    int quantity;

    void setSku(String value) {
        sku = value;
    }

    void setQuantity(int value) {
        quantity = value;
    }
}

class Order {
    String id;
    List<OrderLine> lines = new ArrayList<>();

    void add(OrderLine line) {
        lines.add(line);
    }

    int itemCount() {
        return lines.stream().mapToInt(line -> line.quantity).sum();
    }
}

class Checkout {
    static void fill(Order order) {
        OrderLine first = new OrderLine();
        first.setSku("a");
        first.setQuantity(2);
        order.add(first);
        OrderLine second = new OrderLine();
        second.setSku("b");
        second.setQuantity(3);
        order.add(second);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Order order = new Order();
        Checkout.fill(order);
        System.out.println(order.itemCount());
    }
}

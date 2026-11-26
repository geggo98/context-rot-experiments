import java.util.ArrayList;
import java.util.List;

class OrderLine {
    String sku;
    int quantity;
}

class Order {
    static Order current = new Order();
    List<OrderLine> lines = new ArrayList<>();
    int count;

    void recount() {
        count = 0;
        for (OrderLine line : lines) {
            count += line.quantity;
        }
    }
}

class Checkout {
    static void fill() throws InterruptedException {
        Thread writer = new Thread(() -> {
            OrderLine shared = new OrderLine();
            shared.sku = "a";
            shared.quantity = 2;
            Order.current.lines.add(shared);
            shared = new OrderLine();
            shared.sku = "b";
            shared.quantity = 3;
            Order.current.lines.add(shared);
            Order.current.recount();
        });
        writer.start();
        writer.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Checkout.fill();
        System.out.println(Order.current.count);
    }
}

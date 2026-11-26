import java.util.HashMap;
import java.util.Map;

record Order(String id, int cents) {}

interface OrderRepository {
    Order byId(String id);

    void save(Order order);
}

class InMemoryOrders implements OrderRepository {
    private final Map<String, Order> orders = new HashMap<>();

    public Order byId(String id) {
        return orders.get(id);
    }

    public void save(Order order) {
        orders.put(order.id(), order);
    }
}

class PlaceOrder {
    private final OrderRepository orders;

    PlaceOrder(OrderRepository orders) {
        this.orders = orders;
    }

    int place(String id, int cents) {
        orders.save(new Order(id, cents));
        return orders.byId(id).cents();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new PlaceOrder(new InMemoryOrders()).place("o1", 700));
    }
}

import java.util.List;

record Price(double amount) {
    Price plus(Price other) {
        return new Price(amount + other.amount);
    }
}

record OrderLine(int sku, Price price) {}

// status: placed == true, draft == false, shipped == null
record Order(List<OrderLine> lines, Boolean status) {
    float total() {
        return (float) lines.stream().map(OrderLine::price).reduce(new Price(0), Price::plus).amount();
    }

    Boolean canShip() {
        return status != null && status;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = new Order(List.of(new OrderLine(1, new Price(2.50)), new OrderLine(2, new Price(1.25))), Boolean.TRUE);
        System.out.printf("%.2f %b%n", order.total(), order.canShip());
    }
}

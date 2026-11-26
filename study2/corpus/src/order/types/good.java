import java.math.BigDecimal;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }
}

record Sku(String code) {}

sealed interface OrderStatus permits Draft, Placed, Shipped {}
record Draft() implements OrderStatus {}
record Placed() implements OrderStatus {}
record Shipped() implements OrderStatus {}

record OrderLine(Sku sku, Money price) {}

record Order(List<OrderLine> lines, OrderStatus status) {
    Money total() {
        return lines.stream().map(OrderLine::price).reduce(new Money(BigDecimal.ZERO), Money::plus);
    }

    boolean canShip() {
        return status instanceof Placed;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = new Order(List.of(new OrderLine(new Sku("a"), new Money(new BigDecimal("2.50"))), new OrderLine(new Sku("b"), new Money(new BigDecimal("1.25")))), new Placed());
        System.out.printf("%.2f %b%n", order.total().amount(), order.canShip());
    }
}

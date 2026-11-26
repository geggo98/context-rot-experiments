import java.math.BigDecimal;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money times(int quantity) {
        return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
    }
}

record OrderLine(String sku, Money unitPrice, int quantity) {
    Money subtotal() {
        return unitPrice.times(quantity);
    }
}

record Order(String customerId, List<OrderLine> lines) {
    Money total() {
        Money sum = new Money(BigDecimal.ZERO);
        for (OrderLine line : lines) {
            sum = sum.plus(line.subtotal());
        }
        return sum;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = new Order("c1", List.of(new OrderLine("a", new Money(new BigDecimal("2.50")), 2), new OrderLine("b", new Money(new BigDecimal("1.00")), 3)));
        System.out.println(order.total().amount());
    }
}

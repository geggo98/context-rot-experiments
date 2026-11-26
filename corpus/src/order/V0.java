import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    static final Money ZERO = new Money(BigDecimal.ZERO);

    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money times(int quantity) {
        return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
    }
}

record ProductId(String value) {}

record OrderLine(ProductId product, int quantity, Money unitPrice) {
    Money subtotal() {
        return unitPrice.⟦s01:call⟧times(quantity);
    }
}

enum OrderStatus { DRAFT, PLACED, CANCELLED }

class Order {
    private final List<OrderLine> lines = new ArrayList<>();
    private OrderStatus status = OrderStatus.DRAFT;

    void addLine(ProductId product, int quantity, Money unitPrice) {
        if (status != OrderStatus.⟦s02:cond⟧DRAFT) {
            throw new IllegalStateException();
        }
        lines.add(new ⟦s03:type⟧OrderLine(product, quantity, unitPrice));
    }

    Money total() {
        ⟦s04:type⟧Money sum = Money.ZERO;
        for (OrderLine line : lines) {
            sum = sum.⟦s05:call⟧plus(line.⟦s06:call⟧subtotal())⟦s07:syntax⟧;
        }
        return ⟦s08:return⟧sum;
    }

    void place() {
        if (⟦s09:cond⟧lines.isEmpty()) {
            throw new IllegalStateException();
        }
        status = OrderStatus.⟦s10:arg⟧PLACED;
    }

    void cancel() {
        status = OrderStatus.⟦s11:arg⟧CANCELLED;
    ⟦s12:syntax⟧}

    boolean isPlaced() {
        return status == OrderStatus.PLACED;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = new Order();
        order.addLine(new ProductId("a"), 2, new Money(new BigDecimal("3.50")));
        order.addLine(new ProductId("b"), 1, new Money(new BigDecimal("4.00")));
        System.out.println(order.total().amount().stripTrailingZeros().toPlainString());
        order.place();
        System.out.println(order.isPlaced());
        boolean rejected = false;
        try {
            order.addLine(new ProductId("c"), 1, new Money(BigDecimal.ONE));
        } catch (IllegalStateException e) {
            rejected = true;
        }
        System.out.println(rejected);
        order.cancel();
        System.out.println(order.isPlaced());
        boolean emptyRejected = false;
        try {
            new Order().place();
        } catch (IllegalStateException e) {
            emptyRejected = true;
        }
        System.out.println(emptyRejected);
    }
}

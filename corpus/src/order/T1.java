import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record OrderLine(String product, int quantity, BigDecimal unitPrice) {
    BigDecimal subtotal() {
        return unitPrice.⟦s01:call⟧multiply(BigDecimal.valueOf(quantity));
    }
}

class Order {
    private final List<OrderLine> lines = new ArrayList<>();
    private String status = "DRAFT";

    void addLine(String product, int quantity, BigDecimal unitPrice) {
        if (!status.equals(⟦s02:cond⟧"DRAFT")) {
            throw new IllegalStateException();
        }
        lines.add(new ⟦s03:type⟧OrderLine(product, quantity, unitPrice));
    }

    BigDecimal total() {
        ⟦s04:type⟧BigDecimal sum = BigDecimal.ZERO;
        for (OrderLine line : lines) {
            sum = sum.⟦s05:call⟧add(line.⟦s06:call⟧subtotal())⟦s07:syntax⟧;
        }
        return ⟦s08:return⟧sum;
    }

    void place() {
        if (⟦s09:cond⟧lines.isEmpty()) {
            throw new IllegalStateException();
        }
        status = ⟦s10:arg⟧"PLACED";
    }

    void cancel() {
        status = ⟦s11:arg⟧"CANCELLED";
    ⟦s12:syntax⟧}

    boolean isPlaced() {
        return status.equals("PLACED");
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = new Order();
        order.addLine("a", 2, new BigDecimal("3.50"));
        order.addLine("b", 1, new BigDecimal("4.00"));
        System.out.println(order.total().stripTrailingZeros().toPlainString());
        order.place();
        System.out.println(order.isPlaced());
        boolean rejected = false;
        try {
            order.addLine("c", 1, BigDecimal.ONE);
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

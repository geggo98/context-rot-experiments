import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record OrderLine(String product, int quantity, BigDecimal unitPrice) {
    BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}

class Order {
    private final List<OrderLine> lines = new ArrayList<>();
    private String status = "DRAFT";

    void addLine(String product, int quantity, BigDecimal unitPrice) {
        if (!status.equals("DRAFT")) {
            throw new IllegalStateException();
        }
        lines.add(new OrderLine(product, quantity, unitPrice));
    }

    BigDecimal total() {
        BigDecimal sum = BigDecimal.ZERO;
        for (OrderLine line : lines) {
            sum = sum.add(line.subtotal());
        }
        return sum;
    }

    void place() {
        if (lines.isEmpty()) {
            throw new IllegalStateException();
        }
        status = "PLACED";
    }

    void cancel() {
        status = "CANCELLED";
    }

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

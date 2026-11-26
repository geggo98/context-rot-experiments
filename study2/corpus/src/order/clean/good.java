import java.util.List;

record OrderLine(int cents, int quantity) {
    int subtotal() {
        return cents * quantity;
    }
}

class Invoice {
    private static final int FREE_SHIPPING_CENTS = 5000;
    private static final int SHIPPING_CENTS = 499;

    static int amountDue(List<OrderLine> lines) {
        int goods = goodsTotal(lines);
        return goods + shipping(goods);
    }

    private static int goodsTotal(List<OrderLine> lines) {
        return lines.stream().mapToInt(OrderLine::subtotal).sum();
    }

    private static int shipping(int goods) {
        return goods >= FREE_SHIPPING_CENTS ? 0 : SHIPPING_CENTS;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Invoice.amountDue(List.of(new OrderLine(1000, 2), new OrderLine(500, 1))));
    }
}

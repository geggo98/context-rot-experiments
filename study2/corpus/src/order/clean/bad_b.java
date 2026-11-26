import java.util.List;

record OrderLine(int cents, int quantity) {}

class Invoice {
    static int amountDue(List<OrderLine> lines, boolean addShipping, boolean onlyGoods, boolean log) {
        int goods = 0;
        for (OrderLine l : lines) {
            goods += l.cents() * l.quantity();
            if (log) {
                System.err.println("SELECT * FROM line WHERE cents=" + l.cents());
            }
        }
        if (onlyGoods) {
            return goods;
        }
        int total = 0;
        for (OrderLine l : lines) {
            total += l.cents() * l.quantity();
        }
        if (addShipping && total < 5000) {
            total += 499;
        }
        return total;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Invoice.amountDue(List.of(new OrderLine(1000, 2), new OrderLine(500, 1)), true, false, false));
    }
}

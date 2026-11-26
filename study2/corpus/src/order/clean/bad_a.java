import java.util.List;

record OrderLine(int cents, int quantity) {}

class Invoice {
    static int amountDue(List<OrderLine> lines) {
        int goods = 0;
        int position = 0;
        while (position < lines.size()) {
            OrderLine current = lines.get(position);
            int rowCents = current.cents();
            int rowQuantity = current.quantity();
            int rowTotal = rowCents * rowQuantity;
            goods = goods + rowTotal;
            position = position + 1;
        }
        int shipping;
        if (goods >= 5000) {
            shipping = 0;
        } else {
            shipping = 499;
        }
        int result = goods + shipping;
        return result;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Invoice.amountDue(List.of(new OrderLine(1000, 2), new OrderLine(500, 1))));
    }
}

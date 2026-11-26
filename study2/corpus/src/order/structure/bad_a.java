import java.util.HashMap;
import java.util.Map;

class OrderSystem {
    private final Map<String, Integer> orders = new HashMap<>();
    private final Map<String, String> customers = new HashMap<>();
    private final Map<String, Integer> stock = new HashMap<>();
    private int sentMails;

    void registerCustomer(String id, String mail) {
        customers.put(id, mail);
    }

    void restock(String sku, int count) {
        stock.put(sku, stock.getOrDefault(sku, 0) + count);
    }

    void sendMail(String mail) {
        sentMails = sentMails + 1;
    }

    int place(String id, int cents) {
        orders.put(id, cents);
        return orders.get(id);
    }

    int mailCount() {
        return sentMails;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new OrderSystem().place("o1", 700));
    }
}

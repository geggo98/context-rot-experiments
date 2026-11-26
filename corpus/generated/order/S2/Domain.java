import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

class ShopManager {
    private final List<String> products = new ArrayList<>();
    private final List<Integer> quantities = new ArrayList<>();
    private final List<BigDecimal> prices = new ArrayList<>();
    private int status = 0;
    private final List<String> auditLog = new ArrayList<>();
    private int emailsSent = 0;

    BigDecimal lineSubtotal(int i) {
        return prices.get(i).multiply(BigDecimal.valueOf(quantities.get(i)));
    }

    void addLine(String product, int quantity, BigDecimal price) {
        if (status != 0) {
            throw new IllegalStateException();
        }
        products.add(product);
        quantities.add(quantity);
        prices.add(price);
        auditLog.add(new String(product));
    }

    void sendEmail() {
        emailsSent++;
    }

    BigDecimal total() {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < products.size(); i++) {
            sum = sum.add(lineSubtotal(i));
        }
        return sum;
    }

    void place() {
        if (products.isEmpty()) {
            throw new IllegalStateException();
        }
        status = 1;
        sendEmail();
    }

    int exportAuditSize() {
        return auditLog.size();
    }

    void cancel() {
        status = 2;
    }

    boolean isPlaced() {
        return status == 1;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        ShopManager shop = new ShopManager();
        shop.addLine("a", 2, new BigDecimal("3.50"));
        shop.addLine("b", 1, new BigDecimal("4.00"));
        System.out.println(shop.total().stripTrailingZeros().toPlainString());
        shop.place();
        System.out.println(shop.isPlaced());
        boolean rejected = false;
        try {
            shop.addLine("c", 1, BigDecimal.ONE);
        } catch (IllegalStateException e) {
            rejected = true;
        }
        System.out.println(rejected);
        shop.cancel();
        System.out.println(shop.isPlaced());
        boolean emptyRejected = false;
        try {
            new ShopManager().place();
        } catch (IllegalStateException e) {
            emptyRejected = true;
        }
        System.out.println(emptyRejected);
    }
}

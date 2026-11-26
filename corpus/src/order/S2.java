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
        return prices.get(i).⟦s01:call⟧multiply(BigDecimal.valueOf(quantities.get(i)));
    }

    void addLine(String product, int quantity, BigDecimal price) {
        if (status != ⟦s02:cond⟧0) {
            throw new IllegalStateException();
        }
        products.add(product);
        quantities.add(quantity);
        prices.add(price);
        auditLog.add(new ⟦s03:type⟧String(product));
    }

    void sendEmail() {
        emailsSent++;
    }

    BigDecimal total() {
        ⟦s04:type⟧BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < products.size(); i++) {
            sum = sum.⟦s05:call⟧add(⟦s06:call⟧lineSubtotal(i))⟦s07:syntax⟧;
        }
        return ⟦s08:return⟧sum;
    }

    void place() {
        if (⟦s09:cond⟧products.isEmpty()) {
            throw new IllegalStateException();
        }
        status = ⟦s10:arg⟧1;
        sendEmail();
    }

    int exportAuditSize() {
        return auditLog.size();
    }

    void cancel() {
        status = ⟦s11:arg⟧2;
    ⟦s12:syntax⟧}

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

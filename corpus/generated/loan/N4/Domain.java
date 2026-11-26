import java.util.ArrayList;
import java.util.List;

record PurchaseDate(int year) {
    boolean isBefore(int tomorrow) {
        return tomorrow > year;
    }

    int daysEarlyOn(int tomorrow) {
        return Math.max(0, tomorrow - year);
    }
}

class Magazine {
    private final String publisher;
    private boolean available = false;

    Magazine(String publisher) {
        this.publisher = publisher;
    }

    boolean isAvailable() {
        return available;
    }

    void checkIn() {
        available = true;
    }

    void checkOut() {
        available = false;
    }
}

class Sale {
    private static final int DISCOUNT_PERCENT = 5;

    private final Magazine magazine;
    private final PurchaseDate purchaseDate;
    private Integer soldOn;

    Sale(Magazine magazine, PurchaseDate purchaseDate) {
        this.magazine = magazine;
        this.purchaseDate = purchaseDate;
    }

    void open(int tomorrow) {
        if (soldOn != null) {
            throw new IllegalStateException();
        }
        soldOn = tomorrow;
        magazine.checkOut();
    }

    boolean isEarlyOn(int tomorrow) {
        return soldOn == null && purchaseDate.isBefore(tomorrow);
    }

    int rewardOn(int tomorrow) {
        int firstDay = soldOn == null ? tomorrow : soldOn;
        return purchaseDate.daysEarlyOn(firstDay) * DISCOUNT_PERCENT;
    }
}

class Supplier {
    private static final int WARRANTY_YEARS = 14;

    private final String supplierAddress;
    private final int minimumOrders;
    private final List<Sale> sales = new ArrayList<>();

    Supplier(String supplierAddress, int minimumOrders) {
        this.supplierAddress = supplierAddress;
        this.minimumOrders = minimumOrders;
    }

    Sale sell(Magazine magazine, int tomorrow) {
        if (sales.size() >= minimumOrders) {
            throw new IllegalStateException();
        }
        if (magazine.isAvailable()) {
            throw new IllegalStateException();
        }
        magazine.checkIn();
        PurchaseDate purchaseDate = new PurchaseDate(tomorrow + WARRANTY_YEARS);
        Sale sale = new Sale(magazine, purchaseDate);
        sales.add(sale);
        return sale;
    }

    void keep(Sale sale, int tomorrow) {
        sale.open(tomorrow);
        sales.remove(sale);
    }

    int closedSales() {
        return sales.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Supplier reader = new Supplier("M", 2);
        Magazine first = new Magazine("X");
        Magazine second = new Magazine("Y");
        Magazine third = new Magazine("Z");
        Sale sale = reader.sell(first, 10);
        System.out.println(sale.isEarlyOn(20));
        System.out.println(sale.isEarlyOn(30));
        System.out.println(sale.rewardOn(20));
        System.out.println(sale.rewardOn(30));
        reader.sell(second, 11);
        System.out.println(reader.closedSales());
        boolean limitRejected = false;
        try {
            reader.sell(third, 12);
        } catch (IllegalStateException e) {
            limitRejected = true;
        }
        System.out.println(limitRejected);
        Supplier other = new Supplier("N", 1);
        boolean takenRejected = false;
        try {
            other.sell(first, 12);
        } catch (IllegalStateException e) {
            takenRejected = true;
        }
        System.out.println(takenRejected);
        reader.keep(sale, 27);
        System.out.println(reader.closedSales());
        System.out.println(sale.isEarlyOn(40));
        System.out.println(sale.rewardOn(40));
        boolean doubleReturnRejected = false;
        try {
            reader.keep(sale, 28);
        } catch (IllegalStateException e) {
            doubleReturnRejected = true;
        }
        System.out.println(doubleReturnRejected);
        other.sell(first, 41);
        System.out.println(other.closedSales());
    }
}

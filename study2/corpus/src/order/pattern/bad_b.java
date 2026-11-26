interface ShippingStrategy {}

class FlatShipping implements ShippingStrategy {}

class FreeAbove implements ShippingStrategy {}

class ShippingFactory {
    static ShippingFactory instance = new ShippingFactory();
    ShippingStrategy current;

    void configure(String country) {
        current = country.equals("DE") ? new FreeAbove() : new FlatShipping();
    }
}

class OrderObserver {
    static int amountDue(int cents, String country) {
        ShippingFactory.instance.configure(country);
        ShippingStrategy strategy = ShippingFactory.instance.current;
        if (strategy instanceof FreeAbove) {
            return cents >= 5000 ? cents : cents + 499;
        }
        return cents + 999;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(OrderObserver.amountDue(6000, "DE") + " " + OrderObserver.amountDue(100, "FR"));
    }
}

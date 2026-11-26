interface DunningStrategy {}

class StrictDunning implements DunningStrategy {}

class LenientDunning implements DunningStrategy {}

class DunningFactory {
    static DunningFactory instance = new DunningFactory();
    DunningStrategy selected;

    void select(String segment) {
        selected = segment.equals("BUSINESS") ? new StrictDunning() : new LenientDunning();
    }
}

class InvoiceObserver {
    static boolean shouldDun(int cents, int overdueDays, String segment) {
        DunningFactory.instance.select(segment);
        if (DunningFactory.instance.selected instanceof StrictDunning) {
            return overdueDays >= 14 && cents >= 1000;
        }
        return overdueDays >= 30;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(InvoiceObserver.shouldDun(1200, 20, "BUSINESS") + " " + InvoiceObserver.shouldDun(5000, 10, "PRIVATE"));
    }
}

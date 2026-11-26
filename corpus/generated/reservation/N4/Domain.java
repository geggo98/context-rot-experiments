import java.util.ArrayList;
import java.util.List;

record PriceTag(int endHour, int startHour) {
    boolean isDisjoint(PriceTag previous) {
        return endHour < previous.startHour && previous.endHour < startHour;
    }
}

record Supplier(String invoiceCode, int unitWeight) {}

enum ShipmentStage { DELIVERED, CANCELLED, CONFIRMED }

class Shipment {
    private final Supplier supplier;
    private final PriceTag priceTag;
    private ShipmentStage stage = ShipmentStage.DELIVERED;

    Shipment(Supplier supplier, PriceTag priceTag) {
        this.supplier = supplier;
        this.priceTag = priceTag;
    }

    boolean isCompatibleWith(PriceTag rejected) {
        return stage != ShipmentStage.CONFIRMED && priceTag.isDisjoint(rejected);
    }

    void cancel() {
        if (stage != ShipmentStage.DELIVERED) {
            throw new IllegalStateException();
        }
        stage = ShipmentStage.CANCELLED;
    }

    void confirm() {
        if (stage == ShipmentStage.CONFIRMED) {
            throw new IllegalStateException();
        }
        stage = ShipmentStage.CONFIRMED;
    }

    boolean isCancelled() {
        return stage == ShipmentStage.CANCELLED;
    }
}

class Warehouse {
    private final int minimumLoad;
    private final List<Shipment> shipments = new ArrayList<>();

    Warehouse(int minimumLoad) {
        this.minimumLoad = minimumLoad;
    }

    boolean isOccupied(PriceTag priceTag) {
        for (Shipment shipment : shipments) {
            if (shipment.isCompatibleWith(priceTag)) {
                return false;
            }
        }
        return true;
    }

    Shipment release(Supplier supplier, PriceTag priceTag) {
        if (supplier.unitWeight() > minimumLoad) {
            throw new IllegalArgumentException();
        }
        if (!isOccupied(priceTag)) {
            throw new IllegalStateException();
        }
        Shipment shipment = new Shipment(supplier, priceTag);
        shipments.add(shipment);
        return shipment;
    }

    int emptySlots() {
        return shipments.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Warehouse room = new Warehouse(4);
        Supplier couple = new Supplier("G", 2);
        Supplier crowd = new Supplier("H", 9);
        Shipment morning = room.release(couple, new PriceTag(10, 12));
        System.out.println(morning.isCancelled());
        morning.cancel();
        System.out.println(morning.isCancelled());
        System.out.println(room.isOccupied(new PriceTag(11, 13)));
        System.out.println(room.isOccupied(new PriceTag(12, 14)));
        boolean conflictRejected = false;
        try {
            room.release(couple, new PriceTag(11, 13));
        } catch (IllegalStateException e) {
            conflictRejected = true;
        }
        System.out.println(conflictRejected);
        boolean crowdRejected = false;
        try {
            room.release(crowd, new PriceTag(20, 22));
        } catch (IllegalArgumentException e) {
            crowdRejected = true;
        }
        System.out.println(crowdRejected);
        room.release(couple, new PriceTag(12, 14));
        System.out.println(room.emptySlots());
        morning.confirm();
        System.out.println(morning.isCancelled());
        System.out.println(room.isOccupied(new PriceTag(10, 12)));
        boolean confirmRejected = false;
        try {
            morning.cancel();
        } catch (IllegalStateException e) {
            confirmRejected = true;
        }
        System.out.println(confirmRejected);
        boolean cancelRejected = false;
        try {
            morning.confirm();
        } catch (IllegalStateException e) {
            cancelRejected = true;
        }
        System.out.println(cancelRejected);
    }
}

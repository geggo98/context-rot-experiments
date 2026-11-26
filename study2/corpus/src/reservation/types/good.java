import java.math.BigDecimal;

record Money(BigDecimal amount) {
    Money times(int factor) {
        return new Money(amount.multiply(BigDecimal.valueOf(factor)));
    }
}

record RoomNumber(String code) {}

record Nights(int count) {}

sealed interface ReservationStatus permits Requested, Confirmed, Cancelled {}
record Requested() implements ReservationStatus {}
record Confirmed() implements ReservationStatus {}
record Cancelled() implements ReservationStatus {}

record Reservation(RoomNumber room, Money nightlyRate, Nights nights, ReservationStatus status) {
    Money charge() {
        return switch (status) {
            case Requested requested -> new Money(BigDecimal.ZERO);
            case Confirmed confirmed -> nightlyRate.times(nights.count());
            case Cancelled cancelled -> nightlyRate;
        };
    }

    boolean canCheckIn() {
        return status instanceof Confirmed;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Money rate = new Money(new BigDecimal("89.50"));
        Reservation held = new Reservation(new RoomNumber("101"), rate, new Nights(3), new Confirmed());
        Reservation dropped = new Reservation(new RoomNumber("102"), rate, new Nights(3), new Cancelled());
        System.out.printf("%.2f %.2f %b%n", held.charge().amount(), dropped.charge().amount(), held.canCheckIn());
    }
}

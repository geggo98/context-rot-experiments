record Rate(double euros) {
    Rate times(int factor) {
        return new Rate(euros * factor);
    }
}

// status: confirmed == true, requested == false, cancelled == null
record Reservation(int room, Rate nightlyRate, int nights, Boolean status) {
    float charge() {
        if (status == null) {
            return (float) nightlyRate.euros();
        }
        if (status) {
            return (float) nightlyRate.times(nights).euros();
        }
        return 0f;
    }

    Boolean canCheckIn() {
        return status != null && status;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Rate rate = new Rate(89.50);
        Reservation held = new Reservation(101, rate, 3, Boolean.TRUE);
        Reservation dropped = new Reservation(102, rate, 3, null);
        System.out.printf("%.2f %.2f %b%n", held.charge(), dropped.charge(), held.canCheckIn());
    }
}

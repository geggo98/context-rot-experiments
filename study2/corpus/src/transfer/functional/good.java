import java.util.List;

sealed interface Channel permits Sepa, Instant, Swift {}
record Sepa() implements Channel {}
record Instant(int surchargeCents) implements Channel {}
record Swift(int permille, int minimumCents) implements Channel {}

record Transfer(int cents, Channel channel) {
    int feeCents() {
        return switch (channel) {
            case Sepa sepa -> 0;
            case Instant instant -> instant.surchargeCents();
            case Swift swift -> Math.max(cents * swift.permille() / 1000, swift.minimumCents());
        };
    }
}

class FeeSchedule {
    static int totalFees(List<Transfer> transfers) {
        return transfers.stream().mapToInt(Transfer::feeCents).sum();
    }

    static List<Transfer> chargeable(List<Transfer> transfers) {
        return transfers.stream().filter(transfer -> transfer.feeCents() > 0).toList();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Transfer> transfers = List.of(new Transfer(100000, new Sepa()), new Transfer(20000, new Instant(50)), new Transfer(400000, new Swift(3, 500)));
        System.out.println(FeeSchedule.totalFees(transfers) + " " + FeeSchedule.chargeable(transfers).size());
    }
}

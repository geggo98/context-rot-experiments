import java.util.List;

sealed interface Coverage permits FullCover, PartialCover, Excluded {}
record FullCover() implements Coverage {}
record PartialCover(int percent) implements Coverage {}
record Excluded() implements Coverage {}

record Damage(int cents, Coverage coverage) {
    int reimbursedCents() {
        return switch (coverage) {
            case FullCover full -> cents;
            case PartialCover partial -> cents * partial.percent() / 100;
            case Excluded excluded -> 0;
        };
    }
}

class Settlement {
    static int payout(List<Damage> damages) {
        return damages.stream().mapToInt(Damage::reimbursedCents).sum();
    }

    static List<Damage> declined(List<Damage> damages) {
        return damages.stream().filter(damage -> damage.reimbursedCents() == 0).toList();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Damage> damages = List.of(new Damage(40000, new FullCover()), new Damage(10000, new PartialCover(70)), new Damage(5000, new Excluded()));
        System.out.println(Settlement.payout(damages) + " " + Settlement.declined(damages).size());
    }
}

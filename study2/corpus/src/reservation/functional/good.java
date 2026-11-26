import java.util.List;

sealed interface Extra permits Breakfast, Parking, Minibar {}
record Breakfast(int persons) implements Extra {}
record Parking(int days) implements Extra {}
record Minibar(int consumedCents) implements Extra {}

class Folio {
    static int cost(Extra extra) {
        return switch (extra) {
            case Breakfast breakfast -> breakfast.persons() * 1500;
            case Parking parking -> parking.days() * 1200;
            case Minibar minibar -> minibar.consumedCents();
        };
    }

    static int extrasTotal(List<Extra> extras) {
        return extras.stream().mapToInt(Folio::cost).sum();
    }

    static List<Extra> billable(List<Extra> extras) {
        return extras.stream().filter(extra -> cost(extra) > 0).toList();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Extra> extras = List.of(new Breakfast(2), new Parking(3), new Minibar(0));
        System.out.println(Folio.extrasTotal(extras) + " " + Folio.billable(extras).size());
    }
}

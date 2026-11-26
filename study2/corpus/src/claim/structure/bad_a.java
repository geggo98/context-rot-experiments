import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class ClaimSystem {
    private final Map<String, Integer> transfers = new HashMap<>();
    private final Map<String, Integer> premiums = new HashMap<>();
    private final List<String> garages = new ArrayList<>();
    private int printedLetters;

    void registerGarage(String name) {
        garages.add(name);
    }

    int quotePremium(String customer, int age) {
        premiums.put(customer, age < 25 ? 90000 : 45000);
        return premiums.get(customer);
    }

    void printLetter(String address) {
        printedLetters = printedLetters + 1;
    }

    int settle(String id, int lossCents, int deductibleCents) {
        transfers.merge(id, Math.max(0, lossCents - deductibleCents), Integer::sum);
        return transfers.getOrDefault(id, 0);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new ClaimSystem().settle("c1", 90000, 15000));
    }
}

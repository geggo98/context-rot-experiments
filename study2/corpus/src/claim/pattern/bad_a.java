record Claim(int lossCents, String product) {
    int payout() {
        int deductible;
        if (product.equals("CAR")) {
            deductible = 15000;
        } else if (product.equals("HOME")) {
            if (lossCents * 10 / 100 > 5000) {
                deductible = lossCents * 10 / 100;
            } else {
                deductible = 5000;
            }
        } else {
            deductible = 5000;
        }
        if (lossCents < deductible) {
            return 0;
        }
        return lossCents - deductible;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Claim(90000, "CAR").payout() + " " + new Claim(30000, "HOME").payout());
    }
}

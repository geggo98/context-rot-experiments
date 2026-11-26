record Order(int cents, String country) {
    int amountDue() {
        if (country.equals("DE")) {
            if (cents >= 5000) {
                return cents;
            } else {
                return cents + 499;
            }
        } else if (country.equals("FR")) {
            return cents + 999;
        } else if (country.equals("IT")) {
            return cents + 999;
        } else {
            return cents + 999;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Order(6000, "DE").amountDue() + " " + new Order(100, "FR").amountDue());
    }
}

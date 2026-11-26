record Invoice(int cents, int overdueDays) {
    boolean shouldDun(String segment) {
        if (segment.equals("BUSINESS")) {
            if (overdueDays >= 14) {
                if (cents >= 1000) {
                    return true;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else if (segment.equals("PRIVATE")) {
            return overdueDays >= 30;
        } else if (segment.equals("EDUCATION")) {
            return overdueDays >= 30;
        } else {
            return overdueDays >= 30;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Invoice(1200, 20).shouldDun("BUSINESS") + " " + new Invoice(5000, 10).shouldDun("PRIVATE"));
    }
}

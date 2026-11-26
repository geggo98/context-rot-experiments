record Transfer(String debtor, String creditor, int cents) {
    boolean isAllowed() {
        if (debtor.equals(creditor)) {
            return false;
        } else if (cents > 500000) {
            return false;
        } else if (creditor.startsWith("DE")) {
            return true;
        } else if (cents > 100000) {
            return false;
        } else {
            return true;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Transfer("DE01", "DE02", 200000).isAllowed() + " " + new Transfer("DE01", "DE01", 100).isAllowed() + " " + new Transfer("DE01", "FR01", 200000).isAllowed());
    }
}

import java.util.HashMap;
import java.util.Map;

class BankSystem {
    private final Map<String, Integer> balances = new HashMap<>();
    private final Map<String, String> advisors = new HashMap<>();
    private final Map<String, Double> exchangeRates = new HashMap<>();
    private int sentSms;

    void openAccount(String iban, int cents) {
        balances.put(iban, cents);
    }

    void assignAdvisor(String iban, String advisor) {
        advisors.put(iban, advisor);
    }

    void updateExchangeRate(String currency, double rate) {
        exchangeRates.put(currency, rate);
    }

    void sendSms(String phone) {
        sentSms = sentSms + 1;
    }

    int transfer(String debtorIban, String creditorIban, int cents) {
        balances.put(debtorIban, balances.get(debtorIban) - cents);
        balances.put(creditorIban, balances.get(creditorIban) + cents);
        return balances.get(debtorIban);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        BankSystem bank = new BankSystem();
        bank.openAccount("DE01", 10000);
        bank.openAccount("DE02", 500);
        System.out.println(bank.transfer("DE01", "DE02", 2500));
    }
}

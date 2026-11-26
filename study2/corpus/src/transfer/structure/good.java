import java.util.HashMap;
import java.util.Map;

record Account(String iban, int balanceCents) {}

interface AccountStore {
    Account byIban(String iban);

    void store(Account account);
}

class InMemoryAccounts implements AccountStore {
    private final Map<String, Account> accounts = new HashMap<>();

    public Account byIban(String iban) {
        return accounts.get(iban);
    }

    public void store(Account account) {
        accounts.put(account.iban(), account);
    }
}

class ExecuteTransfer {
    private final AccountStore accounts;

    ExecuteTransfer(AccountStore accounts) {
        this.accounts = accounts;
    }

    int run(String debtorIban, String creditorIban, int cents) {
        accounts.store(new Account(debtorIban, accounts.byIban(debtorIban).balanceCents() - cents));
        accounts.store(new Account(creditorIban, accounts.byIban(creditorIban).balanceCents() + cents));
        return accounts.byIban(debtorIban).balanceCents();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        AccountStore accounts = new InMemoryAccounts();
        accounts.store(new Account("DE01", 10000));
        accounts.store(new Account("DE02", 500));
        System.out.println(new ExecuteTransfer(accounts).run("DE01", "DE02", 2500));
    }
}

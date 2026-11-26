import java.math.BigDecimal;

class AccountDto {
    private String iban;
    private BigDecimal balance;

    public String getIban() {
        return iban;
    }

    public void setIban(String iban) {
        this.iban = iban;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }
}

class TransferDto {
    private AccountDto source;
    private AccountDto target;
    private BigDecimal amount;
    private String status = "PENDING";

    public AccountDto getSource() {
        return source;
    }

    public void setSource(AccountDto source) {
        this.source = source;
    }

    public AccountDto getTarget() {
        return target;
    }

    public void setTarget(AccountDto target) {
        this.target = target;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

class TransferService {
    public boolean covers(AccountDto account, BigDecimal amount) {
        return account.getBalance().compareTo(amount) ⟦s01:cond⟧>= 0;
    }

    public void withdraw(AccountDto account, BigDecimal amount) {
        if (!⟦s03:cond⟧covers(account, amount)) {
            throw new IllegalStateException();
        }
        account.setBalance(account.getBalance().⟦s02:call⟧subtract(amount));
    }

    public void deposit(AccountDto account, ⟦s04:type⟧BigDecimal amount) {
        account.setBalance(account.getBalance().add(⟦s05:arg⟧amount⟦s06:syntax⟧));
    }

    public TransferDto createTransfer(AccountDto source, ⟦s07:type⟧AccountDto target, BigDecimal amount) {
        if (source.getIban().equals(target.getIban())) {
            throw new IllegalArgumentException();
        }
        TransferDto transfer = new TransferDto();
        transfer.setSource(source);
        transfer.setTarget(target);
        transfer.setAmount(amount);
        return transfer;
    }

    public void executeTransfer(TransferDto transfer) {
        if (!transfer.getStatus().equals("PENDING")) {
            throw new IllegalStateException();
        }
        if (!covers(transfer.getSource(), transfer.getAmount())) ⟦s08:syntax⟧{
            transfer.setStatus(⟦s09:arg⟧"REJECTED");
            return;
        }
        ⟦s10:call⟧withdraw(transfer.getSource(), transfer.getAmount());
        ⟦s11:call⟧deposit(transfer.getTarget(), transfer.getAmount());
        transfer.setStatus("BOOKED");
    }

    public boolean isBooked(TransferDto transfer) {
        return ⟦s12:return⟧transfer.getStatus().equals("BOOKED");
    }

    public boolean isRejected(TransferDto transfer) {
        return transfer.getStatus().equals("REJECTED");
    }
}
//---HARNESS---
class Harness {
    static AccountDto account(String iban, String balance) {
        AccountDto account = new AccountDto();
        account.setIban(iban);
        account.setBalance(new BigDecimal(balance));
        return account;
    }

    static String plain(BigDecimal money) {
        return money.stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        TransferService service = new TransferService();
        AccountDto source = account("A", "100.00");
        AccountDto target = account("B", "20.00");
        TransferDto booked = service.createTransfer(source, target, new BigDecimal("30.50"));
        service.executeTransfer(booked);
        System.out.println(service.isBooked(booked));
        System.out.println(plain(source.getBalance()));
        System.out.println(plain(target.getBalance()));
        TransferDto overdraft = service.createTransfer(source, target, new BigDecimal("500.00"));
        service.executeTransfer(overdraft);
        System.out.println(service.isBooked(overdraft));
        System.out.println(service.isRejected(overdraft));
        System.out.println(plain(source.getBalance()));
        boolean withdrawRejected = false;
        try {
            service.withdraw(source, new BigDecimal("500.00"));
        } catch (IllegalStateException e) {
            withdrawRejected = true;
        }
        System.out.println(withdrawRejected);
        boolean repeatRejected = false;
        try {
            service.executeTransfer(booked);
        } catch (IllegalStateException e) {
            repeatRejected = true;
        }
        System.out.println(repeatRejected);
        boolean sameAccountRejected = false;
        try {
            service.createTransfer(source, source, new BigDecimal("1.00"));
        } catch (IllegalArgumentException e) {
            sameAccountRejected = true;
        }
        System.out.println(sameAccountRejected);
    }
}

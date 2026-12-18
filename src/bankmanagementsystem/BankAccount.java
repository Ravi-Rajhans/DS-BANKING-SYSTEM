package bankmanagementsystem;

public class BankAccount {
    private String accountHolder;
    private long accountNumber;
    private double balance;
    private Long customerId;
    private String passwordHash;
    private String pinHash;
    private String status;

    public BankAccount(String accountHolder, long accountNumber, double balance) {
        this(accountHolder, accountNumber, balance, null, null, null, "ACTIVE");
    }

    public BankAccount(String accountHolder, long accountNumber, double balance,
                       Long customerId, String passwordHash, String pinHash, String status) {
        this.accountHolder = accountHolder;
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.customerId = customerId;
        this.passwordHash = passwordHash;
        this.pinHash = pinHash;
        this.status = (status != null && !status.trim().isEmpty()) ? status : "ACTIVE";
    }

    public String getAccountHolder() {
        return accountHolder;
    }

    public void setAccountHolder(String accountHolder) {
        this.accountHolder = accountHolder;
    }

    public long getAccountNumber() {
        return accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getPinHash() {
        return pinHash;
    }

    public void setPinHash(String pinHash) {
        this.pinHash = pinHash;
    }

    public boolean hasPin() {
        return pinHash != null && !pinHash.isEmpty();
    }

    public boolean hasPassword() {
        return passwordHash != null && !passwordHash.isEmpty();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean deposit(double amount) {
        if (Double.isFinite(amount) && amount > 0) {
            balance += amount;
            return true;
        }
        return false;
    }

    public boolean withdraw(double amount) {
        if (Double.isFinite(amount) && amount > 0 && amount <= balance) {
            balance -= amount;
            return true;
        }
        return false;
    }
}

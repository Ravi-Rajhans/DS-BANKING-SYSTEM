package bankmanagementsystem;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a single banking transaction entry.
 */
public class Transaction {
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final long transactionId;
    private final long accountNumber;
    private final String type;
    private final double amount;
    private final double balanceAfter;
    private final String description;
    private final LocalDateTime timestamp;

    public Transaction(long transactionId, long accountNumber, String type,
                       double amount, double balanceAfter, String description) {
        this(transactionId, accountNumber, type, amount, balanceAfter, description, LocalDateTime.now());
    }

    public Transaction(long transactionId, long accountNumber, String type,
                       double amount, double balanceAfter, String description, LocalDateTime timestamp) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.description = description;
        this.timestamp = timestamp != null ? timestamp : LocalDateTime.now();
    }

    public long getTransactionId() {
        return transactionId;
    }

    public long getAccountNumber() {
        return accountNumber;
    }

    public String getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return String.format("[%s] #%d | %-12s | ₹%.2f | Balance: ₹%.2f | %s",
                timestamp.format(FORMATTER), transactionId, type, amount, balanceAfter, description);
    }
}

package bankmanagementsystem;

import java.time.LocalDateTime;

/**
 * Represents a loan application linked to a bank account.
 */
public class Loan {
    private final long loanId;
    private final long accountNumber;
    private final String loanType;
    private final double amount;
    private final int tenureMonths;
    private final double interestRate;
    private String status;
    private final LocalDateTime appliedAt;

    public Loan(long loanId, long accountNumber, String loanType, double amount,
                int tenureMonths, double interestRate, String status) {
        this(loanId, accountNumber, loanType, amount, tenureMonths, interestRate, status, LocalDateTime.now());
    }

    public Loan(long loanId, long accountNumber, String loanType, double amount,
                int tenureMonths, double interestRate, String status, LocalDateTime appliedAt) {
        this.loanId = loanId;
        this.accountNumber = accountNumber;
        this.loanType = loanType;
        this.amount = amount;
        this.tenureMonths = tenureMonths;
        this.interestRate = interestRate;
        this.status = status;
        this.appliedAt = appliedAt != null ? appliedAt : LocalDateTime.now();
    }

    public long getLoanId() {
        return loanId;
    }

    public long getAccountNumber() {
        return accountNumber;
    }

    public String getLoanType() {
        return loanType;
    }

    public double getAmount() {
        return amount;
    }

    public int getTenureMonths() {
        return tenureMonths;
    }

    public double getInterestRate() {
        return interestRate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }
}

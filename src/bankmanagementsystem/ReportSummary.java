package bankmanagementsystem;

import java.util.Collections;
import java.util.List;

/**
 * Aggregated daily or monthly transaction report summary.
 */
public class ReportSummary {
    private final String periodLabel;
    private final int transactionCount;
    private final double totalDeposits;
    private final double totalWithdrawals;
    private final double totalTransfers;
    private final List<Transaction> transactions;

    public ReportSummary(String periodLabel, int transactionCount, double totalDeposits,
                         double totalWithdrawals, double totalTransfers, List<Transaction> transactions) {
        this.periodLabel = periodLabel;
        this.transactionCount = transactionCount;
        this.totalDeposits = totalDeposits;
        this.totalWithdrawals = totalWithdrawals;
        this.totalTransfers = totalTransfers;
        this.transactions = transactions != null
                ? Collections.unmodifiableList(transactions)
                : Collections.emptyList();
    }

    public String getPeriodLabel() {
        return periodLabel;
    }

    public int getTransactionCount() {
        return transactionCount;
    }

    public double getTotalDeposits() {
        return totalDeposits;
    }

    public double getTotalWithdrawals() {
        return totalWithdrawals;
    }

    public double getTotalTransfers() {
        return totalTransfers;
    }

    public double getNetFlow() {
        return totalDeposits - totalWithdrawals;
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }
}

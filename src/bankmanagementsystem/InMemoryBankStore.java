package bankmanagementsystem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory backing store used when MySQL is unavailable or in unit tests.
 */
final class InMemoryBankStore {
    final Map<Long, Customer> customers = new LinkedHashMap<>();
    final Map<Long, BankAccount> accounts = new LinkedHashMap<>();
    final List<Transaction> transactions = new ArrayList<>();
    final Map<Long, Loan> loans = new LinkedHashMap<>();

    long nextCustomerId = 1L;
    long nextAccountNumber = 21000000000001L;
    long nextTransactionId = 1L;
    long nextLoanId = 1L;

    void recordTransaction(long accountNumber, String type, double amount,
                           double balanceAfter, String description) {
        transactions.add(new Transaction(
                nextTransactionId++, accountNumber, type, amount, balanceAfter, description));
    }
}

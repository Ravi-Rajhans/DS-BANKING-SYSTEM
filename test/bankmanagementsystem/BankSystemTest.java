package bankmanagementsystem;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * Self-contained test suite covering all 10 banking system modules.
 */
public class BankSystemTest {
    private static int passed = 0;

    public static void main(String[] args) {
        testBankAccountDepositAndWithdraw();
        testBankAccountRejectsInvalidAmounts();
        testTransactionFormatting();
        testOperationResult();
        testSecurityHashingAndPin();
        testBankServiceValidation();
        testInMemoryEndToEndFlow();
        testCustomerAccountCrudAndSearch();
        testAtmPinAndSecurityModules();
        testLoansAndMiniStatement();
        testAdminAndReportsModules();

        System.out.println("All " + passed + " tests passed!");
    }

    private static void testBankAccountDepositAndWithdraw() {
        BankAccount account = new BankAccount("Ravi", 21000000000001L, 5000.0);
        assertEquals("Ravi", account.getAccountHolder(), "Account holder should match");
        assertEquals(21000000000001L, account.getAccountNumber(), "Account number should match");
        assertClose(5000.0, account.getBalance(), "Initial balance should match");

        assertTrue(account.deposit(2000.0), "Positive deposit should succeed");
        assertClose(7000.0, account.getBalance(), "Balance should increase after deposit");

        assertTrue(account.withdraw(1500.0), "Valid withdrawal should succeed");
        assertClose(5500.0, account.getBalance(), "Balance should decrease after withdrawal");

        assertTrue(account.withdraw(5500.0), "Withdrawing exact balance should succeed");
        assertClose(0.0, account.getBalance(), "Balance should be zero");
    }

    private static void testBankAccountRejectsInvalidAmounts() {
        BankAccount account = new BankAccount("Anita", 21000000000002L, 1000.0);

        assertFalse(account.deposit(0.0), "Zero deposit should fail");
        assertFalse(account.deposit(-250.0), "Negative deposit should fail");
        assertFalse(account.deposit(Double.NaN), "NaN deposit should fail");
        assertFalse(account.deposit(Double.POSITIVE_INFINITY), "Infinite deposit should fail");

        assertFalse(account.withdraw(0.0), "Zero withdrawal should fail");
        assertFalse(account.withdraw(-100.0), "Negative withdrawal should fail");
        assertFalse(account.withdraw(1000.01), "Overdraft withdrawal should fail");
        assertFalse(account.withdraw(Double.NaN), "NaN withdrawal should fail");
        assertFalse(account.withdraw(Double.POSITIVE_INFINITY), "Infinite withdrawal should fail");

        assertClose(1000.0, account.getBalance(), "Balance should remain unchanged after invalid operations");
    }

    private static void testTransactionFormatting() {
        LocalDateTime ts = LocalDateTime.of(2026, 12, 18, 17, 30, 0);
        Transaction tx = new Transaction(
                42L, 21000000000001L, "TRANSFER_OUT", 1500.0, 3500.0, "Transferred to 21000000000002", ts);

        assertEquals(42L, tx.getTransactionId(), "Transaction ID should match");
        assertEquals(21000000000001L, tx.getAccountNumber(), "Account number should match");
        assertEquals("TRANSFER_OUT", tx.getType(), "Type should match");
        assertClose(1500.0, tx.getAmount(), "Amount should match");
        assertClose(3500.0, tx.getBalanceAfter(), "Balance after should match");
        assertEquals(ts, tx.getTimestamp(), "Timestamp should match");

        String formatted = tx.toString();
        assertTrue(formatted.contains("[2026-12-18 17:30:00]"), "Formatted output should include timestamp");
        assertTrue(formatted.contains("#42"), "Formatted output should include ID");
        assertTrue(formatted.contains("TRANSFER_OUT"), "Formatted output should include type");
        assertTrue(formatted.contains("Transferred to 21000000000002"), "Formatted output should include description");
    }

    private static void testOperationResult() {
        OperationResult ok = new OperationResult(true, "Done");
        assertTrue(ok.isSuccess(), "Success flag should be true");
        assertEquals("Done", ok.getMessage(), "Message should match");
    }

    private static void testSecurityHashingAndPin() {
        String hash = SecurityUtil.hashSecret("secret123");
        assertTrue(hash != null && hash.contains(":"), "Hashed secret should contain salt separator");
        assertTrue(SecurityUtil.verifySecret("secret123", hash), "Valid secret should verify");
        assertFalse(SecurityUtil.verifySecret("wrong", hash), "Invalid secret should fail");

        String pin = SecurityUtil.generateFourDigitPin();
        assertTrue(SecurityUtil.isValidPin(pin), "Generated PIN should be 4 digits");
        assertFalse(SecurityUtil.isValidPin("123"), "3-digit PIN should be rejected");
        assertFalse(SecurityUtil.isValidPin("12ab"), "Non-numeric PIN should be rejected");
    }

    private static void testBankServiceValidation() {
        BankService service = new BankService(false);

        assertThrows(IllegalArgumentException.class, () -> service.createAccount("   ", 500.0),
                "Blank account holder should throw");
        assertThrows(IllegalArgumentException.class, () -> service.createAccount(null, 500.0),
                "Null account holder should throw");
        assertThrows(IllegalArgumentException.class, () -> service.createAccount("Ravi", -1.0),
                "Negative initial deposit should throw");
        assertThrows(IllegalArgumentException.class, () -> service.createAccount("Ravi", Double.NaN),
                "NaN initial deposit should throw");

        assertFalse(service.deposit(21000000000001L, 0.0).isSuccess(), "Zero deposit should fail validation");
        assertFalse(service.deposit(21000000000001L, Double.POSITIVE_INFINITY).isSuccess(),
                "Infinite deposit should fail validation");

        assertFalse(service.withdraw(21000000000001L, -50.0).isSuccess(), "Negative withdrawal should fail validation");
        assertFalse(service.withdraw(21000000000001L, Double.NaN).isSuccess(), "NaN withdrawal should fail validation");

        OperationResult sameAccount = service.transfer(21000000000001L, 21000000000001L, 100.0);
        assertFalse(sameAccount.isSuccess(), "Same-account transfer should fail");
        assertEquals("Cannot transfer to the same account!", sameAccount.getMessage(),
                "Same-account transfer message should match");

        OperationResult badTransfer = service.transfer(21000000000001L, 21000000000002L, -10.0);
        assertFalse(badTransfer.isSuccess(), "Negative transfer should fail");
    }

    private static void testInMemoryEndToEndFlow() {
        BankService service = new BankService(false);
        BankAccount ravi = service.createAccount("Ravi", 5000.0);
        BankAccount anita = service.createAccount("Anita", 3000.0);

        assertEquals(21000000000001L, ravi.getAccountNumber(), "First generated account number should be 21000000000001");
        assertEquals(21000000000002L, anita.getAccountNumber(), "Second generated account number should be 21000000000002");
        assertEquals(14, String.valueOf(ravi.getAccountNumber()).length(), "Account number should be 14 digits");
        assertTrue(String.valueOf(ravi.getAccountNumber()).startsWith("210"), "Account number should start with 210");
        assertEquals(2, service.getAllAccounts().size(), "Should list 2 accounts");

        assertTrue(service.deposit(ravi.getAccountNumber(), 2000.0).isSuccess(), "Deposit should succeed");
        assertTrue(service.withdraw(ravi.getAccountNumber(), 500.0).isSuccess(), "Withdrawal should succeed");
        assertTrue(service.transfer(ravi.getAccountNumber(), anita.getAccountNumber(), 1500.0).isSuccess(),
                "Transfer should succeed");
        assertFalse(service.transfer(ravi.getAccountNumber(), anita.getAccountNumber(), 99999.0).isSuccess(),
                "Overdraft transfer should fail");

        assertClose(5000.0, service.findAccount(ravi.getAccountNumber()).getBalance(),
                "Ravi final balance should be 5000");
        assertClose(4500.0, service.findAccount(anita.getAccountNumber()).getBalance(),
                "Anita final balance should be 4500");

        List<Transaction> raviHistory = service.getTransactionHistory(ravi.getAccountNumber());
        assertEquals(4, raviHistory.size(), "Ravi should have 4 transactions");
        assertEquals("ACCOUNT_OPEN", raviHistory.get(0).getType(), "First tx should be ACCOUNT_OPEN");
        assertEquals("DEPOSIT", raviHistory.get(1).getType(), "Second tx should be DEPOSIT");
        assertEquals("WITHDRAW", raviHistory.get(2).getType(), "Third tx should be WITHDRAW");
        assertEquals("TRANSFER_OUT", raviHistory.get(3).getType(), "Fourth tx should be TRANSFER_OUT");

        List<Transaction> anitaHistory = service.getTransactionHistory(anita.getAccountNumber());
        assertEquals(2, anitaHistory.size(), "Anita should have 2 transactions");
        assertEquals("TRANSFER_IN", anitaHistory.get(1).getType(), "Second tx should be TRANSFER_IN");
    }

    private static void testCustomerAccountCrudAndSearch() {
        BankService service = new BankService(false);
        Customer c = service.registerCustomer("Suresh", "suresh@example.com", "9999900000", "Delhi");
        assertEquals(1L, c.getCustomerId(), "First customer ID should be 1");
        assertTrue(service.updateCustomer(c.getCustomerId(), "Suresh Rao", "s@example.com", "88888", "Pune").isSuccess(),
                "Customer update should succeed");
        assertEquals("Suresh Rao", service.findCustomer(c.getCustomerId()).getFullName(), "Updated name should persist");

        BankAccount acc = service.createAccount(c.getCustomerId(), "Suresh Rao", 2000.0, "pass123");
        assertEquals(1, service.searchAccounts("Suresh").size(), "Search should find Suresh");
        assertTrue(service.updateAccount(acc.getAccountNumber(), "Suresh R.", "FROZEN").isSuccess(),
                "Account update should succeed");
        assertFalse(service.deposit(acc.getAccountNumber(), 100.0).isSuccess(),
                "Frozen account should reject deposits");

        assertTrue(service.deleteAccount(acc.getAccountNumber()).isSuccess(), "Delete account should succeed");
        assertTrue(service.findAccount(acc.getAccountNumber()) == null, "Deleted account should be removed");
    }

    private static void testAtmPinAndSecurityModules() {
        BankService service = new BankService(false);
        BankAccount acc = service.createAccount(null, "Priya", 1500.0, "init123");

        assertTrue(service.verifyAccountLogin(acc.getAccountNumber(), "init123").isSuccess(),
                "Valid password login should pass");
        assertFalse(service.verifyAccountLogin(acc.getAccountNumber(), "badpass").isSuccess(),
                "Wrong password login should fail");
        assertTrue(service.changePassword(acc.getAccountNumber(), "init123", "newpass99").isSuccess(),
                "Password change should succeed");
        assertTrue(service.verifyAccountLogin(acc.getAccountNumber(), "newpass99").isSuccess(),
                "New password login should pass");

        OperationResult pinGen = service.generatePin(acc.getAccountNumber());
        assertTrue(pinGen.isSuccess(), "PIN generation should succeed");
        String generatedPin = pinGen.getMessage().substring(pinGen.getMessage().length() - 4);
        assertTrue(service.verifyPin(acc.getAccountNumber(), generatedPin), "Generated PIN should verify");
        assertTrue(service.changePin(acc.getAccountNumber(), generatedPin, "5678").isSuccess(),
                "PIN change should succeed");
        assertTrue(service.verifyPin(acc.getAccountNumber(), "5678"), "New PIN should verify");
        assertFalse(service.verifyPin(acc.getAccountNumber(), generatedPin), "Old PIN should no longer verify");
    }

    private static void testLoansAndMiniStatement() {
        BankService service = new BankService(false);
        BankAccount acc = service.createAccount(null, "Kiran", 1000.0, "pass123");
        for (int i = 1; i <= 6; i++) {
            service.deposit(acc.getAccountNumber(), 100.0 * i);
        }
        List<Transaction> mini = service.getMiniStatement(acc.getAccountNumber(), 5);
        assertEquals(5, mini.size(), "Mini statement should return latest 5 transactions");

        OperationResult loanRes = service.applyLoan(acc.getAccountNumber(), "Home Loan", 50000.0, 60);
        assertTrue(loanRes.isSuccess(), "Loan application should succeed");
        List<Loan> loans = service.getLoansForAccount(acc.getAccountNumber());
        assertEquals(1, loans.size(), "Account should have 1 loan");
        assertEquals("PENDING", loans.get(0).getStatus(), "Initial loan status should be PENDING");

        assertTrue(service.updateLoanStatus(loans.get(0).getLoanId(), "APPROVED").isSuccess(),
                "Approving loan should succeed");
        assertEquals("APPROVED", service.getLoansForAccount(acc.getAccountNumber()).get(0).getStatus(),
                "Loan status should be APPROVED");
        assertClose(53100.0, service.findAccount(acc.getAccountNumber()).getBalance(),
                "Approved loan amount should be disbursed into account");
    }

    private static void testAdminAndReportsModules() {
        BankService service = new BankService(false);
        assertTrue(service.authenticateAdmin("admin", "admin123"), "Default admin login should succeed");
        assertFalse(service.authenticateAdmin("admin", "wrong"), "Invalid admin login should fail");

        service.seedDemoAccounts();
        ReportSummary daily = service.getDailyReport(LocalDate.now());
        ReportSummary monthly = service.getMonthlyReport(YearMonth.now());
        assertTrue(daily.getTransactionCount() > 0, "Daily report should include today's transactions");
        assertTrue(monthly.getTransactionCount() >= daily.getTransactionCount(),
                "Monthly report count should be >= daily report count");
        assertTrue(daily.getTotalDeposits() > 0, "Daily report should track deposits");
        assertTrue(daily.getTotalWithdrawals() > 0, "Daily report should track withdrawals");
        assertTrue(daily.getTotalTransfers() > 0, "Daily report should track transfers");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
        passed++;
    }

    private static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " | Expected: " + expected + ", Actual: " + actual);
        }
        passed++;
    }

    private static void assertClose(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 1e-6) {
            throw new AssertionError(message + " | Expected: " + expected + ", Actual: " + actual);
        }
        passed++;
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                passed++;
                return;
            }
            throw new AssertionError(message + " | Unexpected exception: " + t.getClass().getName(), t);
        }
        throw new AssertionError(message + " | Expected " + expectedType.getSimpleName() + " to be thrown");
    }
}

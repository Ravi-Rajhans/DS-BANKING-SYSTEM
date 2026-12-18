package bankmanagementsystem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Central service covering Dashboard, Account, Customer, Banking, ATM,
 * Transactions, Loans, Admin, Reports, and Security modules.
 */
public class BankService {
    private final boolean useDatabase;
    private final InMemoryBankStore mem = new InMemoryBankStore();
    private final String adminUsername;
    private final String adminPasswordHash;

    public BankService() {
        this(true);
    }

    public BankService(boolean useDatabase) {
        this.useDatabase = useDatabase;
        String envUser = System.getenv("ADMIN_USER");
        String envPass = System.getenv("ADMIN_PASSWORD");
        this.adminUsername = (envUser != null && !envUser.trim().isEmpty()) ? envUser.trim() : "admin";
        String rawPass = (envPass != null && !envPass.isEmpty()) ? envPass : "admin123";
        this.adminPasswordHash = SecurityUtil.hashSecret(rawPass);
    }

    public boolean isUsingDatabase() {
        return useDatabase;
    }

    public String getAdminUsernameHint() {
        return adminUsername;
    }

    /**
     * Populates starter customers, accounts, PINs, passwords, and a sample loan in in-memory mode.
     */
    public void seedDemoAccounts() {
        if (useDatabase || !mem.accounts.isEmpty()) {
            return;
        }
        Customer raviCust = registerCustomer("Ravi Kumar", "ravi@dsbank.in", "+91-9876543210", "Bengaluru, India");
        Customer anitaCust = registerCustomer("Anita Sharma", "anita@dsbank.in", "+91-9876501234", "Mumbai, India");

        BankAccount ravi = createAccount(raviCust.getCustomerId(), "Ravi Kumar", 5000.0, "pass123");
        ravi.setPinHash(SecurityUtil.hashSecret("1234"));
        BankAccount anita = createAccount(anitaCust.getCustomerId(), "Anita Sharma", 3000.0, "pass123");
        anita.setPinHash(SecurityUtil.hashSecret("4321"));

        deposit(ravi.getAccountNumber(), 2500.0);
        withdraw(ravi.getAccountNumber(), 500.0);
        transfer(ravi.getAccountNumber(), anita.getAccountNumber(), 1000.0);
        applyLoan(ravi.getAccountNumber(), "Personal Loan", 25000.0, 12);
    }

    // ==================== ADMIN & SECURITY ====================

    public boolean authenticateAdmin(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        return adminUsername.equals(username.trim())
                && SecurityUtil.verifySecret(password, adminPasswordHash);
    }

    public OperationResult verifyAccountLogin(long accountNumber, String password) {
        BankAccount account = findAccount(accountNumber);
        if (account == null) {
            return new OperationResult(false, "Account not found!");
        }
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            return new OperationResult(false, "Account is currently " + account.getStatus() + ".");
        }
        if (!account.hasPassword()) {
            return new OperationResult(false, "No password configured for this account.");
        }
        if (!SecurityUtil.verifySecret(password, account.getPasswordHash())) {
            return new OperationResult(false, "Invalid account password!");
        }
        return new OperationResult(true, "Verified");
    }

    public OperationResult changePassword(long accountNumber, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 4) {
            return new OperationResult(false, "New password must be at least 4 characters.");
        }
        BankAccount account = findAccount(accountNumber);
        if (account == null) {
            return new OperationResult(false, "Account not found!");
        }
        if (account.hasPassword() && !SecurityUtil.verifySecret(currentPassword, account.getPasswordHash())) {
            return new OperationResult(false, "Current password is incorrect!");
        }

        String newHash = SecurityUtil.hashSecret(newPassword);
        if (!useDatabase) {
            account.setPasswordHash(newHash);
            return new OperationResult(true, "Password updated successfully!");
        }

        String sql = "UPDATE accounts SET password_hash = ? WHERE account_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setLong(2, accountNumber);
            ps.executeUpdate();
            return new OperationResult(true, "Password updated successfully!");
        } catch (SQLException e) {
            return new OperationResult(false, "Database error: " + e.getMessage());
        }
    }

    // ==================== CUSTOMER MODULE ====================

    public Customer registerCustomer(String fullName, String email, String phone, String address) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be empty.");
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email cannot be empty.");
        }
        if (phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone number cannot be empty.");
        }

        String nameTrim = fullName.trim();
        String emailTrim = email.trim();
        String phoneTrim = phone.trim();
        String addrTrim = address == null ? "" : address.trim();

        if (!useDatabase) {
            long id = mem.nextCustomerId++;
            Customer customer = new Customer(id, nameTrim, emailTrim, phoneTrim, addrTrim);
            mem.customers.put(id, customer);
            return customer;
        }

        String sql = "INSERT INTO customers (full_name, email, phone, address) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nameTrim);
            ps.setString(2, emailTrim);
            ps.setString(3, phoneTrim);
            ps.setString(4, addrTrim);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to generate customer ID.");
                }
                return new Customer(keys.getLong(1), nameTrim, emailTrim, phoneTrim, addrTrim);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error while registering customer: " + e.getMessage(), e);
        }
    }

    public OperationResult updateCustomer(long customerId, String fullName, String email,
                                          String phone, String address) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return new OperationResult(false, "Customer name cannot be empty.");
        }
        if (!useDatabase) {
            Customer c = mem.customers.get(customerId);
            if (c == null) {
                return new OperationResult(false, "Customer not found!");
            }
            c.setFullName(fullName.trim());
            c.setEmail(email == null ? "" : email.trim());
            c.setPhone(phone == null ? "" : phone.trim());
            c.setAddress(address == null ? "" : address.trim());
            return new OperationResult(true, "Customer updated successfully!");
        }

        String sql = "UPDATE customers SET full_name = ?, email = ?, phone = ?, address = ? WHERE customer_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, email == null ? "" : email.trim());
            ps.setString(3, phone == null ? "" : phone.trim());
            ps.setString(4, address == null ? "" : address.trim());
            ps.setLong(5, customerId);
            int rows = ps.executeUpdate();
            return rows > 0
                    ? new OperationResult(true, "Customer updated successfully!")
                    : new OperationResult(false, "Customer not found!");
        } catch (SQLException e) {
            return new OperationResult(false, "Database error: " + e.getMessage());
        }
    }

    public Customer findCustomer(long customerId) {
        if (!useDatabase) {
            return mem.customers.get(customerId);
        }
        String sql = "SELECT customer_id, full_name, email, phone, address, created_at "
                + "FROM customers WHERE customer_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapCustomer(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    public List<Customer> getAllCustomers() {
        if (!useDatabase) {
            return new ArrayList<>(mem.customers.values());
        }
        List<Customer> list = new ArrayList<>();
        String sql = "SELECT customer_id, full_name, email, phone, address, created_at "
                + "FROM customers ORDER BY customer_id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapCustomer(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
        return list;
    }

    // ==================== ACCOUNT MODULE ====================

    public BankAccount createAccount(String accountHolder, double initialDeposit) {
        return createAccount(null, accountHolder, initialDeposit, null);
    }

    public BankAccount createAccount(Long customerId, String accountHolder,
                                     double initialDeposit, String password) {
        if (accountHolder == null || accountHolder.trim().isEmpty()) {
            throw new IllegalArgumentException("Account holder name cannot be empty.");
        }
        if (!Double.isFinite(initialDeposit) || initialDeposit < 0) {
            throw new IllegalArgumentException("Initial deposit must be a valid non-negative amount.");
        }

        String trimmedName = accountHolder.trim();
        String passwordHash = (password != null && !password.isEmpty())
                ? SecurityUtil.hashSecret(password)
                : null;

        if (!useDatabase) {
            long accountNumber = mem.nextAccountNumber++;
            BankAccount account = new BankAccount(
                    trimmedName, accountNumber, initialDeposit, customerId, passwordHash, null, "ACTIVE");
            mem.accounts.put(accountNumber, account);
            mem.recordTransaction(accountNumber, "ACCOUNT_OPEN", initialDeposit,
                    initialDeposit, "Account opened");
            return account;
        }

        String insertSql = "INSERT INTO accounts (account_holder, balance, customer_id, password_hash, status) "
                + "VALUES (?, ?, ?, ?, 'ACTIVE')";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, trimmedName);
                ps.setDouble(2, initialDeposit);
                if (customerId != null) {
                    ps.setLong(3, customerId);
                } else {
                    ps.setNull(3, Types.BIGINT);
                }
                if (passwordHash != null) {
                    ps.setString(4, passwordHash);
                } else {
                    ps.setNull(4, Types.VARCHAR);
                }
                ps.executeUpdate();

                long accountNumber;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Failed to obtain generated account number.");
                    }
                    accountNumber = keys.getLong(1);
                }

                insertTransaction(conn, accountNumber, "ACCOUNT_OPEN", initialDeposit,
                        initialDeposit, "Account opened");
                conn.commit();
                return new BankAccount(
                        trimmedName, accountNumber, initialDeposit, customerId, passwordHash, null, "ACTIVE");
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error while creating account: " + e.getMessage(), e);
        }
    }

    public OperationResult updateAccount(long accountNumber, String newHolder, String newStatus) {
        if (newHolder == null || newHolder.trim().isEmpty()) {
            return new OperationResult(false, "Account holder name cannot be empty.");
        }
        String status = (newStatus != null && !newStatus.trim().isEmpty())
                ? newStatus.trim().toUpperCase(Locale.ROOT)
                : "ACTIVE";

        if (!useDatabase) {
            BankAccount acc = mem.accounts.get(accountNumber);
            if (acc == null) {
                return new OperationResult(false, "Account not found!");
            }
            acc.setAccountHolder(newHolder.trim());
            acc.setStatus(status);
            return new OperationResult(true, "Account updated successfully!");
        }

        String sql = "UPDATE accounts SET account_holder = ?, status = ? WHERE account_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newHolder.trim());
            ps.setString(2, status);
            ps.setLong(3, accountNumber);
            int rows = ps.executeUpdate();
            return rows > 0
                    ? new OperationResult(true, "Account updated successfully!")
                    : new OperationResult(false, "Account not found!");
        } catch (SQLException e) {
            return new OperationResult(false, "Database error: " + e.getMessage());
        }
    }

    public OperationResult deleteAccount(long accountNumber) {
        if (!useDatabase) {
            BankAccount removed = mem.accounts.remove(accountNumber);
            if (removed == null) {
                return new OperationResult(false, "Account not found!");
            }
            mem.transactions.removeIf(tx -> tx.getAccountNumber() == accountNumber);
            mem.loans.values().removeIf(loan -> loan.getAccountNumber() == accountNumber);
            return new OperationResult(true, "Account deleted successfully!");
        }

        String sql = "DELETE FROM accounts WHERE account_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, accountNumber);
            int rows = ps.executeUpdate();
            return rows > 0
                    ? new OperationResult(true, "Account deleted successfully!")
                    : new OperationResult(false, "Account not found!");
        } catch (SQLException e) {
            return new OperationResult(false, "Database error: " + e.getMessage());
        }
    }

    public BankAccount findAccount(long accountNumber) {
        if (!useDatabase) {
            return mem.accounts.get(accountNumber);
        }

        String sql = "SELECT account_number, account_holder, balance, customer_id, password_hash, pin_hash, status "
                + "FROM accounts WHERE account_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapAccount(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    public List<BankAccount> getAllAccounts() {
        if (!useDatabase) {
            return new ArrayList<>(mem.accounts.values());
        }

        List<BankAccount> accounts = new ArrayList<>();
        String sql = "SELECT account_number, account_holder, balance, customer_id, password_hash, pin_hash, status "
                + "FROM accounts ORDER BY account_number";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                accounts.add(mapAccount(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
        return accounts;
    }

    public List<BankAccount> searchAccounts(String query) {
        List<BankAccount> all = getAllAccounts();
        if (query == null || query.trim().isEmpty()) {
            return all;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<BankAccount> matches = new ArrayList<>();
        for (BankAccount acc : all) {
            String hay = (acc.getAccountNumber() + " " + acc.getAccountHolder() + " " + acc.getStatus())
                    .toLowerCase(Locale.ROOT);
            if (hay.contains(needle)) {
                matches.add(acc);
            }
        }
        return matches;
    }

    // ==================== BANKING OPERATIONS ====================

    public OperationResult deposit(long accountNumber, double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            return new OperationResult(false, "Invalid amount! Please enter an amount greater than 0.");
        }

        if (!useDatabase) {
            BankAccount account = mem.accounts.get(accountNumber);
            if (account == null) {
                return new OperationResult(false, "Account not found!");
            }
            if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
                return new OperationResult(false, "Account is frozen/inactive.");
            }
            account.deposit(amount);
            mem.recordTransaction(accountNumber, "DEPOSIT", amount, account.getBalance(), "Cash deposit");
            return new OperationResult(true, "Deposit successful!");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LockedAccount locked = lockAccount(conn, accountNumber);
                if (locked == null) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Account not found!");
                }
                if (!"ACTIVE".equalsIgnoreCase(locked.status)) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Account is frozen/inactive.");
                }

                double newBalance = locked.balance + amount;
                updateBalance(conn, accountNumber, newBalance);
                insertTransaction(conn, accountNumber, "DEPOSIT", amount, newBalance, "Cash deposit");
                conn.commit();
                return new OperationResult(true, "Deposit successful!");
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw e;
            }
        } catch (SQLException e) {
            return new OperationResult(false, "Database error during deposit: " + e.getMessage());
        }
    }

    public OperationResult withdraw(long accountNumber, double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            return new OperationResult(false, "Insufficient balance or invalid amount!");
        }

        if (!useDatabase) {
            BankAccount account = mem.accounts.get(accountNumber);
            if (account == null) {
                return new OperationResult(false, "Account not found!");
            }
            if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
                return new OperationResult(false, "Account is frozen/inactive.");
            }
            if (!account.withdraw(amount)) {
                return new OperationResult(false, "Insufficient balance or invalid amount!");
            }
            mem.recordTransaction(accountNumber, "WITHDRAW", amount, account.getBalance(), "Cash withdrawal");
            return new OperationResult(true, "Withdrawal successful!");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LockedAccount locked = lockAccount(conn, accountNumber);
                if (locked == null) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Account not found!");
                }
                if (!"ACTIVE".equalsIgnoreCase(locked.status)) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Account is frozen/inactive.");
                }
                if (amount > locked.balance) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Insufficient balance or invalid amount!");
                }

                double newBalance = locked.balance - amount;
                updateBalance(conn, accountNumber, newBalance);
                insertTransaction(conn, accountNumber, "WITHDRAW", amount, newBalance, "Cash withdrawal");
                conn.commit();
                return new OperationResult(true, "Withdrawal successful!");
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw e;
            }
        } catch (SQLException e) {
            return new OperationResult(false, "Database error during withdrawal: " + e.getMessage());
        }
    }

    public OperationResult transfer(long fromAccountNumber, long toAccountNumber, double amount) {
        if (fromAccountNumber == toAccountNumber) {
            return new OperationResult(false, "Cannot transfer to the same account!");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            return new OperationResult(false, "Invalid transfer amount!");
        }

        if (!useDatabase) {
            BankAccount fromAccount = mem.accounts.get(fromAccountNumber);
            if (fromAccount == null) {
                return new OperationResult(false, "Source account not found!");
            }
            BankAccount toAccount = mem.accounts.get(toAccountNumber);
            if (toAccount == null) {
                return new OperationResult(false, "Destination account not found!");
            }
            if (!"ACTIVE".equalsIgnoreCase(fromAccount.getStatus())
                    || !"ACTIVE".equalsIgnoreCase(toAccount.getStatus())) {
                return new OperationResult(false, "Both accounts must be ACTIVE for transfer.");
            }
            if (!fromAccount.withdraw(amount)) {
                return new OperationResult(false, "Insufficient balance for transfer!");
            }
            toAccount.deposit(amount);
            mem.recordTransaction(fromAccountNumber, "TRANSFER_OUT", amount,
                    fromAccount.getBalance(), "Transferred to " + toAccountNumber);
            mem.recordTransaction(toAccountNumber, "TRANSFER_IN", amount,
                    toAccount.getBalance(), "Received from " + fromAccountNumber);
            return new OperationResult(true, "Transfer successful!");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                long firstLock = Math.min(fromAccountNumber, toAccountNumber);
                long secondLock = Math.max(fromAccountNumber, toAccountNumber);
                LockedAccount first = lockAccount(conn, firstLock);
                LockedAccount second = lockAccount(conn, secondLock);

                LockedAccount from = (fromAccountNumber == firstLock) ? first : second;
                LockedAccount to = (toAccountNumber == firstLock) ? first : second;

                if (from == null) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Source account not found!");
                }
                if (to == null) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Destination account not found!");
                }
                if (!"ACTIVE".equalsIgnoreCase(from.status) || !"ACTIVE".equalsIgnoreCase(to.status)) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Both accounts must be ACTIVE for transfer.");
                }
                if (amount > from.balance) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Insufficient balance for transfer!");
                }

                double fromNewBalance = from.balance - amount;
                double toNewBalance = to.balance + amount;
                updateBalance(conn, fromAccountNumber, fromNewBalance);
                updateBalance(conn, toAccountNumber, toNewBalance);
                insertTransaction(conn, fromAccountNumber, "TRANSFER_OUT", amount, fromNewBalance,
                        "Transferred to " + toAccountNumber);
                insertTransaction(conn, toAccountNumber, "TRANSFER_IN", amount, toNewBalance,
                        "Received from " + fromAccountNumber);
                conn.commit();
                return new OperationResult(true, "Transfer successful!");
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw e;
            }
        } catch (SQLException e) {
            return new OperationResult(false, "Database error during transfer: " + e.getMessage());
        }
    }

    // ==================== ATM MODULE ====================

    public OperationResult generatePin(long accountNumber) {
        BankAccount account = findAccount(accountNumber);
        if (account == null) {
            return new OperationResult(false, "Account not found!");
        }
        String pin = SecurityUtil.generateFourDigitPin();
        String pinHash = SecurityUtil.hashSecret(pin);
        OperationResult saved = savePinHash(accountNumber, account, pinHash);
        return saved.isSuccess()
                ? new OperationResult(true, "New ATM PIN generated: " + pin)
                : saved;
    }

    public OperationResult changePin(long accountNumber, String currentPin, String newPin) {
        if (!SecurityUtil.isValidPin(newPin)) {
            return new OperationResult(false, "New PIN must be exactly 4 digits.");
        }
        BankAccount account = findAccount(accountNumber);
        if (account == null) {
            return new OperationResult(false, "Account not found!");
        }
        if (account.hasPin() && !SecurityUtil.verifySecret(currentPin, account.getPinHash())) {
            return new OperationResult(false, "Current PIN is incorrect!");
        }
        String pinHash = SecurityUtil.hashSecret(newPin);
        OperationResult saved = savePinHash(accountNumber, account, pinHash);
        return saved.isSuccess()
                ? new OperationResult(true, "ATM PIN changed successfully!")
                : saved;
    }

    public boolean verifyPin(long accountNumber, String pin) {
        BankAccount account = findAccount(accountNumber);
        return account != null && account.hasPin() && SecurityUtil.verifySecret(pin, account.getPinHash());
    }

    private OperationResult savePinHash(long accountNumber, BankAccount memAccount, String pinHash) {
        if (!useDatabase) {
            memAccount.setPinHash(pinHash);
            return new OperationResult(true, "OK");
        }
        String sql = "UPDATE accounts SET pin_hash = ? WHERE account_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pinHash);
            ps.setLong(2, accountNumber);
            ps.executeUpdate();
            return new OperationResult(true, "OK");
        } catch (SQLException e) {
            return new OperationResult(false, "Database error: " + e.getMessage());
        }
    }

    // ==================== TRANSACTIONS & MINI STATEMENT ====================

    public List<Transaction> getTransactionHistory(long accountNumber) {
        if (!useDatabase) {
            List<Transaction> result = new ArrayList<>();
            for (Transaction tx : mem.transactions) {
                if (tx.getAccountNumber() == accountNumber) {
                    result.add(tx);
                }
            }
            return result;
        }
        return queryTransactions(
                "SELECT transaction_id, account_number, type, amount, balance_after, description, created_at "
                        + "FROM transactions WHERE account_number = ? ORDER BY transaction_id",
                accountNumber);
    }

    public List<Transaction> getMiniStatement(long accountNumber, int limit) {
        List<Transaction> all = getTransactionHistory(accountNumber);
        int count = Math.max(0, Math.min(limit, all.size()));
        return new ArrayList<>(all.subList(all.size() - count, all.size()));
    }

    public List<Transaction> getAllTransactions() {
        if (!useDatabase) {
            return new ArrayList<>(mem.transactions);
        }
        return queryTransactions(
                "SELECT transaction_id, account_number, type, amount, balance_after, description, created_at "
                        + "FROM transactions ORDER BY transaction_id",
                null);
    }

    // ==================== LOANS MODULE ====================

    public OperationResult applyLoan(long accountNumber, String loanType, double amount, int tenureMonths) {
        if (loanType == null || loanType.trim().isEmpty()) {
            return new OperationResult(false, "Loan type is required.");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            return new OperationResult(false, "Loan amount must be greater than 0.");
        }
        if (tenureMonths <= 0 || tenureMonths > 360) {
            return new OperationResult(false, "Tenure must be between 1 and 360 months.");
        }
        BankAccount account = findAccount(accountNumber);
        if (account == null) {
            return new OperationResult(false, "Account not found!");
        }

        double rate = resolveInterestRate(loanType);
        if (!useDatabase) {
            long loanId = mem.nextLoanId++;
            mem.loans.put(loanId, new Loan(
                    loanId, accountNumber, loanType.trim(), amount, tenureMonths, rate, "PENDING"));
            return new OperationResult(true, "Loan application #" + loanId + " submitted (PENDING).");
        }

        String sql = "INSERT INTO loans (account_number, loan_type, amount, tenure_months, interest_rate, status) "
                + "VALUES (?, ?, ?, ?, ?, 'PENDING')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, accountNumber);
            ps.setString(2, loanType.trim());
            ps.setDouble(3, amount);
            ps.setInt(4, tenureMonths);
            ps.setDouble(5, rate);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                long loanId = keys.next() ? keys.getLong(1) : 0L;
                return new OperationResult(true, "Loan application #" + loanId + " submitted (PENDING).");
            }
        } catch (SQLException e) {
            return new OperationResult(false, "Database error: " + e.getMessage());
        }
    }

    public List<Loan> getLoansForAccount(long accountNumber) {
        if (!useDatabase) {
            List<Loan> result = new ArrayList<>();
            for (Loan loan : mem.loans.values()) {
                if (loan.getAccountNumber() == accountNumber) {
                    result.add(loan);
                }
            }
            return result;
        }
        return queryLoans("SELECT * FROM loans WHERE account_number = ? ORDER BY loan_id DESC", accountNumber);
    }

    public List<Loan> getAllLoans() {
        if (!useDatabase) {
            return new ArrayList<>(mem.loans.values());
        }
        return queryLoans("SELECT * FROM loans ORDER BY loan_id DESC", null);
    }

    public OperationResult updateLoanStatus(long loanId, String newStatus) {
        String normalized = newStatus == null ? "" : newStatus.trim().toUpperCase(Locale.ROOT);
        if (!"APPROVED".equals(normalized) && !"REJECTED".equals(normalized)) {
            return new OperationResult(false, "Status must be APPROVED or REJECTED.");
        }

        if (!useDatabase) {
            Loan loan = mem.loans.get(loanId);
            if (loan == null) {
                return new OperationResult(false, "Loan not found!");
            }
            if (!"PENDING".equalsIgnoreCase(loan.getStatus())) {
                return new OperationResult(false, "Loan is already " + loan.getStatus() + ".");
            }
            loan.setStatus(normalized);
            if ("APPROVED".equals(normalized)) {
                BankAccount acc = mem.accounts.get(loan.getAccountNumber());
                if (acc != null) {
                    acc.deposit(loan.getAmount());
                    mem.recordTransaction(acc.getAccountNumber(), "DEPOSIT", loan.getAmount(),
                            acc.getBalance(), "Loan #" + loanId + " disbursed");
                }
            }
            return new OperationResult(true, "Loan #" + loanId + " marked " + normalized + ".");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Loan loan = null;
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM loans WHERE loan_id = ? FOR UPDATE")) {
                    ps.setLong(1, loanId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            loan = mapLoan(rs);
                        }
                    }
                }
                if (loan == null) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Loan not found!");
                }
                if (!"PENDING".equalsIgnoreCase(loan.getStatus())) {
                    rollbackQuietly(conn);
                    return new OperationResult(false, "Loan is already " + loan.getStatus() + ".");
                }
                try (PreparedStatement upd = conn.prepareStatement("UPDATE loans SET status = ? WHERE loan_id = ?")) {
                    upd.setString(1, normalized);
                    upd.setLong(2, loanId);
                    upd.executeUpdate();
                }
                if ("APPROVED".equals(normalized)) {
                    LockedAccount acc = lockAccount(conn, loan.getAccountNumber());
                    if (acc != null) {
                        double newBal = acc.balance + loan.getAmount();
                        updateBalance(conn, loan.getAccountNumber(), newBal);
                        insertTransaction(conn, loan.getAccountNumber(), "DEPOSIT", loan.getAmount(),
                                newBal, "Loan #" + loanId + " disbursed");
                    }
                }
                conn.commit();
                return new OperationResult(true, "Loan #" + loanId + " marked " + normalized + ".");
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw e;
            }
        } catch (SQLException e) {
            return new OperationResult(false, "Database error: " + e.getMessage());
        }
    }

    // ==================== REPORTS MODULE ====================

    public ReportSummary getDailyReport(LocalDate date) {
        List<Transaction> filtered = new ArrayList<>();
        for (Transaction tx : getAllTransactions()) {
            if (tx.getTimestamp().toLocalDate().equals(date)) {
                filtered.add(tx);
            }
        }
        return buildReportSummary("Daily Report — " + date, filtered);
    }

    public ReportSummary getMonthlyReport(YearMonth month) {
        List<Transaction> filtered = new ArrayList<>();
        for (Transaction tx : getAllTransactions()) {
            if (YearMonth.from(tx.getTimestamp()).equals(month)) {
                filtered.add(tx);
            }
        }
        return buildReportSummary("Monthly Report — " + month, filtered);
    }

    private ReportSummary buildReportSummary(String label, List<Transaction> txs) {
        double deposits = 0.0;
        double withdrawals = 0.0;
        double transfers = 0.0;
        for (Transaction tx : txs) {
            String type = tx.getType();
            if ("DEPOSIT".equals(type) || "ACCOUNT_OPEN".equals(type)) {
                deposits += tx.getAmount();
            } else if ("WITHDRAW".equals(type)) {
                withdrawals += tx.getAmount();
            } else if ("TRANSFER_OUT".equals(type) || "TRANSFER_IN".equals(type)) {
                transfers += tx.getAmount();
            }
        }
        return new ReportSummary(label, txs.size(), deposits, withdrawals, transfers, txs);
    }

    // ==================== HELPERS ====================

    private double resolveInterestRate(String loanType) {
        String lower = loanType.toLowerCase(Locale.ROOT);
        if (lower.contains("home")) {
            return 8.5;
        }
        if (lower.contains("education")) {
            return 7.5;
        }
        if (lower.contains("auto") || lower.contains("car")) {
            return 9.2;
        }
        return 11.5;
    }

    private Customer mapCustomer(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new Customer(
                rs.getLong("customer_id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("address"),
                ts != null ? ts.toLocalDateTime() : LocalDateTime.now());
    }

    private BankAccount mapAccount(ResultSet rs) throws SQLException {
        long custObj = rs.getLong("customer_id");
        Long customerId = rs.wasNull() ? null : custObj;
        return new BankAccount(
                rs.getString("account_holder"),
                rs.getLong("account_number"),
                rs.getDouble("balance"),
                customerId,
                rs.getString("password_hash"),
                rs.getString("pin_hash"),
                rs.getString("status"));
    }

    private Loan mapLoan(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("applied_at");
        return new Loan(
                rs.getLong("loan_id"),
                rs.getLong("account_number"),
                rs.getString("loan_type"),
                rs.getDouble("amount"),
                rs.getInt("tenure_months"),
                rs.getDouble("interest_rate"),
                rs.getString("status"),
                ts != null ? ts.toLocalDateTime() : LocalDateTime.now());
    }

    private List<Transaction> queryTransactions(String sql, Long accountFilter) {
        List<Transaction> result = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (accountFilter != null) {
                ps.setLong(1, accountFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("created_at");
                    LocalDateTime timestamp = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
                    result.add(new Transaction(
                            rs.getLong("transaction_id"),
                            rs.getLong("account_number"),
                            rs.getString("type"),
                            rs.getDouble("amount"),
                            rs.getDouble("balance_after"),
                            rs.getString("description"),
                            timestamp));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
        return result;
    }

    private List<Loan> queryLoans(String sql, Long accountFilter) {
        List<Loan> result = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (accountFilter != null) {
                ps.setLong(1, accountFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapLoan(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
        return result;
    }

    private LockedAccount lockAccount(Connection conn, long accountNumber) throws SQLException {
        String sql = "SELECT balance, status FROM accounts WHERE account_number = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new LockedAccount(rs.getDouble("balance"), rs.getString("status")) : null;
            }
        }
    }

    private void updateBalance(Connection conn, long accountNumber, double newBalance) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE account_number = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, newBalance);
            ps.setLong(2, accountNumber);
            ps.executeUpdate();
        }
    }

    private void insertTransaction(Connection conn, long accountNumber, String type, double amount,
                                   double balanceAfter, String description) throws SQLException {
        String sql = "INSERT INTO transactions (account_number, type, amount, balance_after, description) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, accountNumber);
            ps.setString(2, type);
            ps.setDouble(3, amount);
            ps.setDouble(4, balanceAfter);
            ps.setString(5, description);
            ps.executeUpdate();
        }
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // Best-effort rollback before closing connection.
        }
    }

    private static final class LockedAccount {
        final double balance;
        final String status;

        LockedAccount(double balance, String status) {
            this.balance = balance;
            this.status = status;
        }
    }
}

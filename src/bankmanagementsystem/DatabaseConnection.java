package bankmanagementsystem;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Provides JDBC connections and initializes the MySQL database schema.
 */
public final class DatabaseConnection {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/bank_management_system?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final String PROPERTIES_FILE = "db.properties";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        Properties props = loadProperties();
        String url = resolveSetting(props, "db.url", "DB_URL", DEFAULT_URL);
        String user = resolveSetting(props, "db.user", "DB_USER", DEFAULT_USER);
        String password = resolveSetting(props, "db.password", "DB_PASSWORD", DEFAULT_PASSWORD);
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Ensures customers, accounts, transactions, and loans tables exist in MySQL.
     */
    public static void initializeSchema() throws SQLException {
        String createCustomersTable =
                "CREATE TABLE IF NOT EXISTS customers ("
                        + "customer_id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                        + "full_name VARCHAR(100) NOT NULL, "
                        + "email VARCHAR(120) NOT NULL, "
                        + "phone VARCHAR(30) NOT NULL, "
                        + "address VARCHAR(255) NOT NULL, "
                        + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
                        + ")";

        String createAccountsTable =
                "CREATE TABLE IF NOT EXISTS accounts ("
                        + "account_number BIGINT AUTO_INCREMENT PRIMARY KEY, "
                        + "account_holder VARCHAR(100) NOT NULL, "
                        + "balance DECIMAL(15, 2) NOT NULL DEFAULT 0.00, "
                        + "customer_id BIGINT NULL, "
                        + "password_hash VARCHAR(255) NULL, "
                        + "pin_hash VARCHAR(255) NULL, "
                        + "status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', "
                        + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "CONSTRAINT fk_accounts_customer FOREIGN KEY (customer_id) "
                        + "REFERENCES customers(customer_id) ON DELETE SET NULL"
                        + ") AUTO_INCREMENT = 21000000000001";

        String createTransactionsTable =
                "CREATE TABLE IF NOT EXISTS transactions ("
                        + "transaction_id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                        + "account_number BIGINT NOT NULL, "
                        + "type VARCHAR(20) NOT NULL, "
                        + "amount DECIMAL(15, 2) NOT NULL, "
                        + "balance_after DECIMAL(15, 2) NOT NULL, "
                        + "description VARCHAR(255) NOT NULL, "
                        + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "CONSTRAINT fk_transactions_account FOREIGN KEY (account_number) "
                        + "REFERENCES accounts(account_number) ON DELETE CASCADE"
                        + ")";

        String createLoansTable =
                "CREATE TABLE IF NOT EXISTS loans ("
                        + "loan_id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                        + "account_number BIGINT NOT NULL, "
                        + "loan_type VARCHAR(50) NOT NULL, "
                        + "amount DECIMAL(15, 2) NOT NULL, "
                        + "tenure_months INT NOT NULL, "
                        + "interest_rate DECIMAL(5, 2) NOT NULL, "
                        + "status VARCHAR(20) NOT NULL DEFAULT 'PENDING', "
                        + "applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "CONSTRAINT fk_loans_account FOREIGN KEY (account_number) "
                        + "REFERENCES accounts(account_number) ON DELETE CASCADE"
                        + ")";

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(createCustomersTable);
            stmt.execute(createAccountsTable);
            stmt.execute("ALTER TABLE accounts AUTO_INCREMENT = 21000000000001");
            ensureColumn(conn, "accounts", "customer_id", "BIGINT NULL");
            ensureColumn(conn, "accounts", "password_hash", "VARCHAR(255) NULL");
            ensureColumn(conn, "accounts", "pin_hash", "VARCHAR(255) NULL");
            ensureColumn(conn, "accounts", "status", "VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'");
            stmt.execute(createTransactionsTable);
            stmt.execute(createLoansTable);
        }
    }

    private static void ensureColumn(Connection conn, String table, String column, String definition)
            throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) == 0) {
                    try (Statement alter = conn.createStatement()) {
                        alter.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
                    }
                }
            }
        }
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(PROPERTIES_FILE)) {
            props.load(fis);
        } catch (IOException ignored) {
            // Fall back to environment variables or defaults when db.properties is absent.
        }
        return props;
    }

    private static String resolveSetting(Properties props, String propKey, String envKey, String fallback) {
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isEmpty()) {
            return envValue;
        }
        String propValue = props.getProperty(propKey);
        if (propValue != null && !propValue.trim().isEmpty()) {
            return propValue.trim();
        }
        return fallback;
    }
}

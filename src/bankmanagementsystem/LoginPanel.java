package bankmanagementsystem;

import bankmanagementsystem.UiStyle.RoundedButton;
import bankmanagementsystem.UiStyle.RoundedPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Modern split-panel login supporting Customer verification, Admin login, and Customer/Account registration.
 */
public class LoginPanel extends JPanel {
    private static final String MODE_CUSTOMER = "CUSTOMER";
    private static final String MODE_ADMIN = "ADMIN";

    private final BankService bankService;
    private final Consumer<BankAccount> onCustomerLogin;
    private final Runnable onAdminLogin;

    private final CardLayout formCardsLayout = new CardLayout();
    private final JPanel formCards = new JPanel(formCardsLayout);
    private RoundedButton customerTabBtn;
    private RoundedButton adminTabBtn;

    private final JTextField accountNumberField = new JTextField(20);
    private final JPasswordField accountPasswordField = new JPasswordField(20);
    private final JTextField adminUserField = new JTextField(20);
    private final JPasswordField adminPasswordField = new JPasswordField(20);

    public LoginPanel(BankService bankService,
                      Consumer<BankAccount> onCustomerLogin,
                      Runnable onAdminLogin) {
        this.bankService = bankService;
        this.onCustomerLogin = onCustomerLogin;
        this.onAdminLogin = onAdminLogin;

        setLayout(new GridBagLayout());
        setBackground(UiStyle.BG_CANVAS);

        RoundedPanel container = new RoundedPanel(20, Color.WHITE, UiStyle.BORDER_LIGHT);
        container.setLayout(new BorderLayout());
        container.setPreferredSize(new Dimension(860, 520));

        container.add(createBrandPanel(), BorderLayout.WEST);
        container.add(createRightPanel(), BorderLayout.CENTER);
        add(container);
    }

    private JPanel createBrandPanel() {
        JPanel brandPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                        0, 0, UiStyle.SIDEBAR_TOP,
                        0, getHeight(), UiStyle.SIDEBAR_BOTTOM);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());

                g2.setColor(new Color(255, 255, 255, 16));
                g2.fillOval(-60, getHeight() - 160, 240, 240);
                g2.fillOval(getWidth() - 110, -50, 180, 180);
                g2.dispose();
            }
        };
        brandPanel.setPreferredSize(new Dimension(320, 520));
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(BorderFactory.createEmptyBorder(40, 32, 34, 32));

        JLabel logo = new JLabel("DS Bank");
        logo.setFont(new Font("SansSerif", Font.BOLD, 26));
        logo.setForeground(Color.WHITE);

        JLabel tag = new JLabel("<html>Complete Banking &<br>Admin Suite</html>");
        tag.setFont(new Font("SansSerif", Font.BOLD, 19));
        tag.setForeground(new Color(224, 234, 255));

        JLabel desc = new JLabel("<html>Manage customers, accounts, ATM PINs, loans, mini statements, daily & monthly reports with password security.</html>");
        desc.setFont(UiStyle.FONT_BODY);
        desc.setForeground(new Color(185, 202, 238));

        String modeText = bankService.isUsingDatabase()
                ? "● Connected to MySQL"
                : "● In-Memory Demo Mode";
        JLabel modeBadge = new JLabel(modeText);
        modeBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        modeBadge.setForeground(bankService.isUsingDatabase()
                ? new Color(134, 239, 172)
                : new Color(253, 224, 71));

        brandPanel.add(logo);
        brandPanel.add(Box.createVerticalStrut(28));
        brandPanel.add(tag);
        brandPanel.add(Box.createVerticalStrut(12));
        brandPanel.add(desc);
        brandPanel.add(Box.createVerticalGlue());
        brandPanel.add(modeBadge);
        return brandPanel;
    }

    private JPanel createRightPanel() {
        JPanel right = new JPanel(new BorderLayout(0, 14));
        right.setOpaque(false);
        right.setBorder(BorderFactory.createEmptyBorder(30, 38, 28, 38));

        // Top mode toggle
        JPanel toggleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toggleRow.setOpaque(false);
        customerTabBtn = new RoundedButton("Customer Login",
                UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 8);
        customerTabBtn.setPreferredSize(new Dimension(145, 34));
        customerTabBtn.addActionListener(e -> switchAuthMode(MODE_CUSTOMER));

        adminTabBtn = new RoundedButton("Admin Login",
                UiStyle.BG_CANVAS, UiStyle.ACCENT_SOFT_BLUE, UiStyle.TEXT_PRIMARY, UiStyle.BORDER_LIGHT, 8);
        adminTabBtn.setPreferredSize(new Dimension(126, 34));
        adminTabBtn.addActionListener(e -> switchAuthMode(MODE_ADMIN));

        toggleRow.add(customerTabBtn);
        toggleRow.add(adminTabBtn);

        formCards.setOpaque(false);
        formCards.add(createCustomerLoginForm(), MODE_CUSTOMER);
        formCards.add(createAdminLoginForm(), MODE_ADMIN);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);

        JPanel secondaryRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        secondaryRow.setOpaque(false);

        RoundedButton createBtn = new RoundedButton(
                "+ Register & Open Account",
                UiStyle.ACCENT_SOFT_BLUE, new Color(224, 234, 255),
                UiStyle.ACCENT_BLUE, null, 10);
        createBtn.setPreferredSize(new Dimension(210, 36));
        createBtn.addActionListener(e -> handleCreateCustomerAccount());

        RoundedButton directoryBtn = new RoundedButton(
                "All Accounts",
                Color.WHITE, UiStyle.BG_CANVAS,
                UiStyle.TEXT_PRIMARY, UiStyle.BORDER_LIGHT, 10);
        directoryBtn.setPreferredSize(new Dimension(120, 36));
        directoryBtn.addActionListener(e -> showAccountsDirectory());

        secondaryRow.add(createBtn);
        secondaryRow.add(directoryBtn);

        JLabel demoHint = new JLabel(bankService.isUsingDatabase()
                ? "Admin default user: " + bankService.getAdminUsernameHint()
                : "Demo: 21000000000001 / pass123  |  Admin: admin / admin123");
        demoHint.setFont(UiStyle.FONT_SMALL);
        demoHint.setForeground(UiStyle.TEXT_MUTED);

        footer.add(secondaryRow, BorderLayout.NORTH);
        footer.add(demoHint, BorderLayout.SOUTH);

        right.add(toggleRow, BorderLayout.NORTH);
        right.add(formCards, BorderLayout.CENTER);
        right.add(footer, BorderLayout.SOUTH);
        return right;
    }

    private JPanel createCustomerLoginForm() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel heading = new JLabel("Customer Sign In");
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));
        heading.setForeground(UiStyle.TEXT_PRIMARY);
        gbc.gridy = 0;
        gbc.insets = new Insets(4, 0, 14, 0);
        panel.add(heading, gbc);

        JLabel accLabel = new JLabel("14-Digit Account Number");
        accLabel.setFont(UiStyle.FONT_SUBHEAD);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 6, 0);
        panel.add(accLabel, gbc);

        styleInput(accountNumberField);
        accountNumberField.setFont(new Font("Monospaced", Font.PLAIN, 14));
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 14, 0);
        panel.add(accountNumberField, gbc);

        JLabel passLabel = new JLabel("Account Password");
        passLabel.setFont(UiStyle.FONT_SUBHEAD);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 6, 0);
        panel.add(passLabel, gbc);

        styleInput(accountPasswordField);
        accountPasswordField.addActionListener(e -> handleCustomerLogin());
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 18, 0);
        panel.add(accountPasswordField, gbc);

        RoundedButton loginBtn = new RoundedButton(
                "Verify & Sign In",
                UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 10);
        loginBtn.setPreferredSize(new Dimension(0, 42));
        loginBtn.addActionListener(e -> handleCustomerLogin());
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 0, 0);
        panel.add(loginBtn, gbc);

        return panel;
    }

    private JPanel createAdminLoginForm() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel heading = new JLabel("Administrator Login");
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));
        heading.setForeground(UiStyle.TEXT_PRIMARY);
        gbc.gridy = 0;
        gbc.insets = new Insets(4, 0, 14, 0);
        panel.add(heading, gbc);

        JLabel userLabel = new JLabel("Admin Username");
        userLabel.setFont(UiStyle.FONT_SUBHEAD);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 6, 0);
        panel.add(userLabel, gbc);

        styleInput(adminUserField);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 14, 0);
        panel.add(adminUserField, gbc);

        JLabel passLabel = new JLabel("Admin Password");
        passLabel.setFont(UiStyle.FONT_SUBHEAD);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 6, 0);
        panel.add(passLabel, gbc);

        styleInput(adminPasswordField);
        adminPasswordField.addActionListener(e -> handleAdminLogin());
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 18, 0);
        panel.add(adminPasswordField, gbc);

        RoundedButton loginBtn = new RoundedButton(
                "Sign In as Admin",
                UiStyle.SIDEBAR_TOP, UiStyle.SIDEBAR_BOTTOM, Color.WHITE, null, 10);
        loginBtn.setPreferredSize(new Dimension(0, 42));
        loginBtn.addActionListener(e -> handleAdminLogin());
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 0, 0);
        panel.add(loginBtn, gbc);

        return panel;
    }

    private void styleInput(JTextField field) {
        field.setFont(UiStyle.FONT_BODY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
    }

    private void switchAuthMode(String mode) {
        formCardsLayout.show(formCards, mode);
        boolean isCustomer = MODE_CUSTOMER.equals(mode);
        customerTabBtn.setColors(
                isCustomer ? UiStyle.ACCENT_BLUE : UiStyle.BG_CANVAS,
                isCustomer ? UiStyle.ACCENT_BLUE_DARK : UiStyle.ACCENT_SOFT_BLUE,
                isCustomer ? Color.WHITE : UiStyle.TEXT_PRIMARY,
                isCustomer ? null : UiStyle.BORDER_LIGHT);
        adminTabBtn.setColors(
                !isCustomer ? UiStyle.SIDEBAR_TOP : UiStyle.BG_CANVAS,
                !isCustomer ? UiStyle.SIDEBAR_BOTTOM : UiStyle.ACCENT_SOFT_BLUE,
                !isCustomer ? Color.WHITE : UiStyle.TEXT_PRIMARY,
                !isCustomer ? null : UiStyle.BORDER_LIGHT);
    }

    public void resetForm() {
        accountNumberField.setText("");
        accountPasswordField.setText("");
        adminUserField.setText("");
        adminPasswordField.setText("");
        switchAuthMode(MODE_CUSTOMER);
        accountNumberField.requestFocusInWindow();
    }

    private void handleCustomerLogin() {
        String raw = accountNumberField.getText().replaceAll("\\s+", "");
        if (raw.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your account number.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long accountNumber;
        try {
            accountNumber = Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Account number must be numeric.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String password = new String(accountPasswordField.getPassword());
        try {
            OperationResult verified = bankService.verifyAccountLogin(accountNumber, password);
            if (!verified.isSuccess()) {
                JOptionPane.showMessageDialog(this, verified.getMessage(),
                        "Authentication Failed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            BankAccount account = bankService.findAccount(accountNumber);
            onCustomerLogin.accept(account);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleAdminLogin() {
        String user = adminUserField.getText().trim();
        String pass = new String(adminPasswordField.getPassword());
        if (bankService.authenticateAdmin(user, pass)) {
            onAdminLogin.run();
        } else {
            JOptionPane.showMessageDialog(this, "Invalid admin credentials.",
                    "Admin Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleCreateCustomerAccount() {
        JTextField nameField = new JTextField(18);
        JTextField emailField = new JTextField(18);
        JTextField phoneField = new JTextField(18);
        JTextField addressField = new JTextField(18);
        JTextField depositField = new JTextField("1000", 18);
        JPasswordField passwordField = new JPasswordField(18);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addDialogField(panel, gbc, 0, "Full Name:", nameField);
        addDialogField(panel, gbc, 1, "Email:", emailField);
        addDialogField(panel, gbc, 2, "Phone:", phoneField);
        addDialogField(panel, gbc, 3, "Address:", addressField);
        addDialogField(panel, gbc, 4, "Initial Deposit (₹):", depositField);
        addDialogField(panel, gbc, 5, "Account Password (min 4 chars):", passwordField);

        int option = JOptionPane.showConfirmDialog(
                this, panel, "Customer Registration & Account Opening",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String password = new String(passwordField.getPassword());
        if (password.length() < 4) {
            JOptionPane.showMessageDialog(this, "Password must be at least 4 characters.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double initialDeposit;
        try {
            initialDeposit = Double.parseDouble(depositField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric deposit amount.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            Customer customer = bankService.registerCustomer(
                    nameField.getText(), emailField.getText(), phoneField.getText(), addressField.getText());
            BankAccount created = bankService.createAccount(
                    customer.getCustomerId(), customer.getFullName(), initialDeposit, password);
            JOptionPane.showMessageDialog(
                    this,
                    String.format("Registration complete!%nCustomer ID: %d%nAccount Number: %s%nBalance: %s",
                            customer.getCustomerId(),
                            UiStyle.formatAccountNumber(created.getAccountNumber()),
                            UiStyle.formatCurrency(created.getBalance())),
                    "Account Created",
                    JOptionPane.INFORMATION_MESSAGE);
            onCustomerLogin.accept(created);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addDialogField(JPanel panel, GridBagConstraints gbc, int row, String label, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void showAccountsDirectory() {
        try {
            List<BankAccount> accounts = bankService.getAllAccounts();
            if (accounts.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No accounts found.",
                        "All Accounts", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            DefaultTableModel model = new DefaultTableModel(
                    new Object[]{"Account Number", "Account Holder", "Status", "Balance"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            for (BankAccount acc : accounts) {
                model.addRow(new Object[]{
                        acc.getAccountNumber(),
                        acc.getAccountHolder(),
                        acc.getStatus(),
                        UiStyle.formatCurrency(acc.getBalance())
                });
            }

            JTable table = new JTable(model);
            table.setRowHeight(26);
            JScrollPane scrollPane = new JScrollPane(table);
            scrollPane.setPreferredSize(new Dimension(520, 220));
            JOptionPane.showMessageDialog(this, scrollPane, "All Accounts", JOptionPane.PLAIN_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

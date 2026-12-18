package bankmanagementsystem;

import bankmanagementsystem.UiStyle.RoundedButton;
import bankmanagementsystem.UiStyle.RoundedPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Houses ATM (PIN generation & change), Security (Password), Loans, and Mini Statement screens.
 */
public class ServicesPanel extends JPanel {
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BankService bankService;
    private final Runnable onDataChanged;

    private long activeAccountNumber;
    private boolean adminMode;

    private final JLabel pinStatusLabel = new JLabel();
    private final JTextField atmAccField = new JTextField(16);
    private final JTextArea miniStatementArea = new JTextArea();

    private final DefaultTableModel loansModel;
    private final JTable loansTable;
    private final JPanel adminLoanActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

    public ServicesPanel(BankService bankService, Runnable onDataChanged) {
        this.bankService = bankService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout());
        setOpaque(false);

        loansModel = new DefaultTableModel(
                new Object[]{"Loan ID", "Account #", "Type", "Amount", "Tenure (Mo)", "Rate %", "Status", "Applied"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        loansTable = new JTable(loansModel);
        loansTable.setRowHeight(30);
        loansTable.setFont(UiStyle.FONT_BODY);
        loansTable.setShowVerticalLines(false);
        loansTable.getTableHeader().setBackground(new Color(248, 250, 252));
        loansTable.getTableHeader().setFont(UiStyle.FONT_SUBHEAD);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiStyle.FONT_SUBHEAD);
        tabs.addTab("ATM & Security (PIN / Password)", createAtmSecurityTab());
        tabs.addTab("Mini Statement", createMiniStatementTab());
        tabs.addTab("Loans (Apply & Status)", createLoansTab());
        add(tabs, BorderLayout.CENTER);
    }

    public void setContext(long accountNumber, boolean adminMode) {
        this.activeAccountNumber = accountNumber;
        this.adminMode = adminMode;
        this.atmAccField.setText(String.valueOf(accountNumber));
        this.adminLoanActions.setVisible(adminMode);
        refreshData();
    }

    public void refreshData() {
        BankAccount account = bankService.findAccount(activeAccountNumber);
        if (account != null) {
            pinStatusLabel.setText("Account " + UiStyle.formatAccountNumber(account.getAccountNumber())
                    + "  |  ATM PIN: " + (account.hasPin() ? "Configured" : "Not Set")
                    + "  |  Password: " + (account.hasPassword() ? "Configured" : "Not Set"));
            refreshMiniStatement(account);
        } else {
            pinStatusLabel.setText("Select an account number below.");
            miniStatementArea.setText("No active account selected.");
        }
        refreshLoansTable();
    }

    private JPanel createAtmSecurityTab() {
        JPanel grid = new JPanel(new GridLayout(1, 2, 16, 0));
        grid.setOpaque(false);

        // Left: ATM PIN Generation & Change
        RoundedPanel atmCard = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        atmCard.setLayout(new GridBagLayout());
        atmCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel atmTitle = new JLabel("ATM PIN Services");
        atmTitle.setFont(UiStyle.FONT_HEADING);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        atmCard.add(atmTitle, gbc);

        pinStatusLabel.setFont(UiStyle.FONT_SMALL);
        pinStatusLabel.setForeground(UiStyle.TEXT_MUTED);
        gbc.gridy = 1;
        atmCard.add(pinStatusLabel, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 2;
        atmCard.add(new JLabel("Account #:"), gbc);
        gbc.gridx = 1;
        atmAccField.setFont(new Font("Monospaced", Font.PLAIN, 13));
        atmCard.add(atmAccField, gbc);

        RoundedButton genPinBtn = new RoundedButton("Generate New 4-Digit PIN",
                UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 8);
        genPinBtn.setPreferredSize(new Dimension(0, 36));
        genPinBtn.addActionListener(e -> handleGeneratePin());
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        atmCard.add(genPinBtn, gbc);

        JPasswordField oldPinField = new JPasswordField(12);
        JPasswordField newPinField = new JPasswordField(12);
        gbc.gridwidth = 1;
        gbc.gridy = 4;
        atmCard.add(new JLabel("Current PIN (if set):"), gbc);
        gbc.gridx = 1;
        atmCard.add(oldPinField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 5;
        atmCard.add(new JLabel("New 4-Digit PIN:"), gbc);
        gbc.gridx = 1;
        atmCard.add(newPinField, gbc);

        RoundedButton changePinBtn = new RoundedButton("Change ATM PIN",
                UiStyle.ACCENT_SOFT_BLUE, new Color(224, 234, 255), UiStyle.ACCENT_BLUE, null, 8);
        changePinBtn.setPreferredSize(new Dimension(0, 36));
        changePinBtn.addActionListener(e -> handleChangePin(oldPinField, newPinField));
        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        atmCard.add(changePinBtn, gbc);

        // Right: Account Password Security
        RoundedPanel secCard = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        secCard.setLayout(new GridBagLayout());
        secCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        GridBagConstraints sg = new GridBagConstraints();
        sg.insets = new Insets(6, 4, 6, 4);
        sg.fill = GridBagConstraints.HORIZONTAL;
        sg.weightx = 1.0;

        JLabel secTitle = new JLabel("Account Password Security");
        secTitle.setFont(UiStyle.FONT_HEADING);
        sg.gridx = 0;
        sg.gridy = 0;
        sg.gridwidth = 2;
        secCard.add(secTitle, sg);

        JPasswordField curPassField = new JPasswordField(16);
        JPasswordField newPassField = new JPasswordField(16);
        JPasswordField verifyPinField = new JPasswordField(10);

        sg.gridwidth = 1;
        sg.gridy = 1;
        secCard.add(new JLabel("Current Password:"), sg);
        sg.gridx = 1;
        secCard.add(curPassField, sg);

        sg.gridx = 0;
        sg.gridy = 2;
        secCard.add(new JLabel("New Password:"), sg);
        sg.gridx = 1;
        secCard.add(newPassField, sg);

        RoundedButton updatePassBtn = new RoundedButton("Update Account Password",
                UiStyle.SIDEBAR_TOP, UiStyle.SIDEBAR_BOTTOM, Color.WHITE, null, 8);
        updatePassBtn.setPreferredSize(new Dimension(0, 36));
        updatePassBtn.addActionListener(e -> handleChangePassword(curPassField, newPassField));
        sg.gridx = 0;
        sg.gridy = 3;
        sg.gridwidth = 2;
        secCard.add(updatePassBtn, sg);

        sg.gridwidth = 1;
        sg.gridy = 4;
        secCard.add(new JLabel("Verify ATM PIN:"), sg);
        sg.gridx = 1;
        secCard.add(verifyPinField, sg);

        RoundedButton verifyBtn = new RoundedButton("Test PIN Verification",
                Color.WHITE, UiStyle.BG_CANVAS, UiStyle.TEXT_PRIMARY, UiStyle.BORDER_LIGHT, 8);
        verifyBtn.setPreferredSize(new Dimension(0, 36));
        verifyBtn.addActionListener(e -> {
            Long targetAcc = parseAccountNumberField();
            if (targetAcc == null) {
                return;
            }
            boolean valid = bankService.verifyPin(targetAcc, new String(verifyPinField.getPassword()));
            JOptionPane.showMessageDialog(this,
                    valid ? "PIN verified successfully!" : "Invalid PIN or PIN not set.",
                    "PIN Verification",
                    valid ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
            verifyPinField.setText("");
        });
        sg.gridx = 0;
        sg.gridy = 5;
        sg.gridwidth = 2;
        secCard.add(verifyBtn, sg);

        grid.add(atmCard);
        grid.add(secCard);
        return grid;
    }

    private JPanel createMiniStatementTab() {
        RoundedPanel card = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Mini Statement (Latest 5 Transactions)");
        title.setFont(UiStyle.FONT_HEADING);
        RoundedButton refreshBtn = new RoundedButton("Refresh Statement",
                UiStyle.ACCENT_SOFT_BLUE, new Color(224, 234, 255), UiStyle.ACCENT_BLUE, null, 8);
        refreshBtn.setPreferredSize(new Dimension(150, 32));
        refreshBtn.addActionListener(e -> refreshData());
        top.add(title, BorderLayout.WEST);
        top.add(refreshBtn, BorderLayout.EAST);

        miniStatementArea.setEditable(false);
        miniStatementArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        miniStatementArea.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        miniStatementArea.setBackground(new Color(248, 250, 252));

        card.add(top, BorderLayout.NORTH);
        card.add(new JScrollPane(miniStatementArea), BorderLayout.CENTER);
        return card;
    }

    private JPanel createLoansTab() {
        RoundedPanel card = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);

        JPanel applyForm = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        applyForm.setOpaque(false);
        JComboBox<String> loanTypeCombo = new JComboBox<>(
                new String[]{"Personal Loan", "Home Loan", "Education Loan", "Auto Loan"});
        JTextField amountField = new JTextField("10000", 8);
        JTextField tenureField = new JTextField("12", 4);

        RoundedButton applyBtn = new RoundedButton("Apply Loan",
                UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 8);
        applyBtn.setPreferredSize(new Dimension(108, 32));
        applyBtn.addActionListener(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText().trim());
                int tenure = Integer.parseInt(tenureField.getText().trim());
                Long target = parseAccountNumberField();
                if (target == null) {
                    return;
                }
                OperationResult res = bankService.applyLoan(
                        target, String.valueOf(loanTypeCombo.getSelectedItem()), amount, tenure);
                JOptionPane.showMessageDialog(this, res.getMessage());
                refreshLoansTable();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Enter valid numeric loan amount and tenure.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        applyForm.add(new JLabel("Type:"));
        applyForm.add(loanTypeCombo);
        applyForm.add(new JLabel("Amount (₹):"));
        applyForm.add(amountField);
        applyForm.add(new JLabel("Months:"));
        applyForm.add(tenureField);
        applyForm.add(applyBtn);

        adminLoanActions.setOpaque(false);
        RoundedButton approveBtn = new RoundedButton("Approve",
                UiStyle.GREEN_BG, new Color(187, 247, 208), UiStyle.GREEN_TEXT, null, 8);
        approveBtn.setPreferredSize(new Dimension(92, 32));
        approveBtn.addActionListener(e -> handleLoanDecision("APPROVED"));

        RoundedButton rejectBtn = new RoundedButton("Reject",
                UiStyle.RED_BG, new Color(254, 202, 202), UiStyle.RED_TEXT, null, 8);
        rejectBtn.setPreferredSize(new Dimension(86, 32));
        rejectBtn.addActionListener(e -> handleLoanDecision("REJECTED"));
        adminLoanActions.add(approveBtn);
        adminLoanActions.add(rejectBtn);
        adminLoanActions.setVisible(adminMode);

        top.add(applyForm, BorderLayout.WEST);
        top.add(adminLoanActions, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(loansTable);
        scroll.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private Long parseAccountNumberField() {
        try {
            return Long.parseLong(atmAccField.getText().replaceAll("\\s+", ""));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid 14-digit account number.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void handleGeneratePin() {
        Long acc = parseAccountNumberField();
        if (acc == null) {
            return;
        }
        OperationResult res = bankService.generatePin(acc);
        JOptionPane.showMessageDialog(this, res.getMessage(),
                res.isSuccess() ? "ATM PIN Generated" : "Error",
                res.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        refreshData();
        onDataChanged.run();
    }

    private void handleChangePin(JPasswordField oldPin, JPasswordField newPin) {
        Long acc = parseAccountNumberField();
        if (acc == null) {
            return;
        }
        OperationResult res = bankService.changePin(
                acc, new String(oldPin.getPassword()), new String(newPin.getPassword()));
        JOptionPane.showMessageDialog(this, res.getMessage(),
                res.isSuccess() ? "PIN Changed" : "Error",
                res.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        if (res.isSuccess()) {
            oldPin.setText("");
            newPin.setText("");
            refreshData();
        }
    }

    private void handleChangePassword(JPasswordField curPass, JPasswordField newPass) {
        Long acc = parseAccountNumberField();
        if (acc == null) {
            return;
        }
        OperationResult res = bankService.changePassword(
                acc, new String(curPass.getPassword()), new String(newPass.getPassword()));
        JOptionPane.showMessageDialog(this, res.getMessage(),
                res.isSuccess() ? "Password Updated" : "Error",
                res.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        if (res.isSuccess()) {
            curPass.setText("");
            newPass.setText("");
            refreshData();
        }
    }

    private void handleLoanDecision(String status) {
        int row = loansTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a loan row first.",
                    "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long loanId = Long.parseLong(String.valueOf(loansModel.getValueAt(row, 0)));
        OperationResult res = bankService.updateLoanStatus(loanId, status);
        JOptionPane.showMessageDialog(this, res.getMessage());
        if (res.isSuccess()) {
            refreshData();
            onDataChanged.run();
        }
    }

    private void refreshMiniStatement(BankAccount account) {
        List<Transaction> mini = bankService.getMiniStatement(account.getAccountNumber(), 5);
        StringBuilder sb = new StringBuilder();
        sb.append("=============================================================\n");
        sb.append("                 DS BANK - MINI STATEMENT                    \n");
        sb.append("=============================================================\n");
        sb.append("Account Holder : ").append(account.getAccountHolder()).append('\n');
        sb.append("Account Number : ").append(UiStyle.formatAccountNumber(account.getAccountNumber())).append('\n');
        sb.append("Current Balance: ").append(UiStyle.formatCurrency(account.getBalance())).append('\n');
        sb.append("-------------------------------------------------------------\n");
        if (mini.isEmpty()) {
            sb.append("No recent transactions.\n");
        } else {
            for (Transaction tx : mini) {
                sb.append(tx).append('\n');
            }
        }
        sb.append("=============================================================\n");
        miniStatementArea.setText(sb.toString());
    }

    private void refreshLoansTable() {
        List<Loan> loans = adminMode
                ? bankService.getAllLoans()
                : bankService.getLoansForAccount(activeAccountNumber);
        loansModel.setRowCount(0);
        for (Loan loan : loans) {
            loansModel.addRow(new Object[]{
                    loan.getLoanId(),
                    loan.getAccountNumber(),
                    loan.getLoanType(),
                    UiStyle.formatCurrency(loan.getAmount()),
                    loan.getTenureMonths(),
                    String.format("%.2f%%", loan.getInterestRate()),
                    loan.getStatus(),
                    loan.getAppliedAt().format(FORMATTER)
            });
        }
    }
}

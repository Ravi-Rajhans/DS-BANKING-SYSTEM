package bankmanagementsystem;

import bankmanagementsystem.UiStyle.RoundedButton;
import bankmanagementsystem.UiStyle.RoundedPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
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
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Covers Account CRUD/Search and Customer Registration & Management.
 */
public class AccountManagePanel extends JPanel {
    private final BankService bankService;
    private final Runnable onDataChanged;

    private final JTextField searchField = new JTextField(20);
    private final DefaultTableModel accountsModel;
    private final JTable accountsTable;

    private final DefaultTableModel customersModel;
    private final JTable customersTable;

    public AccountManagePanel(BankService bankService, Runnable onDataChanged) {
        this.bankService = bankService;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout());
        setOpaque(false);

        accountsModel = new DefaultTableModel(
                new Object[]{"Account Number", "Holder Name", "Customer ID", "Balance", "Status", "PIN"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        accountsTable = styleTable(new JTable(accountsModel));

        customersModel = new DefaultTableModel(
                new Object[]{"Customer ID", "Full Name", "Email", "Phone", "Address"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        customersTable = styleTable(new JTable(customersModel));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiStyle.FONT_SUBHEAD);
        tabs.addTab("Accounts (Create / Update / Delete / Search)", createAccountsTab());
        tabs.addTab("Customers (Registration & Details)", createCustomersTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JTable styleTable(JTable table) {
        table.setRowHeight(32);
        table.setFont(UiStyle.FONT_BODY);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(241, 245, 249));
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.getTableHeader().setFont(UiStyle.FONT_SUBHEAD);
        return table;
    }

    private JPanel createAccountsTab() {
        RoundedPanel card = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel topBar = new JPanel(new BorderLayout(10, 0));
        topBar.setOpaque(false);

        JPanel searchGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchGroup.setOpaque(false);
        searchField.setFont(UiStyle.FONT_BODY);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshAccountsTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshAccountsTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshAccountsTable();
            }
        });
        searchGroup.add(new JLabel("Search Accounts:"));
        searchGroup.add(searchField);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        RoundedButton createBtn = new RoundedButton("+ Create",
                UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 8);
        createBtn.setPreferredSize(new Dimension(100, 34));
        createBtn.addActionListener(e -> createAccountDialog());

        RoundedButton updateBtn = new RoundedButton("Update",
                UiStyle.ACCENT_SOFT_BLUE, new Color(224, 234, 255), UiStyle.ACCENT_BLUE, null, 8);
        updateBtn.setPreferredSize(new Dimension(92, 34));
        updateBtn.addActionListener(e -> updateSelectedAccount());

        RoundedButton deleteBtn = new RoundedButton("Delete",
                UiStyle.RED_BG, new Color(254, 202, 202), UiStyle.RED_TEXT, null, 8);
        deleteBtn.setPreferredSize(new Dimension(92, 34));
        deleteBtn.addActionListener(e -> deleteSelectedAccount());

        actions.add(createBtn);
        actions.add(updateBtn);
        actions.add(deleteBtn);

        topBar.add(searchGroup, BorderLayout.WEST);
        topBar.add(actions, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(accountsTable);
        scroll.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(topBar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel createCustomersTab() {
        RoundedPanel card = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        JLabel title = new JLabel("Registered Customers");
        title.setFont(UiStyle.FONT_HEADING);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        RoundedButton registerBtn = new RoundedButton("+ Register Customer",
                UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 8);
        registerBtn.setPreferredSize(new Dimension(168, 34));
        registerBtn.addActionListener(e -> registerOrEditCustomer(null));

        RoundedButton editBtn = new RoundedButton("Edit Selected",
                UiStyle.ACCENT_SOFT_BLUE, new Color(224, 234, 255), UiStyle.ACCENT_BLUE, null, 8);
        editBtn.setPreferredSize(new Dimension(126, 34));
        editBtn.addActionListener(e -> editSelectedCustomer());

        actions.add(registerBtn);
        actions.add(editBtn);

        topBar.add(title, BorderLayout.WEST);
        topBar.add(actions, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(customersTable);
        scroll.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(topBar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    public void refreshData() {
        refreshAccountsTable();
        refreshCustomersTable();
    }

    private void refreshAccountsTable() {
        try {
            List<BankAccount> accounts = bankService.searchAccounts(searchField.getText());
            accountsModel.setRowCount(0);
            for (BankAccount acc : accounts) {
                accountsModel.addRow(new Object[]{
                        acc.getAccountNumber(),
                        acc.getAccountHolder(),
                        acc.getCustomerId() != null ? acc.getCustomerId() : "-",
                        UiStyle.formatCurrency(acc.getBalance()),
                        acc.getStatus(),
                        acc.hasPin() ? "Set" : "Not Set"
                });
            }
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refreshCustomersTable() {
        try {
            List<Customer> customers = bankService.getAllCustomers();
            customersModel.setRowCount(0);
            for (Customer c : customers) {
                customersModel.addRow(new Object[]{
                        c.getCustomerId(), c.getFullName(), c.getEmail(), c.getPhone(), c.getAddress()
                });
            }
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void createAccountDialog() {
        JTextField holderField = new JTextField(18);
        JTextField depositField = new JTextField("1000", 18);
        JPasswordField passField = new JPasswordField(18);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("Holder Name:"), gbc);
        gbc.gridx = 1;
        form.add(holderField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel("Initial Deposit (₹):"), gbc);
        gbc.gridx = 1;
        form.add(depositField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel("Account Password:"), gbc);
        gbc.gridx = 1;
        form.add(passField, gbc);

        if (JOptionPane.showConfirmDialog(this, form, "Create Account",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            double deposit = Double.parseDouble(depositField.getText().trim());
            BankAccount acc = bankService.createAccount(
                    null, holderField.getText(), deposit, new String(passField.getPassword()));
            JOptionPane.showMessageDialog(this,
                    "Created account " + UiStyle.formatAccountNumber(acc.getAccountNumber()),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            refreshData();
            onDataChanged.run();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid deposit amount.", "Error", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateSelectedAccount() {
        int row = accountsTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an account row first.",
                    "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long accNum = Long.parseLong(String.valueOf(accountsModel.getValueAt(row, 0)));
        String currentHolder = String.valueOf(accountsModel.getValueAt(row, 1));
        String currentStatus = String.valueOf(accountsModel.getValueAt(row, 4));

        JTextField holderField = new JTextField(currentHolder, 18);
        JComboBox<String> statusBox = new JComboBox<>(new String[]{"ACTIVE", "FROZEN"});
        statusBox.setSelectedItem(currentStatus);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("Account Holder:"), gbc);
        gbc.gridx = 1;
        form.add(holderField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel("Status:"), gbc);
        gbc.gridx = 1;
        form.add(statusBox, gbc);

        if (JOptionPane.showConfirmDialog(this, form, "Update Account " + accNum,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        OperationResult res = bankService.updateAccount(
                accNum, holderField.getText(), String.valueOf(statusBox.getSelectedItem()));
        JOptionPane.showMessageDialog(this, res.getMessage(),
                res.isSuccess() ? "Updated" : "Error",
                res.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        if (res.isSuccess()) {
            refreshData();
            onDataChanged.run();
        }
    }

    private void deleteSelectedAccount() {
        int row = accountsTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an account row to delete.",
                    "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long accNum = Long.parseLong(String.valueOf(accountsModel.getValueAt(row, 0)));
        if (JOptionPane.showConfirmDialog(this,
                "Delete account " + UiStyle.formatAccountNumber(accNum) + " and its transactions?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        OperationResult res = bankService.deleteAccount(accNum);
        JOptionPane.showMessageDialog(this, res.getMessage());
        if (res.isSuccess()) {
            refreshData();
            onDataChanged.run();
        }
    }

    private void editSelectedCustomer() {
        int row = customersTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a customer row to edit.",
                    "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long id = Long.parseLong(String.valueOf(customersModel.getValueAt(row, 0)));
        Customer existing = bankService.findCustomer(id);
        if (existing != null) {
            registerOrEditCustomer(existing);
        }
    }

    private void registerOrEditCustomer(Customer existing) {
        JTextField nameField = new JTextField(existing != null ? existing.getFullName() : "", 18);
        JTextField emailField = new JTextField(existing != null ? existing.getEmail() : "", 18);
        JTextField phoneField = new JTextField(existing != null ? existing.getPhone() : "", 18);
        JTextField addressField = new JTextField(existing != null ? existing.getAddress() : "", 18);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("Full Name:"), gbc);
        gbc.gridx = 1;
        form.add(nameField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        form.add(emailField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel("Phone:"), gbc);
        gbc.gridx = 1;
        form.add(phoneField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 3;
        form.add(new JLabel("Address:"), gbc);
        gbc.gridx = 1;
        form.add(addressField, gbc);

        String title = existing == null ? "Register Customer" : "Edit Customer #" + existing.getCustomerId();
        if (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            if (existing == null) {
                Customer c = bankService.registerCustomer(
                        nameField.getText(), emailField.getText(), phoneField.getText(), addressField.getText());
                JOptionPane.showMessageDialog(this, "Registered Customer #" + c.getCustomerId());
            } else {
                OperationResult res = bankService.updateCustomer(
                        existing.getCustomerId(), nameField.getText(), emailField.getText(),
                        phoneField.getText(), addressField.getText());
                JOptionPane.showMessageDialog(this, res.getMessage());
            }
            refreshData();
            onDataChanged.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

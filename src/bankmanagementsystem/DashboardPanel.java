package bankmanagementsystem;

import bankmanagementsystem.UiStyle.BankCardPanel;
import bankmanagementsystem.UiStyle.MoneyFlowChartPanel;
import bankmanagementsystem.UiStyle.RoundedButton;
import bankmanagementsystem.UiStyle.RoundedPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Main banking dashboard unifying all 10 modules:
 * Dashboard, Account, Customer, Banking, ATM, Transactions, Loans, Admin, Reports, Security.
 */
public class DashboardPanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");

    private static final String VIEW_DASHBOARD = "DASHBOARD";
    private static final String VIEW_ACCOUNTS = "ACCOUNTS";
    private static final String VIEW_DEPOSIT = "DEPOSIT";
    private static final String VIEW_WITHDRAW = "WITHDRAW";
    private static final String VIEW_TRANSFER = "TRANSFER";
    private static final String VIEW_MANAGE = "MANAGE";
    private static final String VIEW_SERVICES = "SERVICES";
    private static final String VIEW_REPORTS = "REPORTS";

    private final BankService bankService;
    private final Runnable onLogout;

    private boolean adminSession = false;
    private BankAccount loggedInAccount;
    private long inspectedAccountNumber;
    private List<Transaction> inspectedTransactions = new ArrayList<>();

    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(contentLayout);
    private final Map<String, RoundedButton> navButtons = new LinkedHashMap<>();

    // Top bar & sidebar footer
    private final JLabel greetingLabel = new JLabel("Hello");
    private final JLabel modeBadgeLabel = new JLabel();
    private final JLabel sidebarUserName = new JLabel();
    private final JLabel sidebarUserAcc = new JLabel();
    private final JTextField globalSearchField = new JTextField(16);

    // Dashboard KPIs & widgets
    private final JLabel kpiAccountsValue = new JLabel("0");
    private final JLabel kpiBalanceValue = new JLabel("₹0.00");
    private final JLabel kpiTransactionsValue = new JLabel("0");
    private final MoneyFlowChartPanel moneyFlowChart = new MoneyFlowChartPanel();
    private final BankCardPanel walletCard = new BankCardPanel();
    private final JPanel recentActivityList = new JPanel();

    // Accounts & Activity widgets
    private final JPanel accountListContainer = new JPanel();
    private final JLabel inspectedHolderLabel = new JLabel();
    private final JLabel inspectedMetaLabel = new JLabel();
    private final JLabel inspectedBalanceLabel = new JLabel();
    private final JTextField tableSearchField = new JTextField(14);
    private final JComboBox<String> typeFilterCombo = new JComboBox<>(
            new String[]{"All Types", "ACCOUNT_OPEN", "DEPOSIT", "WITHDRAW", "TRANSFER_IN", "TRANSFER_OUT"});
    private final DefaultTableModel historyTableModel;

    // Module sub-panels
    private final AccountManagePanel accountManagePanel;
    private final ServicesPanel servicesPanel;
    private final ReportsPanel reportsPanel;
    private final List<BankCardPanel> previewCards = new ArrayList<>();

    public DashboardPanel(BankService bankService, Runnable onLogout) {
        this.bankService = bankService;
        this.onLogout = onLogout;

        setLayout(new BorderLayout());
        setBackground(UiStyle.BG_CANVAS);

        historyTableModel = new DefaultTableModel(
                new Object[]{"TIMESTAMP", "TXN ID", "DESCRIPTION", "AMOUNT", "TYPE", "BALANCE AFTER"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        this.accountManagePanel = new AccountManagePanel(bankService, this::refreshAllData);
        this.servicesPanel = new ServicesPanel(bankService, this::refreshAllData);
        this.reportsPanel = new ReportsPanel(bankService);

        add(createSidebar(), BorderLayout.WEST);

        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(UiStyle.BG_CANVAS);
        mainArea.add(createTopBar(), BorderLayout.NORTH);

        contentCards.setOpaque(false);
        contentCards.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));
        contentCards.add(createDashboardView(), VIEW_DASHBOARD);
        contentCards.add(createAccountsView(), VIEW_ACCOUNTS);
        contentCards.add(createOperationView(
                "Deposit Money", "Add funds to the active account.", "Deposit Funds",
                amount -> bankService.deposit(getActiveAccountNumber(), amount)), VIEW_DEPOSIT);
        contentCards.add(createOperationView(
                "Withdraw Money", "Withdraw funds from available balance.", "Withdraw Funds",
                amount -> bankService.withdraw(getActiveAccountNumber(), amount)), VIEW_WITHDRAW);
        contentCards.add(createTransferView(), VIEW_TRANSFER);
        contentCards.add(accountManagePanel, VIEW_MANAGE);
        contentCards.add(servicesPanel, VIEW_SERVICES);
        contentCards.add(reportsPanel, VIEW_REPORTS);

        mainArea.add(contentCards, BorderLayout.CENTER);
        add(mainArea, BorderLayout.CENTER);

        switchView(VIEW_DASHBOARD);
    }

    public void loadAccount(BankAccount account) {
        this.adminSession = false;
        this.loggedInAccount = account;
        this.inspectedAccountNumber = account.getAccountNumber();
        resetFiltersAndShowDashboard();
    }

    public void loadAdmin() {
        this.adminSession = true;
        this.loggedInAccount = null;
        List<BankAccount> accounts = bankService.getAllAccounts();
        this.inspectedAccountNumber = accounts.isEmpty() ? 0L : accounts.get(0).getAccountNumber();
        resetFiltersAndShowDashboard();
    }

    private void resetFiltersAndShowDashboard() {
        globalSearchField.setText("");
        tableSearchField.setText("");
        typeFilterCombo.setSelectedIndex(0);
        switchView(VIEW_DASHBOARD);
        refreshAllData();
    }

    private long getActiveAccountNumber() {
        return (!adminSession && loggedInAccount != null)
                ? loggedInAccount.getAccountNumber()
                : inspectedAccountNumber;
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                GradientPaint gp = new GradientPaint(
                        0, 0, UiStyle.SIDEBAR_TOP,
                        0, getHeight(), UiStyle.SIDEBAR_BOTTOM);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        sidebar.setPreferredSize(new Dimension(232, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 16, 18, 16));

        JPanel topBrand = new JPanel();
        topBrand.setOpaque(false);
        topBrand.setLayout(new BoxLayout(topBrand, BoxLayout.Y_AXIS));
        JLabel brand = new JLabel("DS Bank");
        brand.setFont(new Font("SansSerif", Font.BOLD, 21));
        brand.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Banking & Admin Suite");
        sub.setFont(UiStyle.FONT_SMALL);
        sub.setForeground(new Color(176, 194, 232));
        topBrand.add(brand);
        topBrand.add(Box.createVerticalStrut(3));
        topBrand.add(sub);
        topBrand.add(Box.createVerticalStrut(20));

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        addNavItem(navList, VIEW_DASHBOARD, "Dashboard");
        addNavItem(navList, VIEW_ACCOUNTS, "Accounts & History");
        addNavItem(navList, VIEW_DEPOSIT, "Deposit Money");
        addNavItem(navList, VIEW_WITHDRAW, "Withdraw Money");
        addNavItem(navList, VIEW_TRANSFER, "Transfer Money");
        addNavItem(navList, VIEW_MANAGE, "Manage & Customers");
        addNavItem(navList, VIEW_SERVICES, "ATM, Loans & Mini");
        addNavItem(navList, VIEW_REPORTS, "Reports");

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setOpaque(false);
        topSection.add(topBrand, BorderLayout.NORTH);
        topSection.add(navList, BorderLayout.CENTER);

        RoundedPanel footerCard = new RoundedPanel(12, new Color(255, 255, 255, 22), null);
        footerCard.setLayout(new BorderLayout(0, 8));
        footerCard.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        sidebarUserName.setFont(UiStyle.FONT_SUBHEAD);
        sidebarUserName.setForeground(Color.WHITE);
        sidebarUserAcc.setFont(new Font("Monospaced", Font.PLAIN, 11));
        sidebarUserAcc.setForeground(new Color(196, 212, 245));
        userText.add(sidebarUserName);
        userText.add(Box.createVerticalStrut(2));
        userText.add(sidebarUserAcc);

        RoundedButton logoutBtn = new RoundedButton(
                "Logout",
                new Color(255, 255, 255, 28), new Color(255, 255, 255, 50),
                Color.WHITE, null, 8);
        logoutBtn.setPreferredSize(new Dimension(0, 32));
        logoutBtn.addActionListener(e -> onLogout.run());

        footerCard.add(userText, BorderLayout.CENTER);
        footerCard.add(logoutBtn, BorderLayout.SOUTH);

        sidebar.add(topSection, BorderLayout.NORTH);
        sidebar.add(footerCard, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavItem(JPanel container, String key, String label) {
        RoundedButton btn = new RoundedButton(
                label, new Color(0, 0, 0, 0), UiStyle.SIDEBAR_HOVER, UiStyle.SIDEBAR_TEXT, null, 10);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> switchView(key));
        navButtons.put(key, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(4));
    }

    private void switchView(String viewKey) {
        contentLayout.show(contentCards, viewKey);
        for (Map.Entry<String, RoundedButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(viewKey);
            entry.getValue().setColors(
                    active ? UiStyle.SIDEBAR_ACTIVE : new Color(0, 0, 0, 0),
                    UiStyle.SIDEBAR_HOVER,
                    active ? Color.WHITE : UiStyle.SIDEBAR_TEXT,
                    null);
        }
        if (VIEW_MANAGE.equals(viewKey)) {
            accountManagePanel.refreshData();
        } else if (VIEW_SERVICES.equals(viewKey)) {
            servicesPanel.setContext(getActiveAccountNumber(), adminSession);
        } else if (VIEW_REPORTS.equals(viewKey)) {
            reportsPanel.generateReport();
        }
    }

    private JPanel createTopBar() {
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiStyle.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(14, 22, 14, 22)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        greetingLabel.setFont(UiStyle.FONT_TITLE);
        greetingLabel.setForeground(UiStyle.TEXT_PRIMARY);

        modeBadgeLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        modeBadgeLabel.setOpaque(true);
        modeBadgeLabel.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        if (bankService.isUsingDatabase()) {
            modeBadgeLabel.setText("MySQL");
            modeBadgeLabel.setBackground(UiStyle.GREEN_BG);
            modeBadgeLabel.setForeground(UiStyle.GREEN_TEXT);
        } else {
            modeBadgeLabel.setText("In-Memory Demo");
            modeBadgeLabel.setBackground(UiStyle.BLUE_BG);
            modeBadgeLabel.setForeground(UiStyle.BLUE_TEXT);
        }

        left.add(greetingLabel);
        left.add(modeBadgeLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        globalSearchField.setFont(UiStyle.FONT_BODY);
        globalSearchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        globalSearchField.addActionListener(e -> {
            tableSearchField.setText(globalSearchField.getText());
            switchView(VIEW_ACCOUNTS);
            applyTransactionFilters();
        });

        RoundedButton manageBtn = new RoundedButton(
                "Manage Customers",
                UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 8);
        manageBtn.setPreferredSize(new Dimension(150, 34));
        manageBtn.addActionListener(e -> switchView(VIEW_MANAGE));

        RoundedButton refreshBtn = new RoundedButton(
                "Refresh",
                Color.WHITE, UiStyle.BG_CANVAS, UiStyle.TEXT_PRIMARY, UiStyle.BORDER_LIGHT, 8);
        refreshBtn.setPreferredSize(new Dimension(86, 34));
        refreshBtn.addActionListener(e -> refreshAllData());

        right.add(new JLabel("Search:"));
        right.add(globalSearchField);
        right.add(manageBtn);
        right.add(refreshBtn);

        topBar.add(left, BorderLayout.WEST);
        topBar.add(right, BorderLayout.EAST);
        return topBar;
    }

    private JPanel createDashboardView() {
        JPanel dashboard = new JPanel(new BorderLayout(18, 0));
        dashboard.setOpaque(false);

        JPanel leftCol = new JPanel(new BorderLayout(0, 16));
        leftCol.setOpaque(false);

        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 14, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(createKpiCard("Total Accounts", kpiAccountsValue, UiStyle.ACCENT_BLUE));
        kpiRow.add(createKpiCard("Balance", kpiBalanceValue, UiStyle.GREEN_TEXT));
        kpiRow.add(createKpiCard("Total Transactions", kpiTransactionsValue, UiStyle.SIDEBAR_TOP));

        RoundedPanel chartCard = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        chartCard.setLayout(new BorderLayout(0, 10));
        chartCard.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JPanel chartHeader = new JPanel(new BorderLayout());
        chartHeader.setOpaque(false);
        JLabel chartTitle = new JLabel("Money Flow");
        chartTitle.setFont(UiStyle.FONT_HEADING);
        chartTitle.setForeground(UiStyle.TEXT_PRIMARY);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        legend.setOpaque(false);
        JLabel balLegend = new JLabel("● Balance");
        balLegend.setFont(UiStyle.FONT_SMALL);
        balLegend.setForeground(UiStyle.SIDEBAR_TOP);
        JLabel amtLegend = new JLabel("● Tx Amount");
        amtLegend.setFont(UiStyle.FONT_SMALL);
        amtLegend.setForeground(new Color(120, 152, 232));
        legend.add(balLegend);
        legend.add(amtLegend);

        chartHeader.add(chartTitle, BorderLayout.WEST);
        chartHeader.add(legend, BorderLayout.EAST);

        chartCard.add(chartHeader, BorderLayout.NORTH);
        chartCard.add(moneyFlowChart, BorderLayout.CENTER);

        leftCol.add(kpiRow, BorderLayout.NORTH);
        leftCol.add(chartCard, BorderLayout.CENTER);

        RoundedPanel rightCol = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        rightCol.setPreferredSize(new Dimension(326, 0));
        rightCol.setLayout(new BorderLayout(0, 14));
        rightCol.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel walletTop = new JPanel(new BorderLayout(0, 12));
        walletTop.setOpaque(false);

        JLabel walletLabel = new JLabel("Wallet");
        walletLabel.setFont(UiStyle.FONT_HEADING);
        walletLabel.setForeground(UiStyle.TEXT_PRIMARY);

        JPanel quickRow = new JPanel(new GridLayout(1, 4, 8, 0));
        quickRow.setOpaque(false);
        quickRow.add(createQuickActionBtn("Deposit", () -> switchView(VIEW_DEPOSIT)));
        quickRow.add(createQuickActionBtn("Withdraw", () -> switchView(VIEW_WITHDRAW)));
        quickRow.add(createQuickActionBtn("Transfer", () -> switchView(VIEW_TRANSFER)));
        quickRow.add(createQuickActionBtn("ATM / PIN", () -> switchView(VIEW_SERVICES)));

        walletTop.add(walletLabel, BorderLayout.NORTH);
        walletTop.add(walletCard, BorderLayout.CENTER);
        walletTop.add(quickRow, BorderLayout.SOUTH);

        JPanel recentSection = new JPanel(new BorderLayout(0, 8));
        recentSection.setOpaque(false);
        JPanel recentHeader = new JPanel(new BorderLayout());
        recentHeader.setOpaque(false);
        JLabel recentTitle = new JLabel("Recent Activity");
        recentTitle.setFont(UiStyle.FONT_HEADING);
        recentTitle.setForeground(UiStyle.TEXT_PRIMARY);

        RoundedButton viewAllBtn = new RoundedButton(
                "View all", new Color(0, 0, 0, 0), UiStyle.ACCENT_SOFT_BLUE, UiStyle.ACCENT_BLUE, null, 8);
        viewAllBtn.setFont(UiStyle.FONT_SMALL);
        viewAllBtn.addActionListener(e -> switchView(VIEW_ACCOUNTS));

        recentHeader.add(recentTitle, BorderLayout.WEST);
        recentHeader.add(viewAllBtn, BorderLayout.EAST);

        recentActivityList.setOpaque(false);
        recentActivityList.setLayout(new BoxLayout(recentActivityList, BoxLayout.Y_AXIS));

        JScrollPane recentScroll = new JScrollPane(recentActivityList);
        recentScroll.setBorder(BorderFactory.createEmptyBorder());
        recentScroll.setOpaque(false);
        recentScroll.getViewport().setOpaque(false);

        recentSection.add(recentHeader, BorderLayout.NORTH);
        recentSection.add(recentScroll, BorderLayout.CENTER);

        rightCol.add(walletTop, BorderLayout.NORTH);
        rightCol.add(recentSection, BorderLayout.CENTER);

        dashboard.add(leftCol, BorderLayout.CENTER);
        dashboard.add(rightCol, BorderLayout.EAST);
        return dashboard;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, Color accentColor) {
        RoundedPanel card = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(UiStyle.FONT_BODY);
        titleLbl.setForeground(UiStyle.TEXT_MUTED);

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 21));
        valueLabel.setForeground(accentColor);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private RoundedButton createQuickActionBtn(String label, Runnable action) {
        RoundedButton btn = new RoundedButton(
                label, UiStyle.BG_CANVAS, UiStyle.ACCENT_SOFT_BLUE,
                UiStyle.TEXT_PRIMARY, UiStyle.BORDER_LIGHT, 10);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setPreferredSize(new Dimension(0, 36));
        btn.addActionListener(e -> action.run());
        return btn;
    }

    private JPanel createAccountsView() {
        JPanel split = new JPanel(new BorderLayout(16, 0));
        split.setOpaque(false);

        RoundedPanel leftAccounts = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        leftAccounts.setPreferredSize(new Dimension(265, 0));
        leftAccounts.setLayout(new BorderLayout(0, 12));
        leftAccounts.setBorder(BorderFactory.createEmptyBorder(16, 14, 16, 14));

        JPanel accHeader = new JPanel(new BorderLayout(0, 4));
        accHeader.setOpaque(false);
        JLabel allAccTitle = new JLabel("All Accounts");
        allAccTitle.setFont(UiStyle.FONT_HEADING);
        allAccTitle.setForeground(UiStyle.TEXT_PRIMARY);
        JLabel allAccSub = new JLabel("Select an account to inspect");
        allAccSub.setFont(UiStyle.FONT_SMALL);
        allAccSub.setForeground(UiStyle.TEXT_MUTED);
        accHeader.add(allAccTitle, BorderLayout.NORTH);
        accHeader.add(allAccSub, BorderLayout.SOUTH);

        accountListContainer.setOpaque(false);
        accountListContainer.setLayout(new BoxLayout(accountListContainer, BoxLayout.Y_AXIS));
        JScrollPane listScroll = new JScrollPane(accountListContainer);
        listScroll.setBorder(BorderFactory.createEmptyBorder());
        listScroll.getViewport().setOpaque(false);
        listScroll.setOpaque(false);

        leftAccounts.add(accHeader, BorderLayout.NORTH);
        leftAccounts.add(listScroll, BorderLayout.CENTER);

        RoundedPanel rightDetails = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        rightDetails.setLayout(new BorderLayout(0, 14));
        rightDetails.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel detailTop = new JPanel(new BorderLayout(12, 0));
        detailTop.setOpaque(false);

        JPanel infoBlock = new JPanel();
        infoBlock.setOpaque(false);
        infoBlock.setLayout(new BoxLayout(infoBlock, BoxLayout.Y_AXIS));
        inspectedHolderLabel.setFont(new Font("SansSerif", Font.BOLD, 19));
        inspectedHolderLabel.setForeground(UiStyle.TEXT_PRIMARY);
        inspectedMetaLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));
        inspectedMetaLabel.setForeground(UiStyle.TEXT_MUTED);
        inspectedBalanceLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        inspectedBalanceLabel.setForeground(UiStyle.GREEN_TEXT);
        infoBlock.add(inspectedHolderLabel);
        infoBlock.add(Box.createVerticalStrut(3));
        infoBlock.add(inspectedMetaLabel);
        infoBlock.add(Box.createVerticalStrut(4));
        infoBlock.add(inspectedBalanceLabel);

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionBtns.setOpaque(false);

        RoundedButton depBtn = new RoundedButton(
                "Deposit", UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 8);
        depBtn.setPreferredSize(new Dimension(88, 34));
        depBtn.addActionListener(e -> quickDepositOrWithdraw(true));

        RoundedButton witBtn = new RoundedButton(
                "Withdraw", UiStyle.ACCENT_SOFT_BLUE, new Color(224, 234, 255), UiStyle.ACCENT_BLUE, null, 8);
        witBtn.setPreferredSize(new Dimension(92, 34));
        witBtn.addActionListener(e -> quickDepositOrWithdraw(false));

        RoundedButton miniBtn = new RoundedButton(
                "Mini Stmt", Color.WHITE, UiStyle.BG_CANVAS, UiStyle.TEXT_PRIMARY, UiStyle.BORDER_LIGHT, 8);
        miniBtn.setPreferredSize(new Dimension(96, 34));
        miniBtn.addActionListener(e -> switchView(VIEW_SERVICES));

        actionBtns.add(depBtn);
        actionBtns.add(witBtn);
        actionBtns.add(miniBtn);

        detailTop.add(infoBlock, BorderLayout.WEST);
        detailTop.add(actionBtns, BorderLayout.EAST);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBar.setOpaque(false);
        tableSearchField.setFont(UiStyle.FONT_BODY);
        tableSearchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        tableSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyTransactionFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyTransactionFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyTransactionFilters();
            }
        });
        typeFilterCombo.addActionListener(e -> applyTransactionFilters());

        filterBar.add(new JLabel("Type:"));
        filterBar.add(typeFilterCombo);
        filterBar.add(new JLabel("Search:"));
        filterBar.add(tableSearchField);

        JPanel topWrapper = new JPanel(new BorderLayout(0, 14));
        topWrapper.setOpaque(false);
        topWrapper.add(detailTop, BorderLayout.NORTH);
        topWrapper.add(filterBar, BorderLayout.SOUTH);

        JTable table = createStyledTransactionTable();
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT));
        tableScroll.getViewport().setBackground(Color.WHITE);

        rightDetails.add(topWrapper, BorderLayout.NORTH);
        rightDetails.add(tableScroll, BorderLayout.CENTER);

        split.add(leftAccounts, BorderLayout.WEST);
        split.add(rightDetails, BorderLayout.CENTER);
        return split;
    }

    private JTable createStyledTransactionTable() {
        JTable table = new JTable(historyTableModel);
        table.setRowHeight(38);
        table.setFont(UiStyle.FONT_BODY);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(241, 245, 249));
        table.setSelectionBackground(UiStyle.ACCENT_SOFT_BLUE);
        table.setSelectionForeground(UiStyle.TEXT_PRIMARY);
        table.setIntercellSpacing(new Dimension(0, 1));

        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(UiStyle.TEXT_MUTED);
        header.setFont(new Font("SansSerif", Font.BOLD, 11));
        header.setPreferredSize(new Dimension(0, 34));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer paddedRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object val, boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(tbl, val, sel, focus, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setForeground(UiStyle.TEXT_PRIMARY);
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, paddedRenderer);

        table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object val, boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(tbl, val, sel, focus, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setFont(new Font("SansSerif", Font.BOLD, 13));
                String text = String.valueOf(val);
                setForeground(text.startsWith("+") ? UiStyle.GREEN_TEXT : UiStyle.RED_TEXT);
                return this;
            }
        });

        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object val, boolean sel, boolean focus, int row, int col) {
                String type = String.valueOf(val);
                JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 7));
                cell.setBackground(sel ? tbl.getSelectionBackground() : Color.WHITE);

                JLabel pill = new JLabel(type);
                pill.setOpaque(true);
                pill.setFont(new Font("SansSerif", Font.BOLD, 11));
                pill.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
                if ("DEPOSIT".equals(type) || "TRANSFER_IN".equals(type)) {
                    pill.setBackground(UiStyle.GREEN_BG);
                    pill.setForeground(UiStyle.GREEN_TEXT);
                } else if ("WITHDRAW".equals(type) || "TRANSFER_OUT".equals(type)) {
                    pill.setBackground(UiStyle.RED_BG);
                    pill.setForeground(UiStyle.RED_TEXT);
                } else {
                    pill.setBackground(UiStyle.BLUE_BG);
                    pill.setForeground(UiStyle.BLUE_TEXT);
                }
                cell.add(pill);
                return cell;
            }
        });

        table.getColumnModel().getColumn(0).setPreferredWidth(135);
        table.getColumnModel().getColumn(1).setPreferredWidth(65);
        table.getColumnModel().getColumn(2).setPreferredWidth(185);
        table.getColumnModel().getColumn(3).setPreferredWidth(105);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);
        table.getColumnModel().getColumn(5).setPreferredWidth(115);
        return table;
    }

    private JPanel createOperationView(String heading, String subtitle, String buttonText,
                                       DoubleFunction<OperationResult> action) {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);

        RoundedPanel card = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));
        card.setPreferredSize(new Dimension(700, 320));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 12, 8, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        BankCardPanel preview = new BankCardPanel();
        previewCards.add(preview);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridheight = 4;
        card.add(preview, gbc);

        gbc.gridheight = 1;
        gbc.gridx = 1;
        gbc.weightx = 1.0;

        JLabel title = new JLabel(heading);
        title.setFont(UiStyle.FONT_TITLE);
        title.setForeground(UiStyle.TEXT_PRIMARY);
        gbc.gridy = 0;
        card.add(title, gbc);

        JLabel sub = new JLabel(subtitle);
        sub.setFont(UiStyle.FONT_BODY);
        sub.setForeground(UiStyle.TEXT_MUTED);
        gbc.gridy = 1;
        card.add(sub, gbc);

        JTextField amountField = new JTextField(16);
        amountField.setFont(new Font("SansSerif", Font.PLAIN, 15));
        amountField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        gbc.gridy = 2;
        card.add(amountField, gbc);

        RoundedButton submitBtn = new RoundedButton(
                buttonText, UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 10);
        submitBtn.setPreferredSize(new Dimension(0, 40));
        gbc.gridy = 3;
        card.add(submitBtn, gbc);

        Runnable submit = () -> {
            Double amount = parsePositiveAmount(amountField.getText());
            if (amount == null) {
                return;
            }
            OperationResult result = action.apply(amount);
            showOperationResult(result);
            if (result.isSuccess()) {
                amountField.setText("");
                refreshAllData();
            }
        };
        submitBtn.addActionListener(e -> submit.run());
        amountField.addActionListener(e -> submit.run());

        wrapper.add(card);
        return wrapper;
    }

    private JPanel createTransferView() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);

        RoundedPanel card = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));
        card.setPreferredSize(new Dimension(720, 360));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 12, 7, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        BankCardPanel preview = new BankCardPanel();
        previewCards.add(preview);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridheight = 6;
        card.add(preview, gbc);

        gbc.gridheight = 1;
        gbc.gridx = 1;
        gbc.weightx = 1.0;

        JLabel title = new JLabel("Transfer Money");
        title.setFont(UiStyle.FONT_TITLE);
        title.setForeground(UiStyle.TEXT_PRIMARY);
        gbc.gridy = 0;
        card.add(title, gbc);

        JLabel destLabel = new JLabel("Destination 14-Digit Account Number");
        destLabel.setFont(UiStyle.FONT_SUBHEAD);
        gbc.gridy = 1;
        card.add(destLabel, gbc);

        JTextField destinationField = new JTextField(18);
        destinationField.setFont(new Font("Monospaced", Font.PLAIN, 14));
        destinationField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        gbc.gridy = 2;
        card.add(destinationField, gbc);

        JLabel amtLabel = new JLabel("Amount (₹)");
        amtLabel.setFont(UiStyle.FONT_SUBHEAD);
        gbc.gridy = 3;
        card.add(amtLabel, gbc);

        JTextField amountField = new JTextField(18);
        amountField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        amountField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        gbc.gridy = 4;
        card.add(amountField, gbc);

        RoundedButton transferBtn = new RoundedButton(
                "Send Transfer", UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 10);
        transferBtn.setPreferredSize(new Dimension(0, 40));
        gbc.gridy = 5;
        card.add(transferBtn, gbc);

        Runnable submitTransfer = () -> {
            String rawDest = destinationField.getText().replaceAll("\\s+", "");
            long destAccount;
            try {
                destAccount = Long.parseLong(rawDest);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Please enter a valid destination account number.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Double amount = parsePositiveAmount(amountField.getText());
            if (amount == null) {
                return;
            }
            OperationResult result = bankService.transfer(
                    getActiveAccountNumber(), destAccount, amount);
            showOperationResult(result);
            if (result.isSuccess()) {
                destinationField.setText("");
                amountField.setText("");
                refreshAllData();
            }
        };

        transferBtn.addActionListener(e -> submitTransfer.run());
        amountField.addActionListener(e -> submitTransfer.run());

        wrapper.add(card);
        return wrapper;
    }

    private void quickDepositOrWithdraw(boolean isDeposit) {
        String title = isDeposit ? "Deposit to " + inspectedAccountNumber : "Withdraw from " + inspectedAccountNumber;
        String input = JOptionPane.showInputDialog(this, "Enter amount (₹):", title, JOptionPane.PLAIN_MESSAGE);
        if (input == null) {
            return;
        }
        Double amount = parsePositiveAmount(input);
        if (amount == null) {
            return;
        }
        OperationResult result = isDeposit
                ? bankService.deposit(inspectedAccountNumber, amount)
                : bankService.withdraw(inspectedAccountNumber, amount);
        showOperationResult(result);
        if (result.isSuccess()) {
            refreshAllData();
        }
    }

    private Double parsePositiveAmount(String rawText) {
        try {
            double value = Double.parseDouble(rawText.trim());
            if (!Double.isFinite(value) || value <= 0) {
                JOptionPane.showMessageDialog(this, "Please enter a valid amount greater than 0.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return null;
            }
            return value;
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void showOperationResult(OperationResult result) {
        JOptionPane.showMessageDialog(
                this,
                result.getMessage(),
                result.isSuccess() ? "Success" : "Operation Failed",
                result.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    private void refreshAllData() {
        try {
            List<BankAccount> allAccounts = bankService.getAllAccounts();
            BankAccount activeAcc = null;

            if (!adminSession && loggedInAccount != null) {
                loggedInAccount = bankService.findAccount(loggedInAccount.getAccountNumber());
                if (loggedInAccount == null) {
                    JOptionPane.showMessageDialog(this, "Account no longer exists.",
                            "Account Missing", JOptionPane.ERROR_MESSAGE);
                    onLogout.run();
                    return;
                }
                activeAcc = loggedInAccount;
                greetingLabel.setText("Hello, " + loggedInAccount.getAccountHolder());
                sidebarUserName.setText(loggedInAccount.getAccountHolder());
                sidebarUserAcc.setText(UiStyle.formatAccountNumber(loggedInAccount.getAccountNumber()));
            } else {
                greetingLabel.setText("Admin Console");
                sidebarUserName.setText("Administrator");
                sidebarUserAcc.setText("System Manager");
                if (!allAccounts.isEmpty()) {
                    activeAcc = bankService.findAccount(inspectedAccountNumber);
                    if (activeAcc == null) {
                        activeAcc = allAccounts.get(0);
                        inspectedAccountNumber = activeAcc.getAccountNumber();
                    }
                }
            }

            walletCard.setAccount(activeAcc);
            for (BankCardPanel card : previewCards) {
                card.setAccount(activeAcc);
            }

            List<Transaction> dashboardTx = adminSession
                    ? bankService.getAllTransactions()
                    : (activeAcc != null
                            ? bankService.getTransactionHistory(activeAcc.getAccountNumber())
                            : new ArrayList<>());

            double totalSystemBalance = 0.0;
            for (BankAccount acc : allAccounts) {
                totalSystemBalance += acc.getBalance();
            }

            kpiAccountsValue.setText(String.valueOf(allAccounts.size()));
            kpiBalanceValue.setText(UiStyle.formatCurrency(
                    adminSession ? totalSystemBalance : (activeAcc != null ? activeAcc.getBalance() : 0.0)));
            kpiTransactionsValue.setText(String.valueOf(dashboardTx.size()));

            moneyFlowChart.setTransactions(dashboardTx);
            rebuildRecentActivity(dashboardTx);
            rebuildAccountList(allAccounts);

            BankAccount inspected = bankService.findAccount(inspectedAccountNumber);
            if (inspected == null) {
                inspected = activeAcc;
                inspectedAccountNumber = inspected != null ? inspected.getAccountNumber() : 0L;
            }
            if (inspected != null) {
                inspectedHolderLabel.setText(inspected.getAccountHolder() + " (" + inspected.getStatus() + ")");
                inspectedMetaLabel.setText("Account #: " + UiStyle.formatAccountNumber(inspected.getAccountNumber()));
                inspectedBalanceLabel.setText("Available: " + UiStyle.formatCurrency(inspected.getBalance()));
                inspectedTransactions = bankService.getTransactionHistory(inspected.getAccountNumber());
            } else {
                inspectedHolderLabel.setText("No Accounts");
                inspectedMetaLabel.setText("");
                inspectedBalanceLabel.setText("");
                inspectedTransactions = new ArrayList<>();
            }
            applyTransactionFilters();
            accountManagePanel.refreshData();
            servicesPanel.setContext(getActiveAccountNumber(), adminSession);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void rebuildRecentActivity(List<Transaction> transactions) {
        recentActivityList.removeAll();
        List<Transaction> reversed = new ArrayList<>(transactions);
        Collections.reverse(reversed);
        int limit = Math.min(5, reversed.size());

        if (limit == 0) {
            JLabel empty = new JLabel("No recent activity");
            empty.setFont(UiStyle.FONT_BODY);
            empty.setForeground(UiStyle.TEXT_MUTED);
            recentActivityList.add(empty);
        } else {
            for (int i = 0; i < limit; i++) {
                Transaction tx = reversed.get(i);
                boolean credit = UiStyle.isCreditType(tx.getType());

                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setOpaque(false);
                row.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249)),
                        BorderFactory.createEmptyBorder(8, 2, 8, 2)));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

                JPanel left = new JPanel();
                left.setOpaque(false);
                left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
                JLabel desc = new JLabel(tx.getDescription());
                desc.setFont(UiStyle.FONT_SUBHEAD);
                desc.setForeground(UiStyle.TEXT_PRIMARY);
                JLabel time = new JLabel(tx.getTimestamp().format(DATE_FORMATTER));
                time.setFont(new Font("SansSerif", Font.PLAIN, 11));
                time.setForeground(UiStyle.TEXT_MUTED);
                left.add(desc);
                left.add(time);

                JLabel amt = new JLabel((credit ? "+" : "-") + UiStyle.formatCurrency(tx.getAmount()));
                amt.setFont(UiStyle.FONT_SUBHEAD);
                amt.setForeground(credit ? UiStyle.GREEN_TEXT : UiStyle.RED_TEXT);

                row.add(left, BorderLayout.CENTER);
                row.add(amt, BorderLayout.EAST);
                recentActivityList.add(row);
            }
        }
        recentActivityList.revalidate();
        recentActivityList.repaint();
    }

    private void rebuildAccountList(List<BankAccount> allAccounts) {
        accountListContainer.removeAll();
        for (BankAccount acc : allAccounts) {
            boolean selected = acc.getAccountNumber() == inspectedAccountNumber;
            Color bg = selected ? UiStyle.ACCENT_BLUE : UiStyle.BG_CANVAS;
            Color border = selected ? UiStyle.ACCENT_BLUE : UiStyle.BORDER_LIGHT;
            Color primaryFg = selected ? Color.WHITE : UiStyle.TEXT_PRIMARY;
            Color mutedFg = selected ? new Color(220, 232, 255) : UiStyle.TEXT_MUTED;

            RoundedPanel item = new RoundedPanel(12, bg, border);
            item.setLayout(new BorderLayout(0, 4));
            item.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
            item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel holder = new JLabel(acc.getAccountHolder());
            holder.setFont(UiStyle.FONT_SUBHEAD);
            holder.setForeground(primaryFg);

            JLabel num = new JLabel(UiStyle.formatAccountNumber(acc.getAccountNumber()));
            num.setFont(new Font("Monospaced", Font.PLAIN, 11));
            num.setForeground(mutedFg);

            JLabel bal = new JLabel("Available  " + UiStyle.formatCurrency(acc.getBalance()));
            bal.setFont(UiStyle.FONT_SMALL);
            bal.setForeground(primaryFg);

            item.add(holder, BorderLayout.NORTH);
            item.add(num, BorderLayout.CENTER);
            item.add(bal, BorderLayout.SOUTH);

            item.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    inspectedAccountNumber = acc.getAccountNumber();
                    refreshAllData();
                }
            });

            accountListContainer.add(item);
            accountListContainer.add(Box.createVerticalStrut(8));
        }
        accountListContainer.revalidate();
        accountListContainer.repaint();
    }

    private void applyTransactionFilters() {
        String query = tableSearchField.getText().trim().toLowerCase();
        String selectedType = String.valueOf(typeFilterCombo.getSelectedItem());

        historyTableModel.setRowCount(0);
        List<Transaction> reversed = new ArrayList<>(inspectedTransactions);
        Collections.reverse(reversed);

        for (Transaction tx : reversed) {
            if (!"All Types".equals(selectedType) && !tx.getType().equals(selectedType)) {
                continue;
            }
            if (!query.isEmpty()) {
                String haystack = (tx.getTransactionId() + " " + tx.getType() + " " + tx.getDescription())
                        .toLowerCase();
                if (!haystack.contains(query)) {
                    continue;
                }
            }
            boolean credit = UiStyle.isCreditType(tx.getType());
            historyTableModel.addRow(new Object[]{
                    tx.getTimestamp().format(DATE_FORMATTER),
                    "#" + tx.getTransactionId(),
                    tx.getDescription(),
                    (credit ? "+" : "-") + UiStyle.formatCurrency(tx.getAmount()),
                    tx.getType(),
                    UiStyle.formatCurrency(tx.getBalanceAfter())
            });
        }
    }
}

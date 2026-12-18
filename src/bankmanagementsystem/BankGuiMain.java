package bankmanagementsystem;

import java.awt.CardLayout;
import java.sql.SQLException;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for the Java Swing Bank Management System GUI.
 */
public class BankGuiMain {
    private static final String LOGIN_CARD = "LOGIN";
    private static final String DASHBOARD_CARD = "DASHBOARD";

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing look and feel.
        }

        boolean forceInMemory = args.length > 0 && "--in-memory".equalsIgnoreCase(args[0]);
        BankService bankService = createBankService(forceInMemory);

        SwingUtilities.invokeLater(() -> createAndShowGui(bankService));
    }

    private static BankService createBankService(boolean forceInMemory) {
        if (!forceInMemory) {
            try {
                DatabaseConnection.initializeSchema();
                return new BankService(true);
            } catch (SQLException e) {
                System.out.println("MySQL unavailable (" + e.getMessage()
                        + "). Starting in In-Memory Demo Mode.");
            }
        }
        BankService memoryService = new BankService(false);
        memoryService.seedDemoAccounts();
        return memoryService;
    }

    private static void createAndShowGui(BankService bankService) {
        String title = bankService.isUsingDatabase()
                ? "Bank Management System"
                : "Bank Management System (In-Memory Demo Mode)";

        JFrame frame = new JFrame(title);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1180, 740);
        frame.setMinimumSize(new java.awt.Dimension(980, 640));
        frame.setLocationRelativeTo(null);

        CardLayout cardLayout = new CardLayout();
        JPanel rootPanel = new JPanel(cardLayout);

        DashboardPanel[] dashboardHolder = new DashboardPanel[1];
        LoginPanel loginPanel = new LoginPanel(
                bankService,
                account -> {
                    dashboardHolder[0].loadAccount(account);
                    cardLayout.show(rootPanel, DASHBOARD_CARD);
                },
                () -> {
                    dashboardHolder[0].loadAdmin();
                    cardLayout.show(rootPanel, DASHBOARD_CARD);
                });

        dashboardHolder[0] = new DashboardPanel(bankService, () -> {
            loginPanel.resetForm();
            cardLayout.show(rootPanel, LOGIN_CARD);
        });

        rootPanel.add(loginPanel, LOGIN_CARD);
        rootPanel.add(dashboardHolder[0], DASHBOARD_CARD);
        frame.setContentPane(rootPanel);
        frame.setVisible(true);
    }
}

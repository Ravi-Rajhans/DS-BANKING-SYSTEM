package bankmanagementsystem;

import bankmanagementsystem.UiStyle.RoundedButton;
import bankmanagementsystem.UiStyle.RoundedPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Generates Daily and Monthly transaction reports.
 */
public class ReportsPanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BankService bankService;
    private final JComboBox<String> modeCombo = new JComboBox<>(new String[]{"Daily Report", "Monthly Report"});
    private final JTextField periodField = new JTextField(LocalDate.now().toString(), 12);

    private final JLabel countValue = new JLabel("0");
    private final JLabel depositsValue = new JLabel("₹0.00");
    private final JLabel withdrawalsValue = new JLabel("₹0.00");
    private final JLabel transfersValue = new JLabel("₹0.00");

    private final DefaultTableModel reportTableModel;

    public ReportsPanel(BankService bankService) {
        this.bankService = bankService;

        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        reportTableModel = new DefaultTableModel(
                new Object[]{"Txn ID", "Account #", "Timestamp", "Type", "Amount", "Balance After", "Description"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        add(createControlsAndSummary(), BorderLayout.NORTH);
        add(createTableCard(), BorderLayout.CENTER);

        modeCombo.addActionListener(e -> {
            boolean daily = modeCombo.getSelectedIndex() == 0;
            periodField.setText(daily ? LocalDate.now().toString() : YearMonth.now().toString());
            generateReport();
        });
    }

    private JPanel createControlsAndSummary() {
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);

        RoundedPanel bar = new RoundedPanel(14, Color.WHITE, UiStyle.BORDER_LIGHT);
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));
        bar.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        periodField.setFont(UiStyle.FONT_BODY);
        periodField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        RoundedButton runBtn = new RoundedButton("Generate Report",
                UiStyle.ACCENT_BLUE, UiStyle.ACCENT_BLUE_DARK, Color.WHITE, null, 8);
        runBtn.setPreferredSize(new Dimension(145, 34));
        runBtn.addActionListener(e -> generateReport());

        bar.add(new JLabel("Report Type:"));
        bar.add(modeCombo);
        bar.add(new JLabel("Date / Month:"));
        bar.add(periodField);
        bar.add(runBtn);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setOpaque(false);
        kpis.add(createStatCard("Transactions", countValue, UiStyle.TEXT_PRIMARY));
        kpis.add(createStatCard("Total Deposits", depositsValue, UiStyle.GREEN_TEXT));
        kpis.add(createStatCard("Total Withdrawals", withdrawalsValue, UiStyle.RED_TEXT));
        kpis.add(createStatCard("Total Transfers", transfersValue, UiStyle.ACCENT_BLUE));

        top.add(bar, BorderLayout.NORTH);
        top.add(kpis, BorderLayout.CENTER);
        return top;
    }

    private JPanel createStatCard(String label, JLabel valueLbl, Color fg) {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel title = new JLabel(label);
        title.setFont(UiStyle.FONT_SMALL);
        title.setForeground(UiStyle.TEXT_MUTED);
        valueLbl.setFont(new Font("SansSerif", Font.BOLD, 18));
        valueLbl.setForeground(fg);
        card.add(title, BorderLayout.NORTH);
        card.add(valueLbl, BorderLayout.CENTER);
        return card;
    }

    private JPanel createTableCard() {
        RoundedPanel card = new RoundedPanel(16, Color.WHITE, UiStyle.BORDER_LIGHT);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("Report Breakdown");
        title.setFont(UiStyle.FONT_HEADING);

        JTable table = new JTable(reportTableModel);
        table.setRowHeight(30);
        table.setFont(UiStyle.FONT_BODY);
        table.setShowVerticalLines(false);
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.getTableHeader().setFont(UiStyle.FONT_SUBHEAD);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER_LIGHT));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(title, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    public void generateReport() {
        String raw = periodField.getText().trim();
        ReportSummary summary;
        try {
            if (modeCombo.getSelectedIndex() == 0) {
                summary = bankService.getDailyReport(LocalDate.parse(raw));
            } else {
                summary = bankService.getMonthlyReport(YearMonth.parse(raw));
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,
                    modeCombo.getSelectedIndex() == 0
                            ? "Use YYYY-MM-DD format (e.g. " + LocalDate.now() + ")."
                            : "Use YYYY-MM format (e.g. " + YearMonth.now() + ").",
                    "Invalid Period", JOptionPane.WARNING_MESSAGE);
            return;
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        countValue.setText(String.valueOf(summary.getTransactionCount()));
        depositsValue.setText(UiStyle.formatCurrency(summary.getTotalDeposits()));
        withdrawalsValue.setText(UiStyle.formatCurrency(summary.getTotalWithdrawals()));
        transfersValue.setText(UiStyle.formatCurrency(summary.getTotalTransfers()));

        reportTableModel.setRowCount(0);
        for (Transaction tx : summary.getTransactions()) {
            reportTableModel.addRow(new Object[]{
                    "#" + tx.getTransactionId(),
                    tx.getAccountNumber(),
                    tx.getTimestamp().format(DATE_FORMATTER),
                    tx.getType(),
                    UiStyle.formatCurrency(tx.getAmount()),
                    UiStyle.formatCurrency(tx.getBalanceAfter()),
                    tx.getDescription()
            });
        }
    }
}

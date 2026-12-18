package bankmanagementsystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Shared theme palette, typography, and custom-painted Swing components.
 */
public final class UiStyle {
    public static final Color SIDEBAR_TOP = new Color(27, 45, 94);
    public static final Color SIDEBAR_BOTTOM = new Color(38, 60, 120);
    public static final Color SIDEBAR_ACTIVE = new Color(255, 255, 255, 38);
    public static final Color SIDEBAR_HOVER = new Color(255, 255, 255, 22);
    public static final Color SIDEBAR_TEXT = new Color(224, 232, 248);

    public static final Color BG_CANVAS = new Color(245, 247, 251);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BORDER_LIGHT = new Color(226, 232, 240);
    public static final Color TEXT_PRIMARY = new Color(22, 30, 46);
    public static final Color TEXT_MUTED = new Color(107, 114, 128);

    public static final Color ACCENT_BLUE = new Color(47, 107, 255);
    public static final Color ACCENT_BLUE_DARK = new Color(35, 86, 214);
    public static final Color ACCENT_SOFT_BLUE = new Color(239, 244, 255);

    public static final Color GREEN_TEXT = new Color(21, 128, 61);
    public static final Color GREEN_BG = new Color(220, 252, 231);
    public static final Color RED_TEXT = new Color(185, 28, 28);
    public static final Color RED_BG = new Color(254, 226, 226);
    public static final Color BLUE_TEXT = new Color(29, 78, 216);
    public static final Color BLUE_BG = new Color(219, 234, 254);

    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 21);
    public static final Font FONT_HEADING = new Font("SansSerif", Font.BOLD, 16);
    public static final Font FONT_SUBHEAD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 12);

    private UiStyle() {
    }

    public static String formatCurrency(double amount) {
        return String.format("₹%,.2f", amount);
    }

    public static String formatAccountNumber(long accountNumber) {
        String raw = String.valueOf(accountNumber);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            if (i > 0 && i % 4 == 0) {
                sb.append(' ');
            }
            sb.append(raw.charAt(i));
        }
        return sb.toString();
    }

    public static boolean isCreditType(String type) {
        return "DEPOSIT".equals(type) || "TRANSFER_IN".equals(type) || "ACCOUNT_OPEN".equals(type);
    }

    /**
     * Rounded card container with optional subtle border.
     */
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color borderColor;

        public RoundedPanel(int radius, Color background, Color borderColor) {
            this.radius = radius;
            this.borderColor = borderColor;
            setBackground(background);
            setOpaque(false);
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(getBackground());
            g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, radius, radius));
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Modern flat rounded button with hover feedback.
     */
    public static class RoundedButton extends JButton {
        private final int radius;
        private Color normalBg;
        private Color hoverBg;
        private Color borderColor;
        private boolean hovered = false;

        public RoundedButton(String text, Color normalBg, Color hoverBg, Color textColor, Color borderColor, int radius) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.borderColor = borderColor;
            this.radius = radius;

            setForeground(textColor);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        public void setColors(Color normalBg, Color hoverBg, Color textColor, Color borderColor) {
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.borderColor = borderColor;
            setForeground(textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Color fill = hovered ? hoverBg : normalBg;
            if (fill.getAlpha() > 0) {
                g2.setColor(fill);
                g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, radius, radius));
            }
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Deep-blue gradient debit/wallet card modeled after Image 1.
     */
    public static class BankCardPanel extends JPanel {
        private String accountHolder = "Account Holder";
        private long accountNumber = 21000000000001L;
        private double balance = 0.0;

        public BankCardPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(280, 158));
        }

        public void setAccount(BankAccount account) {
            if (account != null) {
                this.accountHolder = account.getAccountHolder();
                this.accountNumber = account.getAccountNumber();
                this.balance = account.getBalance();
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            RoundRectangle2D clip = new RoundRectangle2D.Double(0, 0, w, h, 18, 18);
            g2.setClip(clip);

            GradientPaint gp = new GradientPaint(
                    0, 0, new Color(25, 45, 98),
                    w, h, new Color(56, 94, 186));
            g2.setPaint(gp);
            g2.fillRect(0, 0, w, h);

            // Subtle geometric pattern shapes
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fillOval(w - 110, -40, 150, 150);
            g2.fillOval(-45, h - 90, 140, 140);

            // EMV chip
            g2.setColor(new Color(255, 255, 255, 180));
            g2.fillRoundRect(20, 20, 32, 24, 6, 6);
            g2.setColor(new Color(38, 60, 120, 140));
            g2.drawLine(20, 32, 52, 32);
            g2.drawLine(36, 20, 36, 44);

            // Brand top-right
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            String brand = "DS Bank";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(brand, w - fm.stringWidth(brand) - 20, 34);

            // Account number
            g2.setColor(new Color(218, 228, 250));
            g2.setFont(new Font("Monospaced", Font.BOLD, 13));
            g2.drawString(formatAccountNumber(accountNumber), 20, 74);

            // Balance label & value
            g2.setColor(new Color(196, 212, 245));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g2.drawString("Available Balance", 20, 104);

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 20));
            g2.drawString(formatCurrency(balance), 20, 130);

            // Holder bottom-right
            g2.setColor(new Color(230, 238, 255));
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            String holderDisplay = accountHolder.length() > 14
                    ? accountHolder.substring(0, 14) + ".."
                    : accountHolder;
            FontMetrics holderFm = g2.getFontMetrics();
            g2.drawString(holderDisplay, w - holderFm.stringWidth(holderDisplay) - 20, 130);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Smooth Java2D line chart showing balance progression & activity flow across transactions.
     */
    public static class MoneyFlowChartPanel extends JPanel {
        private List<Transaction> transactions = new ArrayList<>();

        public MoneyFlowChartPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(420, 210));
        }

        public void setTransactions(List<Transaction> transactions) {
            this.transactions = transactions != null ? new ArrayList<>(transactions) : new ArrayList<>();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int left = 56;
            int right = w - 20;
            int top = 16;
            int bottom = h - 32;
            int chartW = Math.max(40, right - left);
            int chartH = Math.max(40, bottom - top);

            // Build series from last up to 10 transactions
            int start = Math.max(0, transactions.size() - 10);
            List<Transaction> slice = transactions.subList(start, transactions.size());

            double maxVal = 1000.0;
            for (Transaction tx : slice) {
                maxVal = Math.max(maxVal, Math.max(tx.getBalanceAfter(), tx.getAmount()));
            }
            maxVal *= 1.15;

            // Grid lines and Y labels
            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            for (int i = 0; i <= 4; i++) {
                int y = bottom - (i * chartH / 4);
                g2.setColor(new Color(236, 240, 246));
                g2.drawLine(left, y, right, y);

                double labelVal = (maxVal * i) / 4.0;
                String label = labelVal >= 1000
                        ? String.format("%.1fk", labelVal / 1000.0)
                        : String.format("%.0f", labelVal);
                g2.setColor(TEXT_MUTED);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(label, left - fm.stringWidth(label) - 8, y + 4);
            }

            if (slice.isEmpty()) {
                g2.setColor(TEXT_MUTED);
                g2.setFont(FONT_BODY);
                String emptyMsg = "No transactions yet to plot";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(emptyMsg, left + (chartW - fm.stringWidth(emptyMsg)) / 2, top + chartH / 2);
                g2.dispose();
                return;
            }

            int n = slice.size();
            int[] xPts = new int[n];
            int[] balY = new int[n];
            int[] amtY = new int[n];

            for (int i = 0; i < n; i++) {
                Transaction tx = slice.get(i);
                xPts[i] = n == 1 ? left + chartW / 2 : left + (i * chartW) / (n - 1);
                balY[i] = bottom - (int) Math.round((tx.getBalanceAfter() / maxVal) * chartH);
                amtY[i] = bottom - (int) Math.round((tx.getAmount() / maxVal) * chartH);
            }

            // Secondary transaction-amount line (soft indigo)
            if (n > 1) {
                Path2D amtPath = new Path2D.Double();
                amtPath.moveTo(xPts[0], amtY[0]);
                for (int i = 1; i < n; i++) {
                    amtPath.lineTo(xPts[i], amtY[i]);
                }
                g2.setColor(new Color(148, 175, 245));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(amtPath);
            }

            // Primary balance line + subtle fill
            if (n > 1) {
                Path2D fillPath = new Path2D.Double();
                fillPath.moveTo(xPts[0], bottom);
                for (int i = 0; i < n; i++) {
                    fillPath.lineTo(xPts[i], balY[i]);
                }
                fillPath.lineTo(xPts[n - 1], bottom);
                fillPath.closePath();
                g2.setPaint(new GradientPaint(0, top, new Color(47, 107, 255, 45),
                        0, bottom, new Color(47, 107, 255, 5)));
                g2.fill(fillPath);

                Path2D linePath = new Path2D.Double();
                linePath.moveTo(xPts[0], balY[0]);
                for (int i = 1; i < n; i++) {
                    linePath.lineTo(xPts[i], balY[i]);
                }
                g2.setColor(SIDEBAR_TOP);
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(linePath);
            }

            // Points + X labels
            for (int i = 0; i < n; i++) {
                g2.setColor(Color.WHITE);
                g2.fillOval(xPts[i] - 4, balY[i] - 4, 8, 8);
                g2.setColor(ACCENT_BLUE);
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(xPts[i] - 4, balY[i] - 4, 8, 8);

                String xLabel = "#" + slice.get(i).getTransactionId();
                g2.setColor(TEXT_MUTED);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(xLabel, xPts[i] - fm.stringWidth(xLabel) / 2, bottom + 18);
            }

            g2.dispose();
        }
    }
}

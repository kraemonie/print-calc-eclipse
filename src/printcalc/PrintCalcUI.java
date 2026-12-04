package printcalc;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

public class PrintCalcUI extends JFrame {

    private CardLayout cardLayout;
    private JPanel mainPanel;

    private final PrintCalc backend;

    private static final Color BG_PAGE = new Color(242, 247, 253);
    private static final Color BG_CARD = new Color(255, 255, 255);
    private static final Color BG_INPUT = new Color(247, 250, 255);
    private static final Color ACCENT = new Color(37, 99, 235);
    private static final Color CYAN = new Color(30, 64, 175);
    private static final Color GREEN = new Color(21, 128, 92);
    private static final Color ORANGE = new Color(158, 98, 28);
    private static final Color RED = new Color(185, 53, 66);
    private static final Color TEXT = new Color(26, 43, 73);
    private static final Color DIM = new Color(91, 112, 143);
    private static final Color LINE = new Color(216, 228, 245);
    private static final Color LIGHT_BLUE = new Color(229, 240, 255);
    private static final Color NAVY = new Color(23, 47, 89);

    private JLabel lblShort, lblA4, lblLong;
    private DefaultTableModel adminSalesModel;
    private final java.util.ArrayList<Integer> adminSaleIds = new java.util.ArrayList<>(); // one id per table row
    private JLabel lblAdminTotalSales, lblAdminTotalAmount;
    private DefaultTableModel orderModel;
    private DefaultTableModel cashierSalesModel;
    private JLabel lblOrderTotal, lblCashierTotal;

    public PrintCalcUI() {
        this(new PrintCalc());
    }

    public PrintCalcUI(PrintCalc backend) {
        this.backend = backend;
        configureTheme();
        setTitle("PrintCalc");
        setIconImages(java.util.List.of(PrintCalcLogo.image(32), PrintCalcLogo.image(64), PrintCalcLogo.image(128)));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 820);
        setMinimumSize(new Dimension(1100, 760));
        setLocationRelativeTo(null);
        setResizable(true);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        mainPanel.add(buildLoginPanel(), "LOGIN");
        mainPanel.add(buildAdminPanel(), "ADMIN");
        mainPanel.add(buildCashierPanel(), "CASHIER");

        add(mainPanel);
        cardLayout.show(mainPanel, "LOGIN");
    }

    // ===================== LOGIN =====================

    JPanel buildLoginPanel() {
        JPanel bg = new JPanel(new GridBagLayout());
        bg.setBackground(BG_PAGE);
        bg.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        JPanel shell = new Surface(new BorderLayout(), BG_CARD);
        shell.setPreferredSize(new Dimension(980, 600));
        shell.add(buildLoginBrand(), BorderLayout.WEST);
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(BG_CARD);
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(42, 48, 32, 48));

        JLabel title = label("<html>PrintCalc: Automated Billing and<br>Inventory System for Printing Services</html>",
                new Font("Segoe UI", Font.BOLD, 20), TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(8));

        JLabel sub = label("Log in to your PrintCalc workspace.", new Font("Segoe UI", Font.PLAIN, 14), DIM);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);
        card.add(Box.createVerticalStrut(32));

        JLabel lblU = label("Username", new Font("Segoe UI", Font.PLAIN, 13), DIM);
        lblU.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblU);
        card.add(Box.createVerticalStrut(5));
        final JTextField txtUser = makeField();
        txtUser.getAccessibleContext().setAccessibleName("Username");
        txtUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        card.add(txtUser);
        card.add(Box.createVerticalStrut(15));

        JLabel lblP = label("Password", new Font("Segoe UI", Font.PLAIN, 13), DIM);
        lblP.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblP);
        card.add(Box.createVerticalStrut(5));
        final JPasswordField txtPass = new JPasswordField();
        styleField(txtPass);
        txtPass.getAccessibleContext().setAccessibleName("Password");
        txtPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtUser.addActionListener(e -> txtPass.requestFocusInWindow());
        card.add(txtPass);
        final char passwordMask = txtPass.getEchoChar();
        JCheckBox showPassword = new JCheckBox("Show password");
        showPassword.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        showPassword.setForeground(DIM);
        showPassword.setBackground(BG_CARD);
        showPassword.setAlignmentX(Component.LEFT_ALIGNMENT);
        showPassword.addActionListener(e -> txtPass.setEchoChar(showPassword.isSelected() ? (char) 0 : passwordMask));
        card.add(Box.createVerticalStrut(8));
        card.add(showPassword);
        card.add(Box.createVerticalStrut(8));

        final JLabel lblErr = label(" ", new Font("Segoe UI", Font.PLAIN, 13), RED);
        lblErr.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblErr.setPreferredSize(new Dimension(360, 36));
        lblErr.setMinimumSize(new Dimension(0, 36));
        lblErr.setOpaque(false);
        lblErr.setBackground(new Color(254, 242, 242));
        lblErr.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        card.add(lblErr);
        card.add(Box.createVerticalStrut(8));

        final JButton btnLogin = makeButton("Log in", ACCENT);
        btnLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btnLogin.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(btnLogin);
        card.add(Box.createVerticalStrut(20));

        JPanel stub = buildDemoStub();
        card.add(stub);

        ActionListener loginAction = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String u = txtUser.getText().trim();
                String p = new String(txtPass.getPassword()).trim();
                PrintCalc.Role role = backend.authenticate(u, p);
                if (role == PrintCalc.Role.ADMIN) {
                    lblErr.setText(" ");
                    lblErr.setOpaque(false);
                    txtUser.setText("");
                    txtPass.setText("");
                    showPassword.setSelected(false);
                    txtPass.setEchoChar(passwordMask);
                    refreshInventory();
                    refreshAdminSales();
                    cardLayout.show(mainPanel, "ADMIN");
                } else if (role == PrintCalc.Role.CASHIER) {
                    lblErr.setText(" ");
                    lblErr.setOpaque(false);
                    txtUser.setText("");
                    txtPass.setText("");
                    showPassword.setSelected(false);
                    txtPass.setEchoChar(passwordMask);
                    refreshCashierSales();
                    cardLayout.show(mainPanel, "CASHIER");
                } else {
                    lblErr.setText("Invalid username or password");
                    lblErr.setOpaque(true);
                }
            }
        };

        btnLogin.addActionListener(loginAction);
        txtPass.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                btnLogin.doClick();
            }
        });

        // BoxLayout needs the same alignment axis for every full-width row.
        for (Component child : card.getComponents()) {
            if (child instanceof JComponent) {
                JComponent row = (JComponent) child;
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                Dimension preferred = row.getPreferredSize();
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                        row instanceof JTextField ? 44 : row instanceof JButton ? 46 : preferred.height));
            }
        }
        title.setHorizontalAlignment(SwingConstants.LEFT);
        sub.setHorizontalAlignment(SwingConstants.LEFT);
        lblErr.setHorizontalAlignment(SwingConstants.LEFT);
        showPassword.setHorizontalAlignment(SwingConstants.LEFT);
        showPassword.setBorder(BorderFactory.createEmptyBorder());
        showPassword.setMargin(new Insets(0, 0, 0, 0));
        shell.add(card, BorderLayout.CENTER);
        bg.add(shell);
        return bg;
    }

    JPanel buildLoginBrand() {
        JPanel brand = new GlowPanel(new BorderLayout(0, 24));
        brand.setPreferredSize(new Dimension(440, 0));
        brand.setBorder(BorderFactory.createEmptyBorder(34, 36, 44, 36));
        brand.add(brandLockup(true), BorderLayout.NORTH);

        // The illustration sits on a frosted glass pane; the headline anchors the bottom edge.
        JPanel glass = new GlassPane(new BorderLayout());
        glass.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel art = new JLabel("", new PaperArtwork(), SwingConstants.CENTER);
        art.getAccessibleContext().setAccessibleName("PrintCalc stationery illustration");
        glass.add(art, BorderLayout.CENTER);
        brand.add(glass, BorderLayout.CENTER);

        JPanel story = new JPanel();
        story.setOpaque(false);
        story.setLayout(new BoxLayout(story, BoxLayout.Y_AXIS));
        story.add(label("<html>Good prints.<br>Great business.</html>", new Font("Segoe UI", Font.BOLD, 38), Color.WHITE));
        story.add(Box.createVerticalStrut(14));
        story.add(label("<html>A little less paperwork.<br>A little more room to create.</html>",
                new Font("Segoe UI", Font.PLAIN, 15), new Color(193, 216, 250)));
        for (Component c : story.getComponents()) {
            if (c instanceof JComponent) ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        brand.add(story, BorderLayout.SOUTH);
        return brand;
    }

    // The demo accounts are printed on a paper stub with a tear line and notched edges.
    JPanel buildDemoStub() {
        JPanel stub = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g.setColor(LIGHT_BLUE);
                g.fillRoundRect(0, 0, w, h, 14, 14);
                // Notches cut the stub's side edges at the tear line, in the card colour.
                g.setColor(BG_CARD);
                g.fillOval(-9, 1, 18, 18);
                g.fillOval(w - 9, 1, 18, 18);
                g.setColor(new Color(173, 211, 255));
                g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                        new float[] { 5f, 4f }, 0f));
                g.drawLine(16, 10, w - 16, 10);
                g.dispose();
            }
        };
        stub.setOpaque(false);
        stub.setLayout(new BoxLayout(stub, BoxLayout.Y_AXIS));
        stub.setBorder(BorderFactory.createEmptyBorder(26, 18, 14, 18));
        stub.add(label("Demo accounts", new Font("Segoe UI", Font.BOLD, 12), TEXT));
        stub.add(Box.createVerticalStrut(8));
        stub.add(label("<html><table cellspacing=0 cellpadding=0>"
                + "<tr><td width=70>Admin</td><td>admin / admin123</td></tr>"
                + "<tr><td width=70>Cashier</td><td>cashier / cashier123</td></tr></table></html>",
                new Font("Segoe UI", Font.PLAIN, 12), TEXT));
        for (Component c : stub.getComponents()) {
            if (c instanceof JComponent) ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        return stub;
    }

    // Navy base with two soft blue lights behind the glass, clipped to the card's rounded corners.
    static class GlowPanel extends JPanel {
        GlowPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 24, 24);
            g.clip(shape);
            g.setColor(NAVY);
            g.fill(shape);
            g.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.95f, h * 0.10f), w * 0.8f,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(59, 130, 246, 150), new Color(59, 130, 246, 0) }));
            g.fill(shape);
            g.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.05f, h * 0.90f), w * 0.8f,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(96, 165, 250, 110), new Color(96, 165, 250, 0) }));
            g.fill(shape);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    // Translucent white pane with a light edge and a top sheen, so the glow shows through.
    static class GlassPane extends JPanel {
        GlassPane(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 22, 22);
            g.setColor(new Color(255, 255, 255, 36));
            g.fill(shape);
            g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 70),
                    0, getHeight() * 0.45f, new Color(255, 255, 255, 0)));
            g.fill(shape);
            g.setColor(new Color(255, 255, 255, 95));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(shape);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    // ===================== ADMIN =====================

    JPanel buildAdminPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_PAGE);

        panel.add(makeTopBar("PrintCalc  /  Administration", CYAN, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cardLayout.show(mainPanel, "LOGIN");
            }
        }), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.setBackground(BG_PAGE);
        tabs.setForeground(TEXT);
        tabs.setUI(new BasicTabbedPaneUI() {
            protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(12, 24, 12, 24);
                contentBorderInsets = new Insets(0, 0, 0, 0);
                tabAreaInsets = new Insets(16, 24, 0, 0);
            }
            protected void paintTabBackground(Graphics g, int placement, int index, int x, int y, int w, int h, boolean selected) {
                Graphics2D copy = (Graphics2D) g.create();
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                copy.setColor(selected ? LIGHT_BLUE : BG_PAGE);
                copy.fillRoundRect(x, y, w, h, 14, 14);
                copy.dispose();
            }
            protected void paintTabBorder(Graphics g, int p, int i, int x, int y, int w, int h, boolean s) { }
            protected void paintContentBorder(Graphics g, int p, int s) { }
            protected void paintFocusIndicator(Graphics g, int p, Rectangle[] r, int i, Rectangle icon, Rectangle text, boolean s) {
                if (tabPane.hasFocus() && s) {
                    g.setColor(ACCENT);
                    Rectangle t = r[i];
                    g.drawRoundRect(t.x + 2, t.y + 2, t.width - 5, t.height - 5, 12, 12);
                }
            }
        });
        tabs.addTab("  Inventory  ", buildInventoryTab());
        tabs.addTab("  Add Stock  ", buildAddStockTab());
        tabs.addTab("  Sales Today  ", buildAdminSalesTab());
        panel.add(tabs, BorderLayout.CENTER);

        return panel;
    }

    JPanel buildInventoryTab() {
        JPanel tab = new JPanel(new GridLayout(1, 2, 15, 0));
        tab.setBackground(BG_PAGE);
        tab.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Paper
        JPanel paperPanel = new Surface(new BorderLayout(), BG_CARD);
        paperPanel.setLayout(new BoxLayout(paperPanel, BoxLayout.Y_AXIS));
        paperPanel.setBackground(BG_CARD);
        paperPanel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel pt = label("Paper inventory", new Font("Segoe UI", Font.BOLD, 20), TEXT);
        pt.setAlignmentX(Component.LEFT_ALIGNMENT);
        paperPanel.add(pt);
        paperPanel.add(Box.createVerticalStrut(6));
        JLabel stockHint = label("Sheets available for your next order", new Font("Segoe UI", Font.PLAIN, 13), DIM);
        stockHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        paperPanel.add(stockHint);
        paperPanel.add(Box.createVerticalStrut(24));

        lblShort = new JLabel();
        lblA4 = new JLabel();
        lblLong = new JLabel();
        paperPanel.add(stockRow("Short  (8.5 x 11)", lblShort, backend.getPaperCount("Short")));
        paperPanel.add(Box.createVerticalStrut(10));
        paperPanel.add(stockRow("A4  (8.27 x 11.69)", lblA4, backend.getPaperCount("A4")));
        paperPanel.add(Box.createVerticalStrut(10));
        paperPanel.add(stockRow("Long  (8.5 x 13)", lblLong, backend.getPaperCount("Long")));
        paperPanel.add(Box.createVerticalStrut(20));
        JLabel legend = label("<html>Stock levels &nbsp; <font color='#15805c'>Healthy: over 200</font><br>Low: 51-200 &nbsp; / &nbsp; Critical: 50 or fewer</html>",
                new Font("Segoe UI", Font.PLAIN, 12), DIM);
        legend.setAlignmentX(Component.LEFT_ALIGNMENT);
        paperPanel.add(legend);

        tab.add(paperPanel);

        tab.add(buildPriceGuide());

        return tab;
    }

    static double pricePerPage(int service, int paper) {
        return PrintCalc.pricePerPage(service, paper);
    }

    JPanel buildPriceGuide() {
        JPanel card = uiCard("Service pricing / Php per page");
        JPanel sections = new JPanel(new GridLayout(2, 1, 0, 20));
        sections.setOpaque(false);
        String[] sizes = { "Short", "A4", "Long" };
        for (int group = 0; group < 2; group++) {
            JPanel section = new JPanel(new BorderLayout(0, 10));
            section.setOpaque(false);
            section.add(label(group == 0 ? "Printing" : "Xerox", new Font("Segoe UI", Font.BOLD, 16), ACCENT), BorderLayout.NORTH);
            DefaultTableModel prices = new DefaultTableModel(new String[] { "Paper size", "Black & white", "Colored" }, 0) {
                public boolean isCellEditable(int row, int column) { return false; }
            };
            for (int paper = 0; paper < sizes.length; paper++) {
                prices.addRow(new Object[] { sizes[paper], String.format("%.2f", pricePerPage(group * 2, paper)),
                        String.format("%.2f", pricePerPage(group * 2 + 1, paper)) });
            }
            section.add(tableScroll(makeTable(prices)), BorderLayout.CENTER);
            sections.add(section);
        }
        card.add(sections, BorderLayout.CENTER);
        return card;
    }

    JPanel stockRow(String name, JLabel valLabel, int qty) {
        JPanel row = new Surface(new BorderLayout(), BG_INPUT);
        row.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel n = label(name, new Font("Segoe UI", Font.PLAIN, 14), TEXT);
        row.add(n, BorderLayout.WEST);

        valLabel.setText(qty + "");
        valLabel.setFont(new Font("Segoe UI", Font.BOLD, 23));
        valLabel.setForeground(stockColor(qty));
        row.add(valLabel, BorderLayout.EAST);

        return row;
    }

    Color stockColor(int q) {
        if (q <= 50)
            return RED;
        if (q <= 200)
            return ORANGE;
        return GREEN;
    }

    void refreshInventory() {
        setStock(lblShort, backend.getPaperCount("Short"));
        setStock(lblA4, backend.getPaperCount("A4"));
        setStock(lblLong, backend.getPaperCount("Long"));
    }

    void setStock(JLabel l, int q) {
        if (l != null) {
            l.setText(q + "");
            l.setForeground(stockColor(q));
        }
    }

    JPanel buildAddStockTab() {
        JPanel tab = new JPanel(new GridLayout(1, 2, 15, 0));
        tab.setBackground(BG_PAGE);
        tab.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Paper card
        JPanel pc = new Surface(new BorderLayout(), BG_CARD);
        pc.setLayout(new BoxLayout(pc, BoxLayout.Y_AXIS));
        pc.setBackground(BG_CARD);
        pc.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        pc.add(label("Restock paper", new Font("Segoe UI", Font.BOLD, 20), TEXT));
        pc.add(Box.createVerticalStrut(6));
        pc.add(label("Keep your print station ready to go.", new Font("Segoe UI", Font.PLAIN, 13), DIM));
        pc.add(Box.createVerticalStrut(20));
        pc.add(label("Paper Size", new Font("Segoe UI", Font.PLAIN, 13), DIM));
        pc.add(Box.createVerticalStrut(5));
        final JComboBox<String> cbP = combo(new String[] { "Short", "A4", "Long" });
        cbP.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pc.add(cbP);
        pc.add(Box.createVerticalStrut(15));
        pc.add(label("Quantity", new Font("Segoe UI", Font.PLAIN, 13), DIM));
        pc.add(Box.createVerticalStrut(5));
        final JTextField tfPQ = makeField();
        tfPQ.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pc.add(tfPQ);
        pc.add(Box.createVerticalStrut(20));
        JButton bP = makeButton("Add Paper", ACCENT);
        bP.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pc.add(bP);
        pc.add(Box.createVerticalStrut(24));
        pc.add(label("Or set the exact count", new Font("Segoe UI", Font.PLAIN, 13), DIM));
        pc.add(Box.createVerticalStrut(5));
        final JTextField tfSet = makeField();
        tfSet.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pc.add(tfSet);
        pc.add(Box.createVerticalStrut(10));
        JButton bSet = makeButton("Set count", DIM);
        bSet.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pc.add(bSet);
        bSet.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    int n = Integer.parseInt(tfSet.getText().trim());
                    String t = (String) cbP.getSelectedItem();
                    backend.setPaperCount(t, n);
                    refreshInventory();
                    tfSet.setText("");
                    ok(t + " paper is now " + n + " sheets.");
                } catch (NumberFormatException x) {
                    err("Enter a number!");
                } catch (IllegalArgumentException x) {
                    err(x.getMessage());
                }
            }
        });

        bP.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    int q = Integer.parseInt(tfPQ.getText().trim());
                    if (q <= 0) {
                        err("Enter a valid quantity!");
                        return;
                    }
                    String t = (String) cbP.getSelectedItem();
                    backend.addPaper(t, q);
                    refreshInventory();
                    tfPQ.setText("");
                    ok("Added " + q + " sheets of " + t + " paper!");
                } catch (NumberFormatException x) {
                    err("Enter a number!");
                }
            }
        });

        for (Component child : pc.getComponents()) {
            if (child instanceof JComponent) {
                ((JComponent) child).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }
        tab.add(pc);

        tab.add(buildPriceGuide());
        return tab;
    }

    JPanel buildAdminSalesTab() {
        JPanel tab = new JPanel(new BorderLayout(0, 10));
        tab.setBackground(BG_PAGE);
        tab.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(BG_PAGE);
        JLabel t = label("Today's sales", new Font("Segoe UI", Font.BOLD, 23), TEXT);
        top.add(t, BorderLayout.WEST);
        JButton btnCSV = makeButton("Save CSV Report", ORANGE);
        btnCSV.setPreferredSize(new Dimension(160, 34));

        btnCSV.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveDailyReport();
            }
        });

        top.add(btnCSV, BorderLayout.EAST);
        tab.add(top, BorderLayout.NORTH);

        String[] cols = { "#", "Time", "Service", "Paper", "Qty", "Total (Php)" };
        adminSalesModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable table = makeTable(adminSalesModel);
        table.putClientProperty("emptyTitle", "A fresh start for today");
        table.putClientProperty("emptyHint", "Completed payments will appear here.");
        JScrollPane sp = tableScroll(table);
        JPanel ledger = new Surface(new BorderLayout(), BG_CARD);
        ledger.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        ledger.add(sp, BorderLayout.CENTER);
        tab.add(ledger, BorderLayout.CENTER);

        JPanel bot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 8));
        bot.setBackground(BG_PAGE);
        lblAdminTotalSales = label("Transactions: 0", new Font("Segoe UI", Font.BOLD, 14), DIM);
        lblAdminTotalAmount = label("Total: Php 0.00", new Font("Segoe UI", Font.BOLD, 16), GREEN);
        JButton btnDelete = makeButton("Delete selected sale", RED);
        btnDelete.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                err("Select a sale to delete first.");
                return;
            }
            int answer = JOptionPane.showConfirmDialog(this, "Delete this sale? Stock will not change.",
                    "Delete sale", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) return;
            try {
                backend.deleteSale(adminSaleIds.get(row));
            } catch (IllegalArgumentException | IllegalStateException x) {
                err(x.getMessage());
                return;
            }
            refreshAdminSales();
        });
        bot.add(btnDelete);
        bot.add(lblAdminTotalSales);
        bot.add(lblAdminTotalAmount);
        tab.add(bot, BorderLayout.SOUTH);

        return tab;
    }

    void refreshAdminSales() {
        adminSalesModel.setRowCount(0);
        adminSaleIds.clear();
        String today = LocalDate.now().toString();
        double gt = 0;
        int cnt = 0;
        for (String[] s : backend.sales()) {
            if (s[0].equals(today)) {
                cnt++;
                gt += Double.parseDouble(s[5]);
                adminSaleIds.add(Integer.parseInt(s[6]));
                adminSalesModel.addRow(new Object[] { cnt, s[1], s[2], s[3], s[4], s[5] });
            }
        }
        lblAdminTotalSales.setText("Transactions: " + cnt);
        lblAdminTotalAmount.setText("Total: Php " + String.format("%.2f", gt));
    }

    // ===================== CASHIER =====================

    JPanel buildCashierPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_PAGE);

        panel.add(makeTopBar("PrintCalc  /  Cashier", GREEN, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cardLayout.show(mainPanel, "LOGIN");
            }
        }), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setBackground(BG_PAGE);
        body.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel workspace = new JPanel(new BorderLayout(0, 20));
        workspace.setOpaque(false);
        JPanel entry = uiCard("Add a printing service");
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        final int[] selectedService = { 0 };
        final int[] selectedPaper = { 0 };
        final JTextField tfPages = makeField();
        tfPages.setText("1");
        tfPages.setName("pageQuantity");
        final JLabel unitPrice = label("", new Font("Segoe UI", Font.BOLD, 16), ACCENT);
        final JToggleButton[] services = new JToggleButton[4];
        final JToggleButton[] papers = new JToggleButton[3];
        final String[] serviceNames = { "Print / Black & white", "Print / Colored", "Xerox / Black & white", "Xerox / Colored" };
        Runnable refreshPrice = () -> {
            unitPrice.setText(String.format("Php %.2f / page", pricePerPage(selectedService[0], selectedPaper[0])));
            for (int i = 0; i < services.length; i++) {
                if (services[i] != null) {
                    services[i].setText("<html><b>" + serviceNames[i] + "</b><br>Php "
                            + String.format("%.2f", pricePerPage(i, selectedPaper[0])) + " / page</html>");
                }
            }
        };
        JPanel serviceGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        serviceGrid.setOpaque(false);
        ButtonGroup serviceGroup = new ButtonGroup();
        for (int i = 0; i < services.length; i++) {
            final int index = i;
            services[i] = choiceCard(serviceNames[i], "service" + i);
            serviceGroup.add(services[i]);
            serviceGrid.add(services[i]);
            services[i].addActionListener(e -> { selectedService[0] = index; refreshPrice.run(); });
        }
        services[0].setSelected(true);
        serviceGrid.setPreferredSize(new Dimension(0, 124));
        serviceGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));
        form.add(serviceGrid);
        form.add(Box.createVerticalStrut(12));
        JLabel paperLabel = label("Paper size", new Font("Segoe UI", Font.BOLD, 13), DIM);
        form.add(paperLabel);
        form.add(Box.createVerticalStrut(6));
        JPanel paperGrid = new JPanel(new GridLayout(1, 3, 10, 0));
        paperGrid.setOpaque(false);
        ButtonGroup paperGroup = new ButtonGroup();
        String[] paperNames = { "Short", "A4", "Long" };
        for (int i = 0; i < papers.length; i++) {
            final int index = i;
            papers[i] = choiceCard(paperNames[i], "paper" + i);
            paperGroup.add(papers[i]);
            paperGrid.add(papers[i]);
            papers[i].addActionListener(e -> { selectedPaper[0] = index; refreshPrice.run(); });
        }
        papers[0].setSelected(true);
        paperGrid.setPreferredSize(new Dimension(0, 42));
        paperGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        form.add(paperGrid);
        form.add(Box.createVerticalStrut(12));
        JPanel quantity = new JPanel(new BorderLayout(12, 0));
        quantity.setOpaque(false);
        quantity.add(label("Pages", new Font("Segoe UI", Font.BOLD, 13), DIM), BorderLayout.WEST);
        JPanel stepper = new JPanel(new BorderLayout(8, 0));
        stepper.setOpaque(false);
        JButton minus = makeButton("-", DIM);
        JButton plus = makeButton("+", ACCENT);
        minus.setPreferredSize(new Dimension(42, 42));
        plus.setPreferredSize(new Dimension(42, 42));
        minus.getAccessibleContext().setAccessibleName("Decrease pages");
        plus.getAccessibleContext().setAccessibleName("Increase pages");
        tfPages.getAccessibleContext().setAccessibleName("Number of pages");
        minus.addActionListener(e -> adjustQuantity(tfPages, -1));
        plus.addActionListener(e -> adjustQuantity(tfPages, 1));
        tfPages.setHorizontalAlignment(SwingConstants.CENTER);
        stepper.add(minus, BorderLayout.WEST);
        stepper.add(tfPages, BorderLayout.CENTER);
        stepper.add(plus, BorderLayout.EAST);
        quantity.add(stepper, BorderLayout.CENTER);
        quantity.add(unitPrice, BorderLayout.EAST);
        quantity.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        quantity.setPreferredSize(new Dimension(0, 42));
        form.add(quantity);
        for (Component row : form.getComponents()) {
            if (row instanceof JComponent) ((JComponent) row).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        refreshPrice.run();
        entry.add(form, BorderLayout.CENTER);
        JButton btnAdd = makeButton("Add to order", ACCENT);
        btnAdd.setPreferredSize(new Dimension(0, 44));
        entry.add(btnAdd, BorderLayout.SOUTH);
        workspace.add(entry, BorderLayout.NORTH);

        JPanel orderCard = uiCard("Current order");
        orderModel = new DefaultTableModel(new String[] { "Service", "Paper", "Qty", "Subtotal" }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable orderTable = makeTable(orderModel);
        orderTable.putClientProperty("emptyTitle", "Your order starts here");
        orderTable.putClientProperty("emptyHint", "Choose a service above, then add it to your order.");
        orderTable.getColumnModel().getColumn(0).setPreferredWidth(190);
        orderTable.getColumnModel().getColumn(2).setPreferredWidth(50);
        orderCard.add(tableScroll(orderTable), BorderLayout.CENTER);
        JPanel orderActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        orderActions.setOpaque(false);
        JButton btnRemove = makeButton("Remove selected", DIM);
        orderActions.add(btnRemove);
        orderCard.add(orderActions, BorderLayout.SOUTH);
        btnRemove.addActionListener(e -> {
            int row = orderTable.getSelectedRow();
            if (row < 0) {
                err("Select an item to remove first.");
                return;
            }
            backend.removeOrderItem(row);
            orderModel.removeRow(row);
            updateOrderTotal();
        });
        workspace.add(orderCard, BorderLayout.CENTER);
        body.add(workspace, BorderLayout.CENTER);

        JPanel sidebar = new JPanel(new BorderLayout(0, 20));
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(350, 0));
        JPanel payment = uiCard("Payment");
        payment.setBackground(NAVY);
        ((JLabel) ((BorderLayout) payment.getLayout()).getLayoutComponent(BorderLayout.NORTH)).setForeground(new Color(193, 216, 250));
        JPanel paymentFields = new JPanel(new BorderLayout(0, 18));
        paymentFields.setOpaque(false);
        lblOrderTotal = label("Total: Php 0.00", new Font("Segoe UI", Font.BOLD, 27), Color.WHITE);
        paymentFields.add(lblOrderTotal, BorderLayout.NORTH);
        JPanel cashRow = new JPanel(new BorderLayout(0, 8));
        cashRow.setOpaque(false);
        cashRow.add(label("Cash received (Php)", new Font("Segoe UI", Font.PLAIN, 13), new Color(193, 216, 250)), BorderLayout.NORTH);
        final JTextField tfCash = makeField();
        tfCash.getAccessibleContext().setAccessibleName("Cash received in pesos");
        tfCash.setPreferredSize(new Dimension(0, 44));
        cashRow.add(tfCash, BorderLayout.CENTER);
        paymentFields.add(cashRow, BorderLayout.CENTER);
        payment.add(paymentFields, BorderLayout.CENTER);
        JPanel paymentButtons = new JPanel(new GridLayout(2, 1, 0, 10));
        paymentButtons.setOpaque(false);
        JButton btnCheckout = makeButton("Complete payment", ACCENT);
        JButton btnClear = makeButton("Clear order", DIM);
        btnCheckout.setPreferredSize(new Dimension(0, 46));
        paymentButtons.add(btnCheckout);
        paymentButtons.add(btnClear);
        payment.add(paymentButtons, BorderLayout.SOUTH);
        sidebar.add(payment, BorderLayout.NORTH);

        JPanel sales = uiCard("Today's sales");
        cashierSalesModel = new DefaultTableModel(new String[] { "Time", "Service", "Paper", "Total" }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable salesTable = makeTable(cashierSalesModel);
        salesTable.putClientProperty("emptyTitle", "All set for your first sale");
        salesTable.putClientProperty("emptyHint", "Your completed orders appear here.");
        sales.add(tableScroll(salesTable), BorderLayout.CENTER);
        lblCashierTotal = label("Total: Php 0.00", new Font("Segoe UI", Font.BOLD, 18), ACCENT);
        sales.add(lblCashierTotal, BorderLayout.SOUTH);
        sidebar.add(sales, BorderLayout.CENTER);
        body.add(sidebar, BorderLayout.EAST);
        panel.add(body, BorderLayout.CENTER);

        // --- Action listeners ---

        btnAdd.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    int pages = Integer.parseInt(tfPages.getText().trim());
                    if (pages <= 0) {
                        err("Enter a valid number of pages!");
                        return;
                    }

                    String[] item = backend.addOrderItem(selectedService[0], selectedPaper[0], pages);
                    orderModel.addRow(new Object[] { item[0], item[1], Integer.parseInt(item[2]), "Php " + item[3] });
                    updateOrderTotal();
                    tfPages.setText("1");

                } catch (NumberFormatException x) {
                    err("Enter a valid number!");
                } catch (IllegalArgumentException x) {
                    err(x.getMessage());
                }
            }
        });

        btnClear.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                backend.clearOrder();
                orderModel.setRowCount(0);
                updateOrderTotal();
            }
        });

        btnCheckout.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (backend.isOrderEmpty()) {
                    err("No items in order!");
                    return;
                }
                double cash;
                try {
                    cash = Double.parseDouble(tfCash.getText().trim());
                } catch (NumberFormatException x) {
                    err("Please enter a valid cash amount!");
                    return;
                }
                try {
                    PrintCalc.Payment payment = backend.checkout(cash);
                    showReceipt(payment.date(), payment.time(), payment.total(), payment.cash(), payment.change());
                } catch (IllegalArgumentException | IllegalStateException x) {
                    err(x.getMessage());
                    return;
                }

                backend.clearOrder();
                orderModel.setRowCount(0);
                updateOrderTotal();
                tfCash.setText("");
                refreshCashierSales();
            }
        });

        return panel;
    }

    void updateOrderTotal() {
        lblOrderTotal.setText("Total: Php " + String.format("%.2f", backend.orderTotal()));
    }

    void refreshCashierSales() {
        cashierSalesModel.setRowCount(0);
        String today = LocalDate.now().toString();
        double gt = 0;
        for (String[] s : backend.sales()) {
            if (s[0].equals(today)) {
                cashierSalesModel.addRow(new Object[] { s[1], s[2], s[3], "Php " + s[5] });
                gt += Double.parseDouble(s[5]);
            }
        }
        lblCashierTotal.setText("Total: Php " + String.format("%.2f", gt));
    }

    // ===================== INVENTORY LOGIC =====================

    int getPaperCount(String type) {
        return backend.getPaperCount(type);
    }

    void saveDailyReport() {
        try {
            ok(backend.saveDailyReport());
        } catch (Exception e) {
            err("Error: " + e.getMessage());
        }
    }

    // ===================== UI HELPERS =====================

    /** A lightweight Swing surface; no external look-and-feel or image files required. */
    static class Surface extends JPanel {
        Surface(LayoutManager layout, Color background) {
            super(layout);
            setBackground(background);
            setOpaque(false);
        }

        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getBackground());
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
            g.setColor(getBackground().equals(NAVY) ? new Color(255, 255, 255, 20) : LINE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    JPanel brandLockup(boolean light) {
        JPanel lockup = new JPanel(new BorderLayout(12, 0));
        lockup.setOpaque(false);
        JLabel mark = new JLabel("", new PrintCalcLogo(46), SwingConstants.CENTER);
        mark.getAccessibleContext().setAccessibleName("PrintCalc logo");
        lockup.add(mark, BorderLayout.WEST);
        JPanel words = new JPanel();
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.setOpaque(false);
        words.add(label("PrintCalc", new Font("Segoe UI", Font.BOLD, 25), light ? Color.WHITE : TEXT));
        words.add(Box.createVerticalStrut(3));
        words.add(label("Printing made simple", new Font("Segoe UI", Font.BOLD, 10),
                light ? new Color(172, 207, 255) : DIM));
        for (Component c : words.getComponents()) {
            if (c instanceof JComponent) ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        lockup.add(words, BorderLayout.CENTER);
        return lockup;
    }

    /** Decorative stationery drawn as vectors to stay crisp at Windows display scaling. */
    static class PaperArtwork implements Icon {
        public int getIconWidth() { return 340; }
        public int getIconHeight() { return 174; }
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(255, 255, 255, 22));
            for (int dx = 14; dx < 330; dx += 24) {
                for (int dy = 12; dy < 165; dy += 24) g.fillOval(dx, dy, 3, 3);
            }
            g.rotate(-0.12, 142, 84);
            g.setColor(new Color(112, 165, 234));
            g.fillRoundRect(68, 16, 160, 138, 14, 14);
            g.rotate(0.12, 142, 84);
            g.rotate(0.07, 172, 86);
            g.setColor(new Color(249, 252, 255));
            g.fillRoundRect(100, 8, 160, 148, 14, 14);
            g.setColor(NAVY);
            g.setFont(new Font("Segoe UI", Font.BOLD, 13));
            g.drawString("A good day, on paper.", 116, 39);
            g.setColor(new Color(216, 229, 249));
            g.fillRoundRect(116, 54, 120, 5, 4, 4);
            g.fillRoundRect(116, 68, 95, 5, 4, 4);
            g.fillRoundRect(116, 82, 110, 5, 4, 4);
            g.setColor(LIGHT_BLUE);
            g.fillRoundRect(116, 103, 128, 34, 8, 8);
            g.setColor(ACCENT);
            g.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g.drawString("PRINT. COUNT. DONE.", 125, 125);
            g.rotate(-0.07, 172, 86);
            new PrintCalcLogo(60).paintIcon(c, g, 54, 103);
            g.dispose();
        }
    }

    JToggleButton choiceCard(String text, String name) {
        JToggleButton button = new JToggleButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getBackground());
                g.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 22, 22);
                g.dispose();
                super.paintComponent(graphics);
            }

            @Override
            protected void paintBorder(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(isSelected() || isFocusOwner() ? ACCENT : LINE);
                g.setStroke(new BasicStroke(isSelected() || isFocusOwner() ? 2f : 1f));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 22, 22);
                if (isSelected()) {
                    g.setColor(ACCENT);
                    g.fillRoundRect(8, getHeight() / 2 - 9, 3, 18, 3, 3);
                }
                g.dispose();
            }
        };
        button.setName(name);
        button.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        button.setRolloverEnabled(true);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Runnable style = () -> {
            button.setBackground(button.isSelected() ? LIGHT_BLUE : button.getModel().isRollover() ? new Color(235, 243, 255) : BG_INPUT);
            button.setForeground(button.isSelected() ? ACCENT : TEXT);
            button.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            button.repaint();
        };
        button.addItemListener(e -> style.run());
        button.getModel().addChangeListener(e -> style.run());
        button.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { button.repaint(); }
            public void focusLost(FocusEvent e) { button.repaint(); }
        });
        style.run();
        return button;
    }

    void adjustQuantity(JTextField field, int amount) {
        try {
            int current = Integer.parseInt(field.getText().trim());
            field.setText(String.valueOf(Math.max(1L, Math.min(Integer.MAX_VALUE, (long) current + amount))));
        } catch (NumberFormatException e) {
            field.setText("1");
        }
    }

    JPanel uiCard(String title) {
        JPanel card = new Surface(new BorderLayout(0, 14), BG_CARD);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.add(label(title, new Font("Segoe UI", Font.BOLD, 18), TEXT), BorderLayout.NORTH);
        return card;
    }

    void addFormRow(JPanel form, int row, String caption, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 12, 18);
        JLabel fieldLabel = label("<html>" + caption + "</html>", new Font("Segoe UI", Font.PLAIN, 13), DIM);
        fieldLabel.setPreferredSize(new Dimension(145, 40));
        fieldLabel.setMinimumSize(new Dimension(145, 40));
        form.add(fieldLabel, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 12, 0);
        field.setPreferredSize(new Dimension(260, 40));
        form.add(field, c);
    }

    JScrollPane tableScroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(BG_CARD);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(38);
        return scroll;
    }

    JPanel makeTopBar(String text, Color accent, ActionListener logoutAction) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_CARD);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(16, 26, 16, 26)));

        bar.add(brandLockup(false), BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        right.setOpaque(false);
        String role = text.contains("Administration") ? "Administration" : "Cashier workspace";
        JLabel roleLabel = label(role, new Font("Segoe UI", Font.BOLD, 13), ACCENT);
        roleLabel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        right.add(roleLabel);
        right.add(label(LocalDate.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH)),
                new Font("Segoe UI", Font.PLAIN, 12), DIM));
        final JButton btn = makeButton("Logout", DIM);
        btn.setPreferredSize(new Dimension(92, 38));
        btn.addActionListener(logoutAction);
        right.add(btn);
        bar.add(right, BorderLayout.EAST);

        return bar;
    }

    JLabel label(String text, Font font, Color fg) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(fg);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, l.getPreferredSize().height));
        return l;
    }

    JTextField makeField() {
        JTextField f = new JTextField();
        styleField(f);
        return f;
    }

    void styleField(JTextField f) {
        f.setBackground(BG_INPUT);
        f.setForeground(TEXT);
        f.setCaretColor(TEXT);
        f.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        f.setBorder(BorderFactory.createCompoundBorder(
                new AbstractBorder() {
                    public Insets getBorderInsets(Component c) { return new Insets(1, 1, 1, 1); }
                    public Insets getBorderInsets(Component c, Insets insets) { insets.set(1, 1, 1, 1); return insets; }
                    public void paintBorder(Component c, Graphics graphics, int x, int y, int w, int h) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(c.hasFocus() ? ACCENT : LINE);
                        g.drawRoundRect(x, y, w - 1, h - 1, 8, 8);
                        g.dispose();
                    }
                },
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { f.repaint(); }
            public void focusLost(FocusEvent e) { f.repaint(); }
        });
    }

    JComboBox<String> combo(String[] items) {
        JComboBox<String> cb = new JComboBox<>(items);
        cb.setBackground(Color.WHITE);
        cb.setForeground(Color.BLACK);
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cb.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            protected JButton createArrowButton() {
                JButton arrow = new javax.swing.plaf.basic.BasicArrowButton(SwingConstants.SOUTH,
                        BG_INPUT, BG_INPUT, DIM, BG_INPUT);
                arrow.setBorder(BorderFactory.createEmptyBorder());
                return arrow;
            }
        });
        cb.setBorder(BorderFactory.createLineBorder(LINE));
        cb.setRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel,
                    boolean focus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, sel, focus);
                lbl.setBackground(sel ? ACCENT : BG_INPUT);
                lbl.setForeground(sel ? Color.WHITE : TEXT);
                lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                lbl.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return lbl;
            }
        });
        return cb;
    }

    JButton makeButton(String text, final Color color) {
        final boolean soft = color.equals(DIM);
        final Color base = soft ? new Color(233, 242, 255) : color;
        final JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getModel().isPressed() ? getBackground().darker() : getBackground());
                g.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);
                if (isFocusOwner()) {
                    g.setColor(soft ? ACCENT : new Color(173, 211, 255));
                    g.setStroke(new BasicStroke(2f));
                    g.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 9, 9);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(soft ? TEXT : Color.WHITE);
        b.setBackground(base);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                b.setBackground(base.darker());
            }

            public void mouseExited(MouseEvent e) {
                b.setBackground(base);
            }
        });
        b.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { b.repaint(); }
            public void focusLost(FocusEvent e) { b.repaint(); }
        });
        return b;
    }

    JTable makeTable(DefaultTableModel model) {
        JTable t = new JTable(model) {
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (getRowCount() == 0 && getHeight() >= 74) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    String title = (String) getClientProperty("emptyTitle");
                    String hint = (String) getClientProperty("emptyHint");
                    if (title != null) {
                        int y = Math.max(30, getHeight() / 2 - 4);
                        g.setFont(new Font("Segoe UI", Font.BOLD, 13));
                        g.setColor(DIM);
                        g.drawString(title, Math.max(12, (getWidth() - g.getFontMetrics().stringWidth(title)) / 2), y);
                        if (hint != null && getWidth() > g.getFontMetrics().stringWidth(hint) + 24) {
                            g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                            g.drawString(hint, (getWidth() - g.getFontMetrics().stringWidth(hint)) / 2, y + 22);
                        }
                    }
                    g.dispose();
                }
            }
        };
        t.setBackground(new Color(255, 255, 255));
        t.setForeground(TEXT);
        t.setGridColor(LINE);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setRowHeight(38);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(false);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setPreferredSize(new Dimension(0, 36));
        t.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer padded = new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setBackground(selected ? ACCENT : (row % 2 == 0 ? BG_CARD : BG_INPUT));
                setForeground(selected ? Color.WHITE : TEXT);
                setHorizontalAlignment(column == table.getColumnCount() - 1 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return this;
            }
        };
        t.setDefaultRenderer(Object.class, padded);
        t.setDefaultRenderer(Number.class, padded);
        t.setSelectionBackground(ACCENT);
        t.setSelectionForeground(Color.WHITE);
        t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                setBackground(BG_INPUT);
                setForeground(DIM);
                setFont(new Font("Segoe UI", Font.BOLD, 11));
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(column == table.getColumnCount() - 1 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return this;
            }
        });
        t.getTableHeader().setBackground(BG_INPUT);
        t.getTableHeader().setForeground(CYAN);
        t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        return t;
    }

    String receiptText(String date, String time, double total, double cash, double change) {
        return receiptPageText(date, time, total, cash, change, backend.orderItems());
    }

    String receiptPageText(String date, String time, double total, double cash, double change,
            java.util.List<String[]> items) {
        String rule = "------------------------------------------\n";
        StringBuilder receipt = new StringBuilder();
        receipt.append("                PRINTCALC\n");
        receipt.append("             PRINTING SERVICES\n");
        receipt.append("               SALES RECEIPT\n\n");
        receipt.append(date).append("  ").append(time).append("\n");
        receipt.append(rule);
        receipt.append(String.format("%-30s %11s%n", "ITEM / QUANTITY", "AMOUNT"));
        receipt.append(rule);
        for (String[] item : items) {
            receipt.append(item[0]).append(" / ").append(item[1]).append("\n");
            receipt.append(String.format("  %-28s %11s%n", item[2] + " page(s)",
                    String.format("Php %.2f", Double.parseDouble(item[3]))));
        }
        receipt.append(rule);
        receipt.append(String.format("%-22s %19s%n", "TOTAL", String.format("Php %.2f", total)));
        receipt.append(String.format("%-22s %19s%n", "Cash received", String.format("Php %.2f", cash)));
        receipt.append(String.format("%-22s %19s%n", "CHANGE", String.format("Php %.2f", change)));
        receipt.append(rule);
        receipt.append("          Thank you for your order!\n");
        receipt.append("             Please come again.\n");
        return receipt.toString();
    }

    void showReceipt(String date, String time, double total, double cash, double change) {
        JDialog dialog = new JDialog(this, "Sales receipt", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(BG_PAGE);
        content.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        // One continuous receipt, sized to its contents rather than a fixed item viewport.
        JTextArea receipt = new JTextArea(receiptText(date, time, total, cash, change));
        receipt.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        receipt.setForeground(new Color(32, 32, 32));
        receipt.setBackground(Color.WHITE);
        receipt.setEditable(false);
        receipt.setFocusable(false);
        receipt.setLineWrap(false);
        receipt.setMargin(new Insets(24, 22, 24, 22));
        JPanel paper = new JPanel(new BorderLayout());
        paper.setBackground(Color.WHITE);
        paper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 1, 3, 2, new Color(200, 204, 210)),
                BorderFactory.createEmptyBorder(0, 0, 0, 0)));
        paper.add(receipt, BorderLayout.CENTER);
        JPanel receiptBrand = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 16));
        receiptBrand.setBackground(Color.WHITE);
        receiptBrand.add(new JLabel("", new PrintCalcLogo(48), SwingConstants.CENTER));
        paper.add(receiptBrand, BorderLayout.NORTH);
        // Scroll the complete paper, including its header and payment summary.
        JScrollPane receiptScroll = new JScrollPane(paper, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        receiptScroll.setBorder(BorderFactory.createEmptyBorder());
        receiptScroll.getViewport().setBackground(Color.WHITE);
        receiptScroll.getVerticalScrollBar().setUnitIncrement(24);
        receiptScroll.setWheelScrollingEnabled(true);
        content.add(receiptScroll, BorderLayout.CENTER);
        JButton close = makeButton("Done", ACCENT);
        close.setPreferredSize(new Dimension(0, 44));
        close.addActionListener(e -> dialog.dispose());
        content.add(close, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.pack();
        Rectangle screen = getGraphicsConfiguration().getBounds();
        Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        int availableHeight = screen.height - screenInsets.top - screenInsets.bottom - 40;
        int receiptWidth = dialog.getWidth() + receiptScroll.getVerticalScrollBar().getPreferredSize().width;
        dialog.setSize(receiptWidth, Math.min(dialog.getHeight(), availableHeight));
        receipt.setCaretPosition(0);
        receiptScroll.getViewport().setViewPosition(new Point(0, 0));
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.getRootPane().setDefaultButton(close);
        dialog.setVisible(true);
    }

    void ok(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    void err(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    static void configureTheme() {
        UIManager.put("TabbedPane.selected", BG_CARD);
        UIManager.put("TabbedPane.contentAreaColor", BG_CARD);
        UIManager.put("TabbedPane.tabInsets", new Insets(12, 20, 12, 20));
        UIManager.put("Panel.background", BG_PAGE);
        UIManager.put("OptionPane.background", BG_PAGE);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Label.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Button.font", new Font("Segoe UI", Font.BOLD, 13));
        UIManager.put("ComboBox.selectionBackground", ACCENT);
        UIManager.put("ComboBox.selectionForeground", Color.WHITE);
        UIManager.put("ScrollBar.width", 10);
    }

    public static void launch(PrintCalc backend) {
        SwingUtilities.invokeLater(() -> new PrintCalcUI(backend).setVisible(true));
    }
}

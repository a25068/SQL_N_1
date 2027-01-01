import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class App {
    private static String currentUser = "Guest";
    private static String currentRole = "GUEST";
    private static String currentFullName = "Guest";

    @FunctionalInterface
    interface PanelSupplier {
        Component get() throws Exception;
    }

    public static void main(String[] args) {
        DatabaseHelper.initDatabase();
        initRoleAccountsInDatabase();
        SwingUtilities.invokeLater(App::buildMainWindow);
    }

    private static void initRoleAccountsInDatabase() {
        try (Connection conn = DatabaseHelper.getConnection();
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users (username TEXT PRIMARY KEY, password TEXT, role TEXT, full_name TEXT, phone TEXT, created_by TEXT, points INTEGER DEFAULT 0, status TEXT DEFAULT 'Active')");
            try { st.execute("ALTER TABLE users ADD COLUMN phone TEXT"); } catch (Exception ignored) {}
            try { st.execute("ALTER TABLE users ADD COLUMN points INTEGER DEFAULT 0"); } catch (Exception ignored) {}
            try { st.execute("ALTER TABLE users ADD COLUMN created_by TEXT"); } catch (Exception ignored) {}
            st.execute("CREATE TABLE IF NOT EXISTS app_settings (setting_key TEXT PRIMARY KEY, setting_value TEXT)");

            st.execute("CREATE TABLE IF NOT EXISTS orders (" +
                    "order_id TEXT PRIMARY KEY, " +
                    "customer_username TEXT, " +
                    "customer_name TEXT, " +
                    "order_date TEXT, " +
                    "items_summary TEXT, " +
                    "total_amount REAL, " +
                    "payment_method TEXT, " +
                    "status TEXT DEFAULT 'COMPLETED', " +
                    "return_reason TEXT, " +
                    "FOREIGN KEY (customer_username) REFERENCES users(username) ON UPDATE CASCADE ON DELETE SET NULL)");

            st.execute("DELETE FROM users WHERE username IN ('kho', 'banhang')");
            ResultSet rsSeeded = st.executeQuery("SELECT setting_value FROM app_settings WHERE setting_key='staff_accounts_seeded'");
            boolean staffAccountsSeeded = rsSeeded.next() && "1".equals(rsSeeded.getString(1));
            rsSeeded.close();
            if (!staffAccountsSeeded) {
                st.execute("INSERT OR IGNORE INTO users (username, password, role, full_name, phone) VALUES ('admin', '123456', 'ADMIN', 'Store Administrator', '0900000001')");
                st.execute("INSERT OR IGNORE INTO users (username, password, role, full_name, phone) VALUES ('warehouse', '234567', 'WAREHOUSE', 'Warehouse Manager', '0900000002')");
                st.execute("INSERT OR IGNORE INTO users (username, password, role, full_name, phone) VALUES ('sales', '345678', 'STAFF_MGR', 'Sales Manager', '0900000003')");
                st.execute("INSERT OR REPLACE INTO app_settings (setting_key, setting_value) VALUES ('staff_accounts_seeded', '1')");
            }
            seedCustomerIfPhoneMissing(conn, "khach1", "123456", "Nguyen Van A", "0912345678", null);
            seedCustomerIfPhoneMissing(conn, "khach_inactive", "123456", "Tran Thi B (Inactive)",
                    "0988777666", "Store Administrator");

            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM orders");
            if (rs.next() && rs.getInt(1) == 0) {
                st.execute("INSERT INTO orders (order_id, customer_username, customer_name, order_date, items_summary, total_amount, payment_method, status, return_reason) " +
                        "VALUES ('ORD-20261127-001', 'khach1', 'Nguyen Van A', '2026-11-27 08:30', 'Australian Beef Sliced (x1), Dalat Cabbage (x2)', 145000, 'MoMo E-Wallet', 'COMPLETED', '')");
            }
        } catch (Exception ignored) {}
    }

    private static void seedCustomerIfPhoneMissing(Connection conn, String username, String password,
                                                   String fullName, String phone, String createdBy) throws SQLException {
        try (PreparedStatement find = conn.prepareStatement(
                "SELECT 1 FROM users WHERE UPPER(role) = 'CUSTOMER' AND TRIM(phone) = ? LIMIT 1")) {
            find.setString(1, phone);
            try (ResultSet rs = find.executeQuery()) {
                if (rs.next()) return;
            }
        }
        String sql = "INSERT OR IGNORE INTO users (username, password, role, full_name, phone, created_by) " +
                "VALUES (?, ?, 'CUSTOMER', ?, ?, ?)";
        try (PreparedStatement insert = conn.prepareStatement(sql)) {
            insert.setString(1, username);
            insert.setString(2, password);
            insert.setString(3, fullName);
            insert.setString(4, phone);
            insert.setString(5, createdBy);
            insert.executeUpdate();
        }
    }

    private static boolean isStaffOrAdminRole(String role) {
        if (role == null) return false;
        String r = role.toUpperCase().trim();
        return "ADMIN".equals(r) || "WAREHOUSE".equals(r) || "STAFF_MGR".equals(r) || "STAFF".equals(r) || "SALES".equals(r);
    }

    private static void buildMainWindow() {
        JFrame mainFrame = new JFrame("Bach Hoa XANH.com - Storefront & Inventory Management System (SIMS)");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setSize(1280, 780);
        mainFrame.setLocationRelativeTo(null);
        mainFrame.setLayout(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(0, 136, 72));
        headerPanel.setPreferredSize(new Dimension(0, 72));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));

        JPanel logoSection = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        logoSection.setOpaque(false);

        JPanel logoPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int sz = Math.min(getWidth(), getHeight());
                double s = sz / 64.0;
                g2.setColor(new Color(255, 222, 0));
                g2.fillOval(0, 0, sz - 1, sz - 1);
                g2.setColor(new Color(30, 30, 30));
                g2.fillOval((int)Math.round(35 * s), (int)Math.round(11 * s), Math.max(2, (int)Math.round(9 * s)), Math.max(2, (int)Math.round(9 * s)));
                int[][] runnerBlocks = {{46,17},{27,22},{34,22},{41,22},{21,28},{33,28},{27,35},{36,35},{21,42},{41,42},{16,48},{44,48}};
                int bSize = Math.max(2, (int)Math.round(5.5 * s));
                for (int[] b : runnerBlocks) {
                    g2.fillRect((int)Math.round(b[0] * s), (int)Math.round(b[1] * s), bSize, bSize);
                }
                g2.dispose();
            }
        };
        logoPanel.setPreferredSize(new Dimension(44, 44));
        logoPanel.setOpaque(false);
        logoSection.add(logoPanel);

        JPanel brandText = new JPanel(new GridLayout(2, 1, 0, 2));
        brandText.setOpaque(false);
        JLabel lblBrand = new JLabel("<html><b style='color:white; font-size:16px;'>Bach Hoa </b><b style='color:#FFDE00; font-size:17px; font-style:italic;'>XANH</b><b style='color:#FFDE00; font-size:12px;'>.com</b></html>");
        JLabel lblSlogan = new JLabel("Local Supermarket, Everyday Low Prices");
        lblSlogan.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblSlogan.setForeground(new Color(230, 255, 240));
        brandText.add(lblBrand);
        brandText.add(lblSlogan);
        logoSection.add(brandText);
        headerPanel.add(logoSection, BorderLayout.WEST);

        JPanel navRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        navRight.setOpaque(false);

        CardLayout cardLayout = new CardLayout();
        JPanel contentCards = new JPanel(cardLayout);

        JTabbedPane adminTabs = new JTabbedPane();
        adminTabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JPanel adminSidebarHost = new JPanel(new BorderLayout());

        JButton btnStore = new JButton("Welcome, Guest");
        JButton btnMyOrders = new JButton("My Orders & Returns");
        JButton btnAdmin = new JButton("Admin Management");
        JButton btnSignIn = new JButton("Sign In");

        styleNavButton(btnStore, true);
        styleNavButton(btnMyOrders, false);
        styleNavButton(btnAdmin, false);
        styleNavButton(btnSignIn, false);
        btnMyOrders.setVisible(false);
        btnAdmin.setVisible(false);

        final CustomerShopPanel[] shopRef = new CustomerShopPanel[1];
        Runnable syncAuthStateToHeader = () -> {
            if (!"GUEST".equals(currentRole)) {
                btnSignIn.setText("Sign Out");
                boolean isStaff = isStaffOrAdminRole(currentRole);
                btnMyOrders.setVisible("CUSTOMER".equalsIgnoreCase(currentRole));

                if (isStaff) {
                    btnStore.setText("View Storefront");
                    btnAdmin.setText("ADMIN".equalsIgnoreCase(currentRole) ? "Admin Management" : "Staff Workspace");
                    btnAdmin.setVisible(true);
                    switchTab(cardLayout, contentCards, "ADMIN", btnAdmin, btnStore);

                    if (shopRef[0] != null) shopRef[0].logoutUser();
                    try {
                        applyRolePermissions(adminTabs, currentRole, shopRef[0]);
                        adminSidebarHost.removeAll();
                        adminSidebarHost.add(buildAdminSidebarLayout(adminTabs), BorderLayout.CENTER);
                        adminSidebarHost.revalidate();
                        adminSidebarHost.repaint();
                    } catch (Throwable ex) {
                        ex.printStackTrace();
                    }
                } else {
                    btnStore.setText("Welcome, " + currentFullName);
                    if (shopRef[0] != null) shopRef[0].setAuthenticatedUser(currentUser, currentFullName);
                    btnAdmin.setVisible(false);
                    switchTab(cardLayout, contentCards, "SHOP", btnStore, btnAdmin);
                }
                navRight.revalidate();
                navRight.repaint();
            }
        };

        CustomerShopPanel shopPanel = new CustomerShopPanel(
            null,
            "Guest Customer",
            "Online Self-Service",
            () -> {
                if (isStaffOrAdminRole(currentRole)) {
                    JOptionPane.showMessageDialog(
                        mainFrame,
                        "Admin / Staff accounts are not allowed to make purchases!",
                        "Purchase Not Allowed",
                        JOptionPane.WARNING_MESSAGE
                    );
                    return null;
                }
                String[] creds = promptLogin(mainFrame);
                if (creds != null) {
                    currentUser = creds[0];
                    currentRole = creds[1];
                    currentFullName = creds[2];
                    syncAuthStateToHeader.run();
                }
                return creds;
            },
            () -> {}
        );
        shopRef[0] = shopPanel;

        contentCards.add(shopPanel, "SHOP");
        contentCards.add(adminSidebarHost, "ADMIN");

        btnStore.addActionListener(e -> {
            shopPanel.loadRecipeConfig();
            shopPanel.rebuildVideoCards();
            switchTab(cardLayout, contentCards, "SHOP", btnStore, btnAdmin);
        });

        btnMyOrders.addActionListener(e -> showCustomerOrderHistoryDialog(mainFrame, currentUser));

        btnAdmin.addActionListener(e -> switchTab(cardLayout, contentCards, "ADMIN", btnAdmin, btnStore));

        btnSignIn.addActionListener(e -> {
            if ("GUEST".equals(currentRole)) {
                String[] creds = promptLogin(mainFrame);
                if (creds != null) {
                    currentUser = creds[0];
                    currentRole = creds[1];
                    currentFullName = creds[2];
                    syncAuthStateToHeader.run();
                }
            } else {
                currentUser = "Guest";
                currentRole = "GUEST";
                currentFullName = "Guest";
                adminTabs.removeAll();
                adminSidebarHost.removeAll();
                btnSignIn.setText("Sign In");
                btnStore.setText("Welcome, Guest");
                btnMyOrders.setVisible(false);
                btnAdmin.setVisible(false);
                shopPanel.logoutUser();
                switchTab(cardLayout, contentCards, "SHOP", btnStore, btnAdmin);
                navRight.revalidate();
                navRight.repaint();
            }
        });

        navRight.add(btnStore);
        navRight.add(btnMyOrders);
        navRight.add(btnAdmin);
        navRight.add(btnSignIn);
        headerPanel.add(navRight, BorderLayout.EAST);

        mainFrame.add(headerPanel, BorderLayout.NORTH);
        mainFrame.add(contentCards, BorderLayout.CENTER);
        mainFrame.add(buildBhxFooterBar(), BorderLayout.SOUTH);

        List<Image> bhxIcons = new ArrayList<>();
        for (int sz : new int[]{16, 24, 32, 48, 64, 128}) {
            BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double s = sz / 64.0;
            g2.setColor(new Color(255, 222, 0));
            g2.fillOval(0, 0, sz - 1, sz - 1);
            g2.setColor(new Color(30, 30, 30));
            g2.fillOval((int)Math.round(35 * s), (int)Math.round(11 * s), Math.max(2, (int)Math.round(9 * s)), Math.max(2, (int)Math.round(9 * s)));
            int[][] runnerBlocks = {{46,17},{27,22},{34,22},{41,22},{21,28},{33,28},{27,35},{36,35},{21,42},{41,42},{16,48},{44,48}};
            int bSize = Math.max(2, (int)Math.round(5.5 * s));
            for (int[] b : runnerBlocks) {
                g2.fillRect((int)Math.round(b[0] * s), (int)Math.round(b[1] * s), bSize, bSize);
            }
            g2.dispose();
            bhxIcons.add(img);
        }
        mainFrame.setIconImages(bhxIcons);
        mainFrame.setVisible(true);
    }

    private static JPanel buildAdminSidebarLayout(JTabbedPane sourceTabs) {
        JPanel container = new JPanel(new BorderLayout());

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Color.WHITE);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(220, 224, 228)));

        CardLayout cl = new CardLayout();
        JPanel contentPanel = new JPanel(cl);

        List<JButton> menuButtons = new ArrayList<>();
        int idxCounter = 0;

        while (sourceTabs.getTabCount() > 0) {
            String title = sourceTabs.getTitleAt(0);
            Component comp = sourceTabs.getComponentAt(0);
            sourceTabs.removeTabAt(0);

            String cardName = "CARD_" + idxCounter;
            contentPanel.add(comp, cardName);

            JButton btn = new JButton(title);
            btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setFocusPainted(false);
            btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(235, 238, 240)),
                new EmptyBorder(12, 16, 12, 12)
            ));
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            btn.setPreferredSize(new Dimension(260, 42));
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.setOpaque(true);

            styleSidebarBtn(btn, idxCounter == 0);
            menuButtons.add(btn);

            final int idx = idxCounter;
            btn.addActionListener(e -> {
                cl.show(contentPanel, cardName);
                for (int j = 0; j < menuButtons.size(); j++) {
                    styleSidebarBtn(menuButtons.get(j), j == idx);
                }
            });

            sidebar.add(btn);
            idxCounter++;
        }

        JScrollPane sidebarScroll = new JScrollPane(sidebar);
        sidebarScroll.setBorder(null);
        sidebarScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sidebarScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        sidebarScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel sidebarHeader = new JPanel(new BorderLayout());
        sidebarHeader.setBackground(new Color(0, 122, 61));
        sidebarHeader.setPreferredSize(new Dimension(265, 44));
        sidebarHeader.setBorder(new EmptyBorder(0, 10, 0, 6));

        String headerText = "ADMIN".equalsIgnoreCase(currentRole) ? "☰  ADMIN MENU" : "☰  STAFF WORKSPACE";
        JLabel lblMenuTitle = new JLabel(headerText);
        lblMenuTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblMenuTitle.setForeground(Color.WHITE);

        JButton btnToggle = new JButton("◄");
        btnToggle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnToggle.setForeground(new Color(0, 90, 43));
        btnToggle.setBackground(new Color(255, 212, 0));
        btnToggle.setFocusPainted(false);
        btnToggle.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        btnToggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnToggle.setToolTipText("Collapse menu");

        sidebarHeader.add(lblMenuTitle, BorderLayout.CENTER);
        sidebarHeader.add(btnToggle, BorderLayout.EAST);

        JPanel sidebarWrapper = new JPanel(new BorderLayout());
        sidebarWrapper.setPreferredSize(new Dimension(265, 0));
        sidebarWrapper.add(sidebarHeader, BorderLayout.NORTH);
        sidebarWrapper.add(sidebarScroll, BorderLayout.CENTER);

        final boolean[] isExpanded = {true};
        btnToggle.addActionListener(e -> {
            isExpanded[0] = !isExpanded[0];
            if (isExpanded[0]) {
                lblMenuTitle.setVisible(true);
                sidebarScroll.setVisible(true);
                btnToggle.setText("◄");
                btnToggle.setToolTipText("Collapse menu");
                sidebarHeader.setPreferredSize(new Dimension(265, 44));
                sidebarWrapper.setPreferredSize(new Dimension(265, 0));
            } else {
                lblMenuTitle.setVisible(false);
                sidebarScroll.setVisible(false);
                btnToggle.setText("►");
                btnToggle.setToolTipText("Expand menu");
                sidebarHeader.setPreferredSize(new Dimension(46, 44));
                sidebarWrapper.setPreferredSize(new Dimension(46, 0));
            }
            sidebarWrapper.revalidate();
            sidebarWrapper.repaint();
            container.revalidate();
            container.repaint();
        });

        container.add(sidebarWrapper, BorderLayout.WEST);
        container.add(contentPanel, BorderLayout.CENTER);
        return container;
    }

    private static void styleSidebarBtn(JButton btn, boolean active) {
        if (active) {
            btn.setBackground(new Color(232, 245, 238));
            btn.setForeground(new Color(0, 122, 61));
        } else {
            btn.setBackground(Color.WHITE);
            btn.setForeground(new Color(40, 48, 56));
        }
    }

    private static void safeAddTab(JTabbedPane tabs, String title, PanelSupplier supplier) {
        try {
            Component comp = supplier.get();
            boolean isWarehouse = title.toLowerCase().contains("warehouse")
                    || title.toLowerCase().contains("stock");
            enhancePanelTables(comp, isWarehouse);
            tabs.addTab(title, comp);
        } catch (Throwable ex) {
            ex.printStackTrace();
            JPanel err = new JPanel(new BorderLayout());
            err.add(new JLabel("<html><b style='color:red;'>Error loading " + title + ":</b> " + ex.getMessage() + "</html>", SwingConstants.CENTER), BorderLayout.CENTER);
            tabs.addTab(title, err);
        }
    }

    private static void enhancePanelTables(Component root, boolean highlightLowStock) {
        if (root == null) return;
        if (root instanceof JScrollPane) {
            JScrollPane sp = (JScrollPane) root;
            Component view = sp.getViewport().getView();
            if (view instanceof JTable) {
                JTable table = (JTable) view;
                if (highlightLowStock) {
                    applyLowStockRedHighlight(table);
                }
                attachSearchBarToScrollPane(sp, table);
                return;
            }
        }
        if (root instanceof Container) {
            Component[] children = ((Container) root).getComponents();
            for (Component child : children) {
                enhancePanelTables(child, highlightLowStock);
            }
        }
    }

    private static void attachSearchBarToScrollPane(JScrollPane sp, JTable table) {
        if (Boolean.TRUE.equals(sp.getClientProperty("searchAttached"))) return;
        Container parent = sp.getParent();
        if (parent == null) return;
        sp.putClientProperty("searchAttached", true);

        javax.swing.table.TableRowSorter<javax.swing.table.TableModel> sorter =
                new javax.swing.table.TableRowSorter<>(table.getModel());
        table.setRowSorter(sorter);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        searchBar.setBackground(new Color(244, 246, 249));
        JTextField txtSearch = new JTextField(22);
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JButton btnSearch = new JButton("Search");
        btnSearch.setBackground(new Color(0, 136, 72));
        btnSearch.setForeground(Color.WHITE);
        btnSearch.setFocusPainted(false);
        JButton btnClear = new JButton("Clear");
        btnClear.setFocusPainted(false);

        Runnable doFilter = () -> {
            String text = txtSearch.getText().trim();
            if (text.isEmpty()) {
                sorter.setRowFilter(null);
            } else {
                sorter.setRowFilter(javax.swing.RowFilter.regexFilter(
                        "(?i)" + java.util.regex.Pattern.quote(text)));
            }
        };

        btnSearch.addActionListener(e -> doFilter.run());
        txtSearch.addActionListener(e -> doFilter.run());
        txtSearch.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                doFilter.run();
            }
        });
        btnClear.addActionListener(e -> {
            txtSearch.setText("");
            sorter.setRowFilter(null);
        });

        searchBar.add(new JLabel("Search:"));
        searchBar.add(txtSearch);
        searchBar.add(btnSearch);
        searchBar.add(btnClear);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(searchBar, BorderLayout.NORTH);

        LayoutManager lm = parent.getLayout();
        if (lm instanceof BorderLayout) {
            Object constraint = ((BorderLayout) lm).getConstraints(sp);
            parent.remove(sp);
            wrapper.add(sp, BorderLayout.CENTER);
            parent.add(wrapper, constraint != null ? constraint : BorderLayout.CENTER);
        } else {
            int idx = java.util.Arrays.asList(parent.getComponents()).indexOf(sp);
            parent.remove(sp);
            wrapper.add(sp, BorderLayout.CENTER);
            parent.add(wrapper, idx);
        }
        parent.revalidate();
        parent.repaint();
    }

    private static void applyLowStockRedHighlight(JTable table) {
        final int lowStockThreshold = 25;

        javax.swing.table.DefaultTableCellRenderer lowStockRenderer =
                new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    boolean isLowStock = false;
                    int modelRow = tbl.convertRowIndexToModel(row);
                    for (int col = 0; col < tbl.getModel().getColumnCount(); col++) {
                        String colName = tbl.getModel().getColumnName(col).toLowerCase();
                        if (colName.contains("remaining") || colName.contains("current stock")
                                || colName.contains("qty") || colName.contains("quantity")
                                || colName.contains("stock")) {
                            Object cellVal = tbl.getModel().getValueAt(modelRow, col);
                            if (cellVal != null) {
                                String numStr = cellVal.toString().trim().replaceAll("[^0-9.-]", "");
                                if (!numStr.isEmpty()) {
                                    try {
                                        double qty = Double.parseDouble(numStr);
                                        if (qty < lowStockThreshold) {
                                            isLowStock = true;
                                            break;
                                        }
                                    } catch (NumberFormatException ignored) {}
                                }
                            }
                        }
                    }
                    if (isLowStock) {
                        c.setBackground(new Color(254, 226, 226));
                        c.setForeground(new Color(185, 28, 28));
                    } else {
                        c.setBackground(Color.WHITE);
                        c.setForeground(Color.BLACK);
                    }
                }
                return c;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(lowStockRenderer);
        }
    }

    private static void styleNavButton(JButton btn, boolean active) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(185, 36));
        if (active) {
            btn.setBackground(new Color(255, 212, 0));
            btn.setForeground(new Color(0, 90, 43));
        } else {
            btn.setBackground(new Color(0, 114, 54));
            btn.setForeground(Color.WHITE);
        }
    }

    private static void switchTab(CardLayout layout, JPanel cards, String name, JButton activeBtn, JButton inactiveBtn) {
        layout.show(cards, name);
        styleNavButton(activeBtn, true);
        styleNavButton(inactiveBtn, false);
    }

    private static void applyRolePermissions(JTabbedPane adminTabs, String role, CustomerShopPanel shopPanel) {
        adminTabs.removeAll();
        String r = (role == null) ? "" : role.toUpperCase().trim();

        if ("ADMIN".equals(r)) {
            safeAddTab(adminTabs, "ModuleProductPromo", ModuleProductPromoPanel::new);
            safeAddTab(adminTabs, "ModuleSalesRevenue", ModuleSalesRevenuePanel::new);
            safeAddTab(adminTabs, "End-of-Shift Report", App::buildEndOfShiftReportPanel);
            safeAddTab(adminTabs, "Purchase History & Returns", () -> buildOrderAndReturnsPanel(null));
            safeAddTab(adminTabs, "Charts (Bar & Pie)", ModuleChartsPanel::new);
            safeAddTab(adminTabs, "Staff & Customer Management", ModuleStaffCustomerChartPanel::new);
            safeAddTab(adminTabs, "Staff Accounts & Passwords", App::buildSystemAccountsPanel);
            safeAddTab(adminTabs, "ModuleWarehouse", ModuleWarehousePanel::new);
            safeAddTab(adminTabs, "Video", () -> buildAdminVideoManagerPanel(shopPanel));
        } else if ("WAREHOUSE".equals(r)) {
            safeAddTab(adminTabs, "ModuleProductPromo", ModuleProductPromoPanel::new);
            safeAddTab(adminTabs, "Stock Inspection (ModuleWarehouse)", ModuleWarehousePanel::new);
            safeAddTab(adminTabs, "Add / Manage Customers", App::buildCustomerManagementPanel);
            safeAddTab(adminTabs, "End-of-Shift Report", App::buildEndOfShiftReportPanel);
        } else if ("STAFF_MGR".equals(r) || "STAFF".equals(r) || "SALES".equals(r)) {
            safeAddTab(adminTabs, "Add / Manage Customers", App::buildCustomerManagementPanel);
            safeAddTab(adminTabs, "Stock Inspection (ModuleWarehouse)", ModuleWarehousePanel::new);
            safeAddTab(adminTabs, "Promo Codes & Vouchers", ModuleProductPromoPanel::new);
            safeAddTab(adminTabs, "Purchase History & Returns", () -> buildOrderAndReturnsPanel(null));
            safeAddTab(adminTabs, "End-of-Shift Report", App::buildEndOfShiftReportPanel);
            safeAddTab(adminTabs, "Charts (Bar & Pie)", ModuleChartsPanel::new);
        }
    }

    private static JPanel buildEndOfShiftReportPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(new Color(244, 246, 249));
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel topBar = new JPanel(new BorderLayout(0, 8));
        topBar.setOpaque(false);
        JLabel lblHeader = new JLabel("<html><b style='font-size:16px; color:#005A2B;'>END-OF-SHIFT HANDOVER REPORT & CASH RECONCILIATION</b><br><span style='color:#555;'>Auto-calculates today's Cash (COD) vs Online revenue, reconciles cash drawer, and saves shift handover logs.</span></html>");
        topBar.add(lblHeader, BorderLayout.NORTH);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnGroup.setOpaque(false);

        JButton btnRefresh = new JButton("Refresh Today's Stats");
        btnRefresh.setBackground(new Color(100, 116, 139));
        btnRefresh.setForeground(Color.WHITE);
        btnRefresh.setFont(new Font("Segoe UI", Font.BOLD, 12));

        JButton btnCloseShift = new JButton("+ Submit End-of-Shift Report");
        btnCloseShift.setBackground(new Color(0, 136, 72));
        btnCloseShift.setForeground(Color.WHITE);
        btnCloseShift.setFont(new Font("Segoe UI", Font.BOLD, 13));

        btnGroup.add(btnRefresh);
        btnGroup.add(btnCloseShift);
        topBar.add(btnGroup, BorderLayout.SOUTH);
        panel.add(topBar, BorderLayout.NORTH);

        JPanel centerContainer = new JPanel(new BorderLayout(0, 12));
        centerContainer.setOpaque(false);

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 12, 0));
        kpiRow.setOpaque(false);
        kpiRow.setPreferredSize(new Dimension(0, 88));

        JLabel lblOrdersVal = new JLabel("0 Orders");
        JLabel lblCashVal = new JLabel("0 VND");
        JLabel lblOnlineVal = new JLabel("0 VND");
        JLabel lblTotalVal = new JLabel("0 VND");

        kpiRow.add(createShiftKpiCard("TODAY'S COMPLETED ORDERS", lblOrdersVal, new Color(0, 119, 182)));
        kpiRow.add(createShiftKpiCard("CASH IN DRAWER (COD)", lblCashVal, new Color(0, 136, 72)));
        kpiRow.add(createShiftKpiCard("E-WALLET / BANK / CARD", lblOnlineVal, new Color(123, 44, 191)));
        kpiRow.add(createShiftKpiCard("TOTAL SHIFT REVENUE", lblTotalVal, new Color(229, 25, 55)));

        centerContainer.add(kpiRow, BorderLayout.NORTH);

        DefaultTableModel reportModel = new DefaultTableModel(
            new String[]{"Report ID", "Date", "Shift", "Staff on Duty", "Orders", "Cash (COD)", "Online/Card", "Total Revenue", "Actual Cash Counted", "Cash Variance", "Handover Note", "Closed At"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable reportTable = new JTable(reportModel);
        reportTable.setRowHeight(30);
        reportTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        reportTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        reportTable.getTableHeader().setBackground(new Color(0, 114, 54));
        reportTable.getTableHeader().setForeground(Color.WHITE);
        centerContainer.add(new JScrollPane(reportTable), BorderLayout.CENTER);

        panel.add(centerContainer, BorderLayout.CENTER);

        Runnable reloadShiftData = () -> {
            double[] stats = DatabaseHelper.getTodayShiftMetrics();
            lblOrdersVal.setText((int) stats[0] + " Orders");
            lblCashVal.setText(String.format("%,.0f VND", stats[1]));
            lblOnlineVal.setText(String.format("%,.0f VND", stats[2]));
            lblTotalVal.setText(String.format("%,.0f VND", stats[3]));

            reportModel.setRowCount(0);
            for (Object[] row : DatabaseHelper.getEndOfShiftReports()) {
                reportModel.addRow(row);
            }
        };
        reloadShiftData.run();

        btnRefresh.addActionListener(e -> reloadShiftData.run());

        btnCloseShift.addActionListener(e -> {
            double[] stats = DatabaseHelper.getTodayShiftMetrics();
            int ordersCnt = (int) stats[0];
            double cashRev = stats[1];
            double onlineRev = stats[2];
            double totalRev = stats[3];

            JComboBox<String> cbShift = new JComboBox<>(new String[]{
                "Morning Shift (6AM - 2PM)",
                "Afternoon Shift (2PM - 10PM)",
                "Full Day / Office Shift (8AM - 5PM)"
            });
            JTextField txtStaff = new JTextField(currentFullName + " (" + currentUser + ")");
            JTextField txtActualCash = new JTextField(String.format("%.0f", cashRev));
            JTextField txtNote = new JTextField("Cash drawer balanced, stock checked, no issues.");

            Object[] form = {
                "Work Shift:", cbShift,
                "Staff Submitting Report:", txtStaff,
                "System Recorded Orders Today: " + ordersCnt + " orders",
                "System Cash Revenue (COD): " + String.format("%,.0f VND", cashRev),
                "System Online/Card Revenue: " + String.format("%,.0f VND", onlineRev),
                "System Total Revenue: " + String.format("%,.0f VND", totalRev),
                "Actual Cash Counted in Drawer (VND):", txtActualCash,
                "Shift Handover Note (Stock / Cash / Equipment):", txtNote
            };

            if (JOptionPane.showConfirmDialog(panel, form, "Confirm End-of-Shift Handover Report", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                try {
                    double actualCash = Double.parseDouble(txtActualCash.getText().trim().replaceAll("[^0-9.]", ""));
                    String shift = String.valueOf(cbShift.getSelectedItem());
                    String staff = txtStaff.getText().trim();
                    String note = txtNote.getText().trim();

                    if (DatabaseHelper.submitEndOfShiftReport(shift, staff, ordersCnt, cashRev, onlineRev, actualCash, note)) {
                        reloadShiftData.run();
                        double diff = actualCash - cashRev;
                        JOptionPane.showMessageDialog(panel,
                            "End-of-Shift Report Submitted Successfully!\n\n" +
                            "• Shift: " + shift + "\n" +
                            "• Staff: " + staff + "\n" +
                            "• Total Revenue: " + String.format("%,.0f VND", totalRev) + "\n" +
                            "• Actual Cash Counted: " + String.format("%,.0f VND", actualCash) + "\n" +
                            "• Cash Variance: " + (diff == 0 ? "0 VND (Balanced)" : String.format("%+,.0f VND", diff)),
                            "Shift Closed", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, "Invalid cash amount entered!");
                }
            }
        });

        return panel;
    }

    private static JPanel createShiftKpiCard(String title, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 4, 0, 0, accent),
            new EmptyBorder(10, 14, 10, 14)
        ));
        JLabel lblT = new JLabel(title);
        lblT.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblT.setForeground(new Color(100, 116, 139));

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        valueLabel.setForeground(accent);

        card.add(lblT, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private static void showCustomerOrderHistoryDialog(Component parent, String customerUsername) {
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "My Purchase History & Returns (" + customerUsername + ")", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(920, 520);
        dlg.setLocationRelativeTo(owner);
        dlg.setContentPane(buildOrderAndReturnsPanel(customerUsername));
        dlg.setVisible(true);
    }

    private static JPanel buildOrderAndReturnsPanel(String filterCustomerUsername) {
        boolean isCustomerView = (filterCustomerUsername != null);
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(244, 246, 249));
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel topBar = new JPanel(new BorderLayout(0, 8));
        topBar.setOpaque(false);
        String titleHtml = isCustomerView
            ? "<html><b style='font-size:16px; color:#005A2B;'>MY PURCHASE HISTORY & RETURNS</b><br><span style='color:#555;'>View your completed orders or submit a Return / Exchange request.</span></html>"
            : "<html><b style='font-size:16px; color:#005A2B;'>CUSTOMER PURCHASE HISTORY & RETURNS / REFUNDS</b><br><span style='color:#555;'>Track customer purchase history, process in-store returns/exchanges, and approve refunds.</span></html>";
        topBar.add(new JLabel(titleHtml), BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.setBackground(new Color(100, 116, 139));
        btnRefresh.setForeground(Color.WHITE);
        btnRefresh.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRefresh.setFocusPainted(false);

        JButton btnRequestReturn = new JButton("Request Return / Exchange");
        btnRequestReturn.setBackground(new Color(217, 119, 6));
        btnRequestReturn.setForeground(Color.WHITE);
        btnRequestReturn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRequestReturn.setFocusPainted(false);

        JButton btnApproveReturn = new JButton("Approve Return & Refund");
        btnApproveReturn.setBackground(new Color(0, 136, 72));
        btnApproveReturn.setForeground(Color.WHITE);
        btnApproveReturn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnApproveReturn.setFocusPainted(false);

        JButton btnRejectReturn = new JButton("Reject Return");
        btnRejectReturn.setBackground(new Color(220, 38, 38));
        btnRejectReturn.setForeground(Color.WHITE);
        btnRejectReturn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRejectReturn.setFocusPainted(false);

        actions.add(btnRefresh);
        actions.add(btnRequestReturn);
        if (!isCustomerView) {
            actions.add(btnApproveReturn);
            actions.add(btnRejectReturn);
        }
        topBar.add(actions, BorderLayout.SOUTH);
        panel.add(topBar, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(
            new String[]{"Order ID", "Customer", "Date & Time", "Purchased Items", "Total (VND)", "Payment", "Status", "Return / Exchange Note"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        Runnable loadOrders = () -> {
            model.setRowCount(0);
            try (Connection conn = DatabaseHelper.getConnection()) {
                String sql = isCustomerView
                    ? "SELECT order_id, customer_name, order_date, items_summary, total_amount, payment_method, status, return_reason FROM orders WHERE customer_username=? ORDER BY order_date DESC"
                    : "SELECT order_id, customer_name, order_date, items_summary, total_amount, payment_method, status, return_reason FROM orders ORDER BY order_date DESC";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    if (isCustomerView) ps.setString(1, filterCustomerUsername);
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        model.addRow(new Object[]{
                            rs.getString("order_id"),
                            rs.getString("customer_name"),
                            rs.getString("order_date"),
                            rs.getString("items_summary"),
                            String.format("%,.0f", rs.getDouble("total_amount")),
                            rs.getString("payment_method"),
                            rs.getString("status"),
                            rs.getString("return_reason") != null ? rs.getString("return_reason") : ""
                        });
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Database Error: " + ex.getMessage());
            }
        };
        loadOrders.run();

        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        btnRefresh.addActionListener(e -> loadOrders.run());

        btnRequestReturn.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select an order row to request a return or exchange!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String orderId = String.valueOf(model.getValueAt(row, 0));
            String currentStatus = String.valueOf(model.getValueAt(row, 6));
            if ("RETURNED_REFUNDED".equals(currentStatus)) {
                JOptionPane.showMessageDialog(panel, "This order has already been returned and refunded.");
                return;
            }
            JComboBox<String> cmbType = new JComboBox<>(new String[]{"Return & Full Refund", "Exchange for New Product"});
            JTextField txtReason = new JTextField();
            Object[] inputs = {
                "Order ID: " + orderId,
                "Request Type:", cmbType,
                "Reason (e.g. Damaged packaging, wrong item):", txtReason
            };
            if (JOptionPane.showConfirmDialog(panel, inputs, "Submit Return / Exchange Request", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                String reason = txtReason.getText().trim();
                if (reason.isEmpty()) {
                    JOptionPane.showMessageDialog(panel, "Please enter a return/exchange reason!");
                    return;
                }
                String fullNote = cmbType.getSelectedItem() + " - " + reason;
                try (Connection conn = DatabaseHelper.getConnection();
                     PreparedStatement ps = conn.prepareStatement("UPDATE orders SET status='RETURN_REQUESTED', return_reason=? WHERE order_id=?")) {
                    ps.setString(1, fullNote);
                    ps.setString(2, orderId);
                    ps.executeUpdate();
                    loadOrders.run();
                    JOptionPane.showMessageDialog(panel, "Return / Exchange request submitted for Order " + orderId + "!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, "SQL Error: " + ex.getMessage());
                }
            }
        });

        btnApproveReturn.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select an order row to approve return/refund!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String orderId = String.valueOf(model.getValueAt(row, 0));
            String oldNote = String.valueOf(model.getValueAt(row, 7));
            String updatedNote = oldNote.isEmpty() ? "Approved in-store return & refund" : oldNote + " [APPROVED]";
            try (Connection conn = DatabaseHelper.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE orders SET status='RETURNED_REFUNDED', return_reason=? WHERE order_id=?")) {
                ps.setString(1, updatedNote);
                ps.setString(2, orderId);
                ps.executeUpdate();
                loadOrders.run();
                JOptionPane.showMessageDialog(panel, "Order " + orderId + " marked as RETURNED & REFUNDED!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "SQL Error: " + ex.getMessage());
            }
        });

        btnRejectReturn.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select an order row to reject return!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String orderId = String.valueOf(model.getValueAt(row, 0));
            String reason = JOptionPane.showInputDialog(panel, "Enter rejection reason for Order " + orderId + ":");
            if (reason != null && !reason.trim().isEmpty()) {
                try (Connection conn = DatabaseHelper.getConnection();
                     PreparedStatement ps = conn.prepareStatement("UPDATE orders SET status='RETURN_REJECTED', return_reason=? WHERE order_id=?")) {
                    ps.setString(1, "Rejected: " + reason.trim());
                    ps.setString(2, orderId);
                    ps.executeUpdate();
                    loadOrders.run();
                    JOptionPane.showMessageDialog(panel, "Return request rejected for Order " + orderId + ".");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, "SQL Error: " + ex.getMessage());
                }
            }
        });

        return panel;
    }

    private static JPanel buildCustomerManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(244, 246, 249));
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel topBar = new JPanel(new BorderLayout(0, 8));
        topBar.setOpaque(false);
        JLabel lblHeader = new JLabel("<html><b style='font-size:16px; color:#005A2B;'>CUSTOMER ACCOUNTS MANAGEMENT</b><br><span style='color:#555;'>Register new walk-in customers, edit customer details, or remove member accounts.</span></html>");
        topBar.add(lblHeader, BorderLayout.NORTH);

        JPanel crudButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        crudButtons.setOpaque(false);

        JButton btnAdd = new JButton("+ Add Customer");
        btnAdd.setBackground(new Color(0, 136, 72));
        btnAdd.setForeground(Color.WHITE);
        btnAdd.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnAdd.setFocusPainted(false);

        JButton btnEdit = new JButton("Edit Customer");
        btnEdit.setBackground(new Color(0, 119, 182));
        btnEdit.setForeground(Color.WHITE);
        btnEdit.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnEdit.setFocusPainted(false);

        JButton btnDelete = new JButton("Delete Customer");
        btnDelete.setBackground(new Color(220, 38, 38));
        btnDelete.setForeground(Color.WHITE);
        btnDelete.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnDelete.setFocusPainted(false);

        crudButtons.add(btnAdd);
        crudButtons.add(btnEdit);
        crudButtons.add(btnDelete);
        topBar.add(crudButtons, BorderLayout.SOUTH);
        panel.add(topBar, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(new String[]{"Username", "Full Name", "Phone Number", "Password", "Role"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        Runnable loadCustomers = () -> {
            model.setRowCount(0);
            try (Connection conn = DatabaseHelper.getConnection();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT username, full_name, phone, password, role FROM users WHERE role = 'CUSTOMER' ORDER BY username ASC")) {
                while (rs.next()) {
                    String ph = rs.getString("phone");
                    model.addRow(new Object[]{
                        rs.getString("username"),
                        rs.getString("full_name"),
                        (ph != null ? ph : ""),
                        rs.getString("password"),
                        rs.getString("role")
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Database Error: " + ex.getMessage());
            }
        };
        loadCustomers.run();

        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        btnAdd.addActionListener(e -> {
            JTextField txtUser = new JTextField();
            JTextField txtName = new JTextField();
            JTextField txtPhone = new JTextField();
            JTextField txtPass = new JTextField("123456");
            Object[] fields = {
                "Username:", txtUser,
                "Full Name:", txtName,
                "Phone Number:", txtPhone,
                "Password:", txtPass
            };
            if (JOptionPane.showConfirmDialog(panel, fields, "Add New Customer Account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                String u = txtUser.getText().trim();
                String fn = txtName.getText().trim();
                String ph = txtPhone.getText().trim();
                String pw = txtPass.getText().trim();
                if (u.isEmpty() || fn.isEmpty() || ph.isEmpty() || pw.isEmpty()) {
                    JOptionPane.showMessageDialog(panel, "Please enter Username, Full Name, Phone Number, and Password!");
                    return;
                }
                if (DatabaseHelper.isCustomerPhoneExists(ph, null)) {
                    JOptionPane.showMessageDialog(panel, "This phone number is already registered!", "Duplicate Phone", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                try (Connection conn = DatabaseHelper.getConnection();
                     PreparedStatement ps = conn.prepareStatement("INSERT INTO users (username, password, role, full_name, phone) VALUES (?, ?, 'CUSTOMER', ?, ?)")) {
                    ps.setString(1, u);
                    ps.setString(2, pw);
                    ps.setString(3, fn);
                    ps.setString(4, ph);
                    ps.executeUpdate();
                    loadCustomers.run();
                    JOptionPane.showMessageDialog(panel, "Customer account created successfully!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, "Error adding customer (Username may already exist): " + ex.getMessage());
                }
            }
        });

        btnEdit.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select a customer row from the table to edit!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String username = String.valueOf(model.getValueAt(row, 0));
            String oldName = String.valueOf(model.getValueAt(row, 1));
            String oldPhone = String.valueOf(model.getValueAt(row, 2));
            String oldPass = String.valueOf(model.getValueAt(row, 3));

            JTextField txtName = new JTextField(oldName);
            JTextField txtPhone = new JTextField(oldPhone);
            JTextField txtPass = new JTextField(oldPass);
            Object[] fields = {
                "Username: " + username,
                "Full Name:", txtName,
                "Phone Number:", txtPhone,
                "Password:", txtPass
            };
            if (JOptionPane.showConfirmDialog(panel, fields, "Edit Customer Account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                String newName = txtName.getText().trim();
                String newPhone = txtPhone.getText().trim();
                String newPass = txtPass.getText().trim();
                if (newName.isEmpty() || newPhone.isEmpty() || newPass.isEmpty()) {
                    JOptionPane.showMessageDialog(panel, "Full Name, Phone Number, and Password cannot be empty!");
                    return;
                }
                if (!newPhone.equals(oldPhone) && DatabaseHelper.isCustomerPhoneExists(newPhone, oldPhone)) {
                    JOptionPane.showMessageDialog(panel, "This phone number is already registered!", "Duplicate Phone", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                try (Connection conn = DatabaseHelper.getConnection();
                     PreparedStatement ps = conn.prepareStatement("UPDATE users SET full_name=?, phone=?, password=? WHERE username=? AND role='CUSTOMER'")) {
                    ps.setString(1, newName);
                    ps.setString(2, newPhone);
                    ps.setString(3, newPass);
                    ps.setString(4, username);
                    ps.executeUpdate();
                    loadCustomers.run();
                    JOptionPane.showMessageDialog(panel, "Customer account updated successfully!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, "SQL Error: " + ex.getMessage());
                }
            }
        });

        btnDelete.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select a customer row from the table to delete!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String username = String.valueOf(model.getValueAt(row, 0));
            String fullName = String.valueOf(model.getValueAt(row, 1));
            int confirm = JOptionPane.showConfirmDialog(panel, "Delete customer account \"" + fullName + " (" + username + ")\"?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;

            try (Connection conn = DatabaseHelper.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE username=? AND role='CUSTOMER'")) {
                ps.setString(1, username);
                ps.executeUpdate();
                loadCustomers.run();
                JOptionPane.showMessageDialog(panel, "Customer account deleted successfully!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "SQL Error: " + ex.getMessage());
            }
        });

        return panel;
    }

    private static JPanel buildSystemAccountsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(244, 246, 249));
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel topBar = new JPanel(new BorderLayout(0, 8));
        topBar.setOpaque(false);
        JLabel lblHeader = new JLabel("<html><b style='font-size:16px; color:#005A2B;'>STAFF ACCOUNTS & PASSWORDS DIRECTORY</b><br><span style='color:#555;'>All active staff login accounts (including newly created staff in Staff & Hourly Payroll).</span></html>");
        topBar.add(lblHeader, BorderLayout.NORTH);

        JPanel btnRow = new JPanel(new BorderLayout());
        btnRow.setOpaque(false);
        JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftButtons.setOpaque(false);
        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightButtons.setOpaque(false);
        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.setBackground(new Color(100, 116, 139));
        btnRefresh.setForeground(Color.WHITE);
        btnRefresh.setFont(new Font("Segoe UI", Font.BOLD, 13));

        JButton btnEditPass = new JButton("Change Password");
        btnEditPass.setBackground(new Color(0, 136, 72));
        btnEditPass.setForeground(Color.WHITE);
        btnEditPass.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnEditPass.setFocusPainted(false);

        JButton btnAdd = new JButton("Add");
        JButton btnEdit = new JButton("Edit");
        JButton btnDelete = new JButton("Delete");
        JButton[] actionButtons = {btnAdd, btnEdit, btnDelete};
        Color[] actionColors = {new Color(0, 136, 72), new Color(255, 193, 7), new Color(220, 53, 69)};
        Color[] actionForegrounds = {Color.WHITE, new Color(40, 40, 40), Color.WHITE};
        for (int i = 0; i < actionButtons.length; i++) {
            JButton button = actionButtons[i];
            button.setBackground(actionColors[i]);
            button.setForeground(actionForegrounds[i]);
            button.setFont(new Font("Segoe UI", Font.BOLD, 13));
            button.setFocusPainted(false);
        }

        leftButtons.add(btnRefresh);
        leftButtons.add(btnEditPass);
        rightButtons.add(btnAdd);
        rightButtons.add(btnEdit);
        rightButtons.add(btnDelete);
        btnRow.add(leftButtons, BorderLayout.WEST);
        btnRow.add(rightButtons, BorderLayout.EAST);
        topBar.add(btnRow, BorderLayout.SOUTH);
        panel.add(topBar, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(new String[]{"Username", "Phone", "Password", "Role", "Full Name / Title", "Access Scope"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        java.util.function.BooleanSupplier loadUsers = () -> {
            model.setRowCount(0);
            try (Connection conn = DatabaseHelper.getConnection();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT username, COALESCE(phone, ''), password, role, full_name FROM users WHERE role IN ('ADMIN', 'WAREHOUSE', 'STAFF_MGR')")) {
                while (rs.next()) {
                    String u = rs.getString(1);
                    String ph = rs.getString(2);
                    String p = rs.getString(3);
                    String r = rs.getString(4);
                    String fn = rs.getString(5);
                    String scope = "Full System Access";
                    if ("WAREHOUSE".equals(r)) scope = "Warehouse, Stock Inspection, Customers & Shift Report";
                    else if ("STAFF_MGR".equals(r)) scope = "Stock Inspection, Customers, Promo Vouchers & Shift Report";
                    model.addRow(new Object[]{u, ph, p, r, fn, scope});
                }
                return true;
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Database Error: " + ex.getMessage());
                return false;
            }
        };
        loadUsers.getAsBoolean();
        btnRefresh.addActionListener(e -> loadUsers.getAsBoolean());

        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        btnAdd.addActionListener(e -> {
            JTextField txtUsername = new JTextField();
            JTextField txtFullName = new JTextField();
            JTextField txtPhone = new JTextField();
            JPasswordField txtPassword = new JPasswordField();
            JComboBox<String> cbRole = new JComboBox<>(new String[]{"ADMIN", "WAREHOUSE", "STAFF_MGR"});
            Object[] fields = {
                "Username:", txtUsername,
                "Full Name / Title:", txtFullName,
                "Phone:", txtPhone,
                "Password:", txtPassword,
                "Role:", cbRole
            };
            if (JOptionPane.showConfirmDialog(panel, fields, "Add Staff Account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;

            String username = txtUsername.getText().trim();
            String fullName = txtFullName.getText().trim();
            String phone = txtPhone.getText().trim();
            String password = new String(txtPassword.getPassword()).trim();
            String role = String.valueOf(cbRole.getSelectedItem());
            if (username.isEmpty() || fullName.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Username, Full Name / Title, and Password cannot be empty!");
                return;
            }
            try (Connection conn = DatabaseHelper.getConnection();
                 PreparedStatement ps = conn.prepareStatement("INSERT INTO users (username, password, role, full_name, phone) VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, username);
                ps.setString(2, password);
                ps.setString(3, role);
                ps.setString(4, fullName);
                ps.setString(5, phone);
                ps.executeUpdate();
                if (!loadUsers.getAsBoolean()) return;
                JOptionPane.showMessageDialog(panel, "Staff account created successfully!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Error adding staff account (Username may already exist): " + ex.getMessage());
            }
        });

        btnEdit.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select an account row from the table to edit!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String username = String.valueOf(model.getValueAt(row, 0));
            String oldPhone = String.valueOf(model.getValueAt(row, 1));
            String oldPassword = String.valueOf(model.getValueAt(row, 2));
            String oldRole = String.valueOf(model.getValueAt(row, 3));
            String oldFullName = String.valueOf(model.getValueAt(row, 4));

            JTextField txtFullName = new JTextField(oldFullName);
            JTextField txtPhone = new JTextField(oldPhone);
            JPasswordField txtPassword = new JPasswordField(oldPassword);
            JComboBox<String> cbRole = new JComboBox<>(new String[]{"ADMIN", "WAREHOUSE", "STAFF_MGR"});
            cbRole.setSelectedItem(oldRole);
            Object[] fields = {
                "Username: " + username,
                "Full Name / Title:", txtFullName,
                "Phone:", txtPhone,
                "Password:", txtPassword,
                "Role:", cbRole
            };
            if (JOptionPane.showConfirmDialog(panel, fields, "Edit Staff Account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;

            String fullName = txtFullName.getText().trim();
            String phone = txtPhone.getText().trim();
            String password = new String(txtPassword.getPassword()).trim();
            String role = String.valueOf(cbRole.getSelectedItem());
            if (fullName.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Full Name / Title and Password cannot be empty!");
                return;
            }
            try (Connection conn = DatabaseHelper.getConnection()) {
                if ("ADMIN".equals(oldRole) && !"ADMIN".equals(role)) {
                    try (PreparedStatement countAdmins = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE role='ADMIN'");
                         ResultSet rs = countAdmins.executeQuery()) {
                        if (rs.next() && rs.getInt(1) <= 1) {
                            JOptionPane.showMessageDialog(panel, "The last administrator account cannot be changed to another role!");
                            return;
                        }
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET full_name=?, phone=?, password=?, role=? WHERE username=? AND role IN ('ADMIN', 'WAREHOUSE', 'STAFF_MGR')")) {
                    ps.setString(1, fullName);
                    ps.setString(2, phone);
                    ps.setString(3, password);
                    ps.setString(4, role);
                    ps.setString(5, username);
                    if (ps.executeUpdate() == 0) {
                        JOptionPane.showMessageDialog(panel, "The selected staff account was not found.");
                        return;
                    }
                }
                if (!loadUsers.getAsBoolean()) return;
                JOptionPane.showMessageDialog(panel, "Staff account updated successfully!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Error updating staff account: " + ex.getMessage());
            }
        });

        btnDelete.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select an account row from the table to delete!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String username = String.valueOf(model.getValueAt(row, 0));
            String fullName = String.valueOf(model.getValueAt(row, 4));
            String role = String.valueOf(model.getValueAt(row, 3));
            if (username.equals(currentUser)) {
                JOptionPane.showMessageDialog(panel, "You cannot delete the account currently in use.");
                return;
            }
            if (JOptionPane.showConfirmDialog(panel, "Delete staff account \"" + fullName + " (" + username + ")\"?", "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

            try (Connection conn = DatabaseHelper.getConnection()) {
                if ("ADMIN".equals(role)) {
                    try (PreparedStatement countAdmins = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE role='ADMIN'");
                         ResultSet rs = countAdmins.executeQuery()) {
                        if (rs.next() && rs.getInt(1) <= 1) {
                            JOptionPane.showMessageDialog(panel, "The last administrator account cannot be deleted!");
                            return;
                        }
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE username=? AND role IN ('ADMIN', 'WAREHOUSE', 'STAFF_MGR')")) {
                    ps.setString(1, username);
                    if (ps.executeUpdate() == 0) {
                        JOptionPane.showMessageDialog(panel, "The selected staff account was not found.");
                        return;
                    }
                }
                if (!loadUsers.getAsBoolean()) return;
                JOptionPane.showMessageDialog(panel, "Staff account deleted successfully!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Error deleting staff account: " + ex.getMessage());
            }
        });

        btnEditPass.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select an account row from the table to change its password!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String username = model.getValueAt(row, 0).toString();
            String oldPass = model.getValueAt(row, 2).toString();
            JTextField txtNewPass = new JTextField(oldPass);
            if (JOptionPane.showConfirmDialog(panel, new Object[]{"Username: " + username, "New Password:", txtNewPass}, "Update Password", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                String np = txtNewPass.getText().trim();
                if (!np.isEmpty()) {
                    try (Connection conn = DatabaseHelper.getConnection();
                         PreparedStatement ps = conn.prepareStatement("UPDATE users SET password=? WHERE username=?")) {
                        ps.setString(1, np);
                        ps.setString(2, username);
                        ps.executeUpdate();
                        if (!loadUsers.getAsBoolean()) return;
                        JOptionPane.showMessageDialog(panel, "Password updated successfully!");
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(panel, "SQL Error: " + ex.getMessage());
                    }
                }
            }
        });

        return panel;
    }

    private static JPanel buildBhxFooterBar() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(0, 122, 61));
        footer.setPreferredSize(new Dimension(0, 44));
        footer.setBorder(new EmptyBorder(6, 20, 6, 20));

        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        leftPanel.setOpaque(false);

        JLabel lblSales = new JLabel("Sales 7:30 - 21:00");
        lblSales.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblSales.setForeground(Color.WHITE);

        JLabel lblPhone1 = new JLabel("1900 1908");
        lblPhone1.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblPhone1.setForeground(new Color(255, 222, 0));

        JLabel lblComplaint = new JLabel("   Complaints 7:30 - 21:00");
        lblComplaint.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblComplaint.setForeground(Color.WHITE);

        JLabel lblPhone2 = new JLabel("1800 1067");
        lblPhone2.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblPhone2.setForeground(new Color(255, 222, 0));

        JLabel lblFree = new JLabel("(Toll-free)");
        lblFree.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblFree.setForeground(new Color(220, 245, 230));

        leftPanel.add(lblSales);
        leftPanel.add(createCircleIcon(true));
        leftPanel.add(lblPhone1);
        leftPanel.add(lblComplaint);
        leftPanel.add(createCircleIcon(true));
        leftPanel.add(lblPhone2);
        leftPanel.add(lblFree);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightPanel.setOpaque(false);

        JLabel lblCommit = new JLabel("Commitment:");
        lblCommit.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblCommit.setForeground(new Color(255, 222, 0));

        JLabel lblItems = new JLabel("15,000 products");
        lblItems.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblItems.setForeground(Color.WHITE);

        JLabel lblDelivery = new JLabel("2h Delivery");
        lblDelivery.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDelivery.setForeground(Color.WHITE);

        rightPanel.add(lblCommit);
        rightPanel.add(createCircleIcon(false));
        rightPanel.add(lblItems);
        rightPanel.add(Box.createHorizontalStrut(6));
        rightPanel.add(createCircleIcon(false));
        rightPanel.add(lblDelivery);

        footer.add(leftPanel, BorderLayout.WEST);
        footer.add(rightPanel, BorderLayout.EAST);
        return footer;
    }

    private static JComponent createCircleIcon(boolean isPhone) {
        JComponent icon = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(220, 242, 230));
                g2.fillOval(0, 1, 18, 18);
                g2.setColor(new Color(0, 122, 61));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (isPhone) {
                    g2.drawArc(5, 5, 8, 8, 135, 180);
                    g2.fillOval(6, 4, 3, 3);
                    g2.fillOval(9, 11, 3, 3);
                } else {
                    g2.drawLine(5, 10, 8, 13);
                    g2.drawLine(8, 13, 13, 7);
                }
                g2.dispose();
            }
        };
        icon.setPreferredSize(new Dimension(19, 20));
        return icon;
    }

    private static boolean extractMp4FramesWithWindows(File mp4File, File outputDir) {
        try {
            if (!outputDir.exists()) outputDir.mkdirs();
            File[] old = outputDir.listFiles();
            if (old != null) for (File f : old) f.delete();

            File ps1 = new File(outputDir, "extract.ps1");
            String script =
                "Add-Type -AssemblyName PresentationCore\n" +
                "$mp = New-Object System.Windows.Media.MediaPlayer\n" +
                "$mp.Volume = 0\n" +
                "$mp.Open([Uri]'" + mp4File.getAbsolutePath().replace("'", "''") + "')\n" +
                "$mp.Play()\n" +
                "$w = 0; $h = 0\n" +
                "for ($t=0; $t -lt 60; $t++) { Start-Sleep -Milliseconds 100; if ($mp.NaturalVideoWidth -gt 0) { $w = $mp.NaturalVideoWidth; $h = $mp.NaturalVideoHeight; break } }\n" +
                "if ($w -eq 0) { $mp.Close(); exit 1 }\n" +
                "$scaleW = 240; $scaleH = [int]($h * 240 / $w)\n" +
                "$dur = 6.0; if ($mp.NaturalDuration.HasTimeSpan -and $mp.NaturalDuration.TimeSpan.TotalSeconds -lt 6) { $dur = $mp.NaturalDuration.TimeSpan.TotalSeconds }\n" +
                "$dv = New-Object System.Windows.Media.DrawingVisual\n" +
                "$rtb = New-Object System.Windows.Media.Imaging.RenderTargetBitmap($scaleW, $scaleH, 96, 96, [System.Windows.Media.PixelFormats]::Pbgra32)\n" +
                "$idx = 0\n" +
                "for ($sec = 0.1; $sec -lt $dur; $sec += 0.12) {\n" +
                "  $mp.Position = [TimeSpan]::FromSeconds($sec)\n" +
                "  Start-Sleep -Milliseconds 90\n" +
                "  $dc = $dv.RenderOpen()\n" +
                "  $dc.DrawVideo($mp, (New-Object System.Windows.Rect(0, 0, $scaleW, $scaleH)))\n" +
                "  $dc.Close()\n" +
                "  $rtb.Render($dv)\n" +
                "  $enc = New-Object System.Windows.Media.Imaging.JpegBitmapEncoder\n" +
                "  $enc.Frames.Add([System.Windows.Media.Imaging.BitmapFrame]::Create($rtb))\n" +
                "  $outPath = Join-Path '" + outputDir.getAbsolutePath().replace("'", "''") + "' ('f_{0:D3}.jpg' -f $idx)\n" +
                "  $fs = [System.IO.File]::OpenWrite($outPath)\n" +
                "  $enc.Save($fs)\n" +
                "  $fs.Close()\n" +
                "  $idx++\n" +
                "}\n" +
                "$mp.Close()\n";

            Files.write(ps1.toPath(), script.getBytes(StandardCharsets.UTF_8));
            Process p = new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", ps1.getAbsolutePath())
                .redirectErrorStream(true).start();
            p.waitFor();
            ps1.delete();

            File[] generated = outputDir.listFiles((d, n) -> n.toLowerCase().endsWith(".jpg"));
            return generated != null && generated.length > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static JPanel buildAdminVideoManagerPanel(CustomerShopPanel shopPanel) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(244, 246, 249));
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));

        DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Dish Title", "Video File (.mp4)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        Runnable loadVideos = () -> {
            model.setRowCount(0);
            try (Connection conn = DatabaseHelper.getConnection();
                 Statement st = conn.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS recipe_videos (slot INTEGER PRIMARY KEY, title TEXT, img_path TEXT, video_path TEXT)");
                ResultSet rsCount = st.executeQuery("SELECT COUNT(*) FROM recipe_videos");
                if (rsCount.next() && rsCount.getInt(1) == 0) {
                    for (int i = 0; i < 5; i++) {
                        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO recipe_videos (slot, title, img_path, video_path) VALUES (?, ?, ?, ?)")) {
                            ps.setInt(1, i);
                            ps.setString(2, CustomerShopPanel.DEFAULT_TITLES[i]);
                            ps.setString(3, "");
                            ps.setString(4, CustomerShopPanel.DEFAULT_URLS[i]);
                            ps.executeUpdate();
                        }
                    }
                }
                ResultSet rs = st.executeQuery("SELECT slot, title, video_path FROM recipe_videos ORDER BY slot ASC");
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getInt("slot"), rs.getString("title"), rs.getString("video_path")});
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Database Load Error: " + ex.getMessage());
            }
        };
        loadVideos.run();

        JPanel topBar = new JPanel(new BorderLayout(0, 8));
        topBar.setOpaque(false);
        JLabel lblHeader = new JLabel("<html><b style='font-size:16px; color:#005A2B;'>WHAT TO COOK TODAY? — VIDEO MANAGER (UNLIMITED)</b><br><span style='color:#555;'>Add as many recipe videos (.mp4) as you want, or edit and delete existing videos.</span></html>");
        topBar.add(lblHeader, BorderLayout.NORTH);

        JPanel crudButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        crudButtons.setOpaque(false);

        JButton btnAdd = new JButton("+ Add Video");
        btnAdd.setBackground(new Color(0, 136, 72));
        btnAdd.setForeground(Color.WHITE);
        btnAdd.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnAdd.setFocusPainted(false);

        JButton btnEdit = new JButton("Edit Video");
        btnEdit.setBackground(new Color(0, 119, 182));
        btnEdit.setForeground(Color.WHITE);
        btnEdit.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnEdit.setFocusPainted(false);

        JButton btnDelete = new JButton("Delete Video");
        btnDelete.setBackground(new Color(220, 38, 38));
        btnDelete.setForeground(Color.WHITE);
        btnDelete.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnDelete.setFocusPainted(false);

        crudButtons.add(btnAdd);
        crudButtons.add(btnEdit);
        crudButtons.add(btnDelete);
        topBar.add(crudButtons, BorderLayout.SOUTH);
        panel.add(topBar, BorderLayout.NORTH);

        JTable table = new JTable(model);
        table.setRowHeight(34);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        btnAdd.addActionListener(e -> {
            int maxSlot = -1;
            for (int r = 0; r < model.getRowCount(); r++) {
                int s = (int) model.getValueAt(r, 0);
                if (s > maxSlot) maxSlot = s;
            }
            final int slotToSave = maxSlot + 1;

            JTextField txtTitle = new JTextField();
            JTextField txtUrl = new JTextField();
            txtUrl.setEditable(false);
            final String[] extractedDirHolder = {""};

            JButton btnBrowseVideo = new JButton("Choose Video File (.mp4)...");
            btnBrowseVideo.addActionListener(ev -> {
                JFileChooser fc = new JFileChooser(new File("."));
                fc.setFileFilter(new FileNameExtensionFilter("MP4 Videos (*.mp4)", "mp4"));
                if (fc.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
                    try {
                        File selected = fc.getSelectedFile();
                        File videoDir = new File("videos");
                        if (!videoDir.exists()) videoDir.mkdirs();
                        File dest = new File(videoDir, "video_" + slotToSave + ".mp4");
                        Files.copy(selected.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        txtUrl.setText(dest.getAbsolutePath());

                        panel.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                        File frameDir = new File(videoDir, "frames_" + slotToSave);
                        if (extractMp4FramesWithWindows(dest, frameDir)) {
                            extractedDirHolder[0] = frameDir.getAbsolutePath();
                        }
                        panel.setCursor(Cursor.getDefaultCursor());
                    } catch (Exception ex) {
                        panel.setCursor(Cursor.getDefaultCursor());
                        JOptionPane.showMessageDialog(panel, "Error loading video: " + ex.getMessage());
                    }
                }
            });

            Object[] inputs = {"Dish Title:", txtTitle, "Video File (.mp4):", txtUrl, btnBrowseVideo};
            if (JOptionPane.showConfirmDialog(panel, inputs, "Add New Dish Video", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                String titleVal = txtTitle.getText().trim();
                String videoVal = txtUrl.getText().trim();
                if (titleVal.isEmpty() || videoVal.isEmpty()) {
                    JOptionPane.showMessageDialog(panel, "Please enter a dish title and choose an .mp4 video file!");
                    return;
                }
                try (Connection conn = DatabaseHelper.getConnection();
                     PreparedStatement ps = conn.prepareStatement("INSERT INTO recipe_videos (slot, title, img_path, video_path) VALUES (?, ?, ?, ?)")) {
                    ps.setInt(1, slotToSave);
                    ps.setString(2, titleVal);
                    ps.setString(3, extractedDirHolder[0]);
                    ps.setString(4, videoVal);
                    ps.executeUpdate();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, "Database Error: " + ex.getMessage());
                    return;
                }
                loadVideos.run();
                shopPanel.loadRecipeConfig();
                shopPanel.rebuildVideoCards();
                JOptionPane.showMessageDialog(panel, "Added new video successfully!");
            }
        });

        btnEdit.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select a video row from the table to edit!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            int slotId = (int) model.getValueAt(row, 0);
            String currentTitle = String.valueOf(model.getValueAt(row, 1));
            String currentVideo = String.valueOf(model.getValueAt(row, 2));

            JTextField txtTitle = new JTextField(currentTitle);
            JTextField txtUrl = new JTextField(currentVideo);
            txtUrl.setEditable(false);
            final String[] extractedDirHolder = {null};

            JButton btnBrowseVideo = new JButton("Choose New Video File (.mp4)...");
            btnBrowseVideo.addActionListener(ev -> {
                JFileChooser fc = new JFileChooser(new File("."));
                fc.setFileFilter(new FileNameExtensionFilter("MP4 Videos (*.mp4)", "mp4"));
                if (fc.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
                    try {
                        File selected = fc.getSelectedFile();
                        File videoDir = new File("videos");
                        if (!videoDir.exists()) videoDir.mkdirs();
                        File dest = new File(videoDir, "video_" + slotId + ".mp4");
                        Files.copy(selected.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        txtUrl.setText(dest.getAbsolutePath());

                        panel.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                        File frameDir = new File(videoDir, "frames_" + slotId);
                        if (extractMp4FramesWithWindows(dest, frameDir)) {
                            extractedDirHolder[0] = frameDir.getAbsolutePath();
                        }
                        panel.setCursor(Cursor.getDefaultCursor());
                    } catch (Exception ex) {
                        panel.setCursor(Cursor.getDefaultCursor());
                        JOptionPane.showMessageDialog(panel, "Error loading video: " + ex.getMessage());
                    }
                }
            });

            Object[] inputs = {"Dish Title:", txtTitle, "Video File (.mp4):", txtUrl, btnBrowseVideo};
            if (JOptionPane.showConfirmDialog(panel, inputs, "Edit Dish Video #" + (slotId + 1), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                String newTitle = txtTitle.getText().trim().isEmpty() ? currentTitle : txtTitle.getText().trim();
                String newVideo = txtUrl.getText().trim();
                try (Connection conn = DatabaseHelper.getConnection()) {
                    if (extractedDirHolder[0] != null) {
                        try (PreparedStatement ps = conn.prepareStatement("UPDATE recipe_videos SET title=?, img_path=?, video_path=? WHERE slot=?")) {
                            ps.setString(1, newTitle);
                            ps.setString(2, extractedDirHolder[0]);
                            ps.setString(3, newVideo);
                            ps.setInt(4, slotId);
                            ps.executeUpdate();
                        }
                    } else {
                        try (PreparedStatement ps = conn.prepareStatement("UPDATE recipe_videos SET title=?, video_path=? WHERE slot=?")) {
                            ps.setString(1, newTitle);
                            ps.setString(2, newVideo);
                            ps.setInt(3, slotId);
                            ps.executeUpdate();
                        }
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, "Database Error: " + ex.getMessage());
                    return;
                }
                loadVideos.run();
                shopPanel.loadRecipeConfig();
                shopPanel.rebuildVideoCards();
                JOptionPane.showMessageDialog(panel, "Updated video successfully!");
            }
        });

        btnDelete.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(panel, "Please select a video row from the table to delete!");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            int slotId = (int) model.getValueAt(row, 0);
            String title = String.valueOf(model.getValueAt(row, 1));
            int confirm = JOptionPane.showConfirmDialog(panel, "Delete video \"" + title + "\"?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;

            try (Connection conn = DatabaseHelper.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM recipe_videos WHERE slot=?")) {
                ps.setInt(1, slotId);
                ps.executeUpdate();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Database Error: " + ex.getMessage());
                return;
            }
            loadVideos.run();
            shopPanel.loadRecipeConfig();
            shopPanel.rebuildVideoCards();
            JOptionPane.showMessageDialog(panel, "Deleted video successfully!");
        });

        return panel;
    }

    private static String[] promptLogin(Component parent) {
        final String[][] resultHolder = {null};
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        JDialog dlg = new JDialog(owner, "Bach Hoa XANH - Sign In", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(new Color(238, 241, 243));
        outer.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(224, 228, 232), 1, true),
            BorderFactory.createEmptyBorder(22, 26, 20, 26)
        ));
        card.setPreferredSize(new Dimension(430, 365));

        JLabel lblTitle = new JLabel("Sign In to Shop");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(new Color(26, 32, 44));
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel("<html>Please <b>sign in</b> using your phone number to add items and place orders.</html>");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblSub.setForeground(new Color(55, 65, 81));
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel userBox = new JPanel(new BorderLayout(0, 2));
        userBox.setBackground(Color.WHITE);
        userBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        userBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        javax.swing.border.Border normalBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true),
            BorderFactory.createEmptyBorder(5, 12, 6, 12)
        );
        javax.swing.border.Border errorBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 38, 38), 1, true),
            BorderFactory.createEmptyBorder(5, 12, 6, 12)
        );
        userBox.setBorder(normalBorder);

        JLabel lblUserFloating = new JLabel("<html>Phone Number <span style='color:#DC2626;'>*</span></html>");
        lblUserFloating.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblUserFloating.setForeground(new Color(100, 116, 139));

        JTextField txtUser = new JTextField(18);
        txtUser.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtUser.setBorder(null);
        txtUser.setOpaque(false);
        userBox.add(lblUserFloating, BorderLayout.NORTH);
        userBox.add(txtUser, BorderLayout.CENTER);

        JLabel lblError = new JLabel(" ");
        lblError.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblError.setForeground(new Color(220, 38, 38));
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel passBox = new JPanel(new BorderLayout(6, 2));
        passBox.setBackground(Color.WHITE);
        passBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        passBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        passBox.setBorder(normalBorder);

        JLabel lblPassFloating = new JLabel("<html>Password <span style='color:#DC2626;'>*</span></html>");
        lblPassFloating.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblPassFloating.setForeground(new Color(100, 116, 139));

        JPasswordField txtPass = new JPasswordField();
        txtPass.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtPass.setBorder(null);
        txtPass.setOpaque(false);
        char defaultEcho = txtPass.getEchoChar();

        JToggleButton btnToggle = new JToggleButton("Show");
        btnToggle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnToggle.setForeground(new Color(0, 136, 72));
        btnToggle.setBackground(new Color(240, 249, 244));
        btnToggle.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
        btnToggle.setFocusPainted(false);
        btnToggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnToggle.addActionListener(e -> {
            if (btnToggle.isSelected()) {
                txtPass.setEchoChar((char) 0);
                btnToggle.setText("Hide");
            } else {
                txtPass.setEchoChar(defaultEcho);
                btnToggle.setText("Show");
            }
        });

        passBox.add(lblPassFloating, BorderLayout.NORTH);
        passBox.add(txtPass, BorderLayout.CENTER);
        passBox.add(btnToggle, BorderLayout.EAST);

        JButton btnContinue = new JButton("SIGN IN & CONTINUE");
        btnContinue.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnContinue.setForeground(Color.WHITE);
        btnContinue.setBackground(new Color(0, 136, 72));
        btnContinue.setFocusPainted(false);
        btnContinue.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnContinue.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel storeNoticeBox = new JPanel(new BorderLayout());
        storeNoticeBox.setBackground(new Color(240, 253, 244));
        storeNoticeBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(187, 247, 208), 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        storeNoticeBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        storeNoticeBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblStoreNotice = new JLabel("<html><span style='color:#005A2B; font-size:11.5px;'><b>New Customer?</b> Please visit a <b>Bach Hoa XANH</b> store directly so our staff can create your member account.</span></html>");
        storeNoticeBox.add(lblStoreNotice, BorderLayout.CENTER);

        Runnable doLogin = () -> {
            String phone = txtUser.getText().trim();
            String p = new String(txtPass.getPassword()).trim();
            if (phone.isEmpty() || p.isEmpty()) {
                userBox.setBorder(errorBorder);
                lblError.setText("Please enter both phone number and password.");
                return;
            }
            try (Connection conn = DatabaseHelper.getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT username, role, full_name FROM users WHERE phone=? AND password=?")) {
                ps.setString(1, phone);
                ps.setString(2, p);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    resultHolder[0] = new String[]{rs.getString("username"), rs.getString("role"), rs.getString("full_name")};
                    dlg.dispose();
                } else {
                    userBox.setBorder(errorBorder);
                    lblError.setText("Invalid phone number or password!");
                }
            } catch (Exception ex) {
                lblError.setText("DB Error: " + ex.getMessage());
            }
        };

        btnContinue.addActionListener(e -> doLogin.run());
        txtPass.addActionListener(e -> doLogin.run());

        card.add(lblTitle);
        card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(lblSub);
        card.add(Box.createRigidArea(new Dimension(0, 14)));
        card.add(userBox);
        card.add(Box.createRigidArea(new Dimension(0, 4)));
        card.add(lblError);
        card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(passBox);
        card.add(Box.createRigidArea(new Dimension(0, 16)));
        card.add(btnContinue);
        card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(storeNoticeBox);

        outer.add(card);
        dlg.setContentPane(outer);
        dlg.pack();
        dlg.setLocationRelativeTo(owner);
        dlg.setVisible(true);
        return resultHolder[0];
    }
}
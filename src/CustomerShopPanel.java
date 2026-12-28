import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.function.Supplier;

public class CustomerShopPanel extends JPanel {
    private String currentUsername;
    private String customerLabel;
    private final String staffName;
    private boolean isLoggedIn;
    private final Supplier<String[]> onRequireLogin;
    private final Runnable onPurchaseDone;

    private final JPanel productGrid;
    private final DefaultTableModel cartModel;
    private final JLabel lblTotal;
    private final JTextField txtSearch;
    private String currentMainCat = "ALL";
    private String currentSubCat = null;

    private final JPanel videoCardsRow;

    public static final String[] DEFAULT_TITLES = {
        "Stir-fried Beef & Sprouts",
        "Minced Pork Omelet",
        "Stir-fried Beef & Onion",
        "Scallion Egg Omelet",
        "Pepsi Glazed Pork Ribs"
    };
    public static final String[] DEFAULT_URLS = {
        "videos/video_0.mp4",
        "videos/video_1.mp4",
        "videos/video_2.mp4",
        "videos/video_3.mp4",
        "videos/video_4.mp4"
    };
    public static final Color[] DEFAULT_COLORS1 = {
        new Color(185, 130, 65),
        new Color(225, 175, 50),
        new Color(165, 95, 55),
        new Color(235, 190, 45),
        new Color(175, 65, 45)
    };
    public static final Color[] DEFAULT_COLORS2 = {
        new Color(110, 145, 70),
        new Color(195, 120, 45),
        new Color(210, 165, 95),
        new Color(85, 155, 65),
        new Color(95, 45, 35)
    };

    private static class VideoItem {
        int slot;
        String title;
        String imgPath;
        String videoPath;

        VideoItem(int slot, String title, String imgPath, String videoPath) {
            this.slot = slot;
            this.title = title;
            this.imgPath = imgPath;
            this.videoPath = videoPath;
        }
    }

    private final List<VideoItem> recipeList = new ArrayList<>();

    public CustomerShopPanel(String username, String fullName, String staffName, Supplier<String[]> onRequireLogin, Runnable onPurchaseDone) {
        loadRecipeConfig();

        this.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                SwingUtilities.invokeLater(() -> {
                    try {
                        this.loadRecipeConfig();
                        this.rebuildVideoCards();
                        this.refreshProducts();
                    } catch (Exception ex) {}
                });
            }
        });
        this.isLoggedIn = (username != null && !username.trim().isEmpty() && !username.equalsIgnoreCase("Guest"));
        this.currentUsername = isLoggedIn ? username : null;
        this.customerLabel = isLoggedIn ? (fullName + " (" + username + ")") : null;
        this.staffName = staffName;
        this.onRequireLogin = onRequireLogin;
        this.onPurchaseDone = onPurchaseDone;

        setLayout(new BorderLayout());
        setBackground(new Color(238, 242, 246));

        add(new CategoryMenuPanel((mainCat, subCat) -> {
            this.currentMainCat = mainCat;
            this.currentSubCat = subCat;
            refreshProducts();
        }), BorderLayout.WEST);

        // --- CENTER STOREFRONT AREA ---
        JPanel centerPanel = new JPanel(new BorderLayout(0, 4));
        centerPanel.setBackground(new Color(238, 242, 246));
        centerPanel.setBorder(new EmptyBorder(4, 8, 4, 8));

        JPanel topStoreBlocks = new JPanel();
        topStoreBlocks.setLayout(new BoxLayout(topStoreBlocks, BoxLayout.Y_AXIS));
        topStoreBlocks.setBackground(new Color(238, 242, 246));

        JPanel searchAndLocBar = new JPanel(new BorderLayout(10, 0));
        searchAndLocBar.setBackground(new Color(238, 242, 246));
        searchAndLocBar.setMaximumSize(new Dimension(2000, 38));

        JPanel searchPill = new JPanel(new BorderLayout(6, 0));
        searchPill.setBackground(Color.WHITE);
        searchPill.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(0, 136, 72), 2, true), new EmptyBorder(4, 8, 4, 8)));
        txtSearch = new JTextField();
        txtSearch.setBorder(null);
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JButton btnSearch = new JButton("Search at Bach Hoa Xanh");
        btnSearch.setBackground(new Color(0, 136, 72));
        btnSearch.setForeground(Color.WHITE);
        btnSearch.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSearch.setFocusPainted(false);
        btnSearch.addActionListener(e -> refreshProducts());
        txtSearch.addActionListener(e -> refreshProducts());
        searchPill.add(txtSearch, BorderLayout.CENTER);
        searchPill.add(btnSearch, BorderLayout.EAST);

        JButton btnLocation = new JButton("Select nearest delivery store");
        btnLocation.setBackground(new Color(0, 114, 54));
        btnLocation.setForeground(Color.WHITE);
        btnLocation.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnLocation.setFocusPainted(false);
        btnLocation.addActionListener(e -> {
            String[] stores = {"Can Tho - Ninh Kieu Central Store", "HCMC - District 1 Flagship", "HCMC - District 7 Crescent"};
            String picked = (String) JOptionPane.showInputDialog(this, "Choose nearest Bach Hoa Xanh store:", "Delivery Location", JOptionPane.QUESTION_MESSAGE, null, stores, stores[0]);
            if (picked != null) btnLocation.setText(picked);
        });

        searchAndLocBar.add(searchPill, BorderLayout.CENTER);
        searchAndLocBar.add(btnLocation, BorderLayout.EAST);
        topStoreBlocks.add(searchAndLocBar);
        topStoreBlocks.add(Box.createRigidArea(new Dimension(0, 8)));

        JPanel quickPromoStrip = new JPanel(new GridLayout(1, 6, 8, 0));
        quickPromoStrip.setBackground(Color.WHITE);
        quickPromoStrip.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(225, 230, 235), 1, true), new EmptyBorder(4, 8, 4, 8)));
        quickPromoStrip.setMaximumSize(new Dimension(2000, 68));

        quickPromoStrip.add(createQuickBadge("FLASH SALE", "View All", new Color(229, 25, 55), () -> { currentMainCat = "FLASH PROMOTIONS"; currentSubCat = null; refreshProducts(); }));
        quickPromoStrip.add(createQuickBadge("ONLINE ONLY", "Up to 50% Off", new Color(255, 111, 0), () -> { currentMainCat = "FLASH PROMOTIONS"; currentSubCat = null; refreshProducts(); }));
        quickPromoStrip.add(createQuickBadge("5K MARKET", "Fresh Greens", new Color(0, 136, 72), () -> { currentMainCat = "VEGETABLES, MUSHROOMS & FRUITS"; currentSubCat = null; refreshProducts(); }));
        quickPromoStrip.add(createQuickBadge("BUY MORE", "Save More", new Color(0, 119, 182), () -> { currentMainCat = "ALL"; currentSubCat = null; refreshProducts(); }));
        quickPromoStrip.add(createQuickBadge("FRESH MEAT", "Daily Deals", new Color(217, 4, 41), () -> { currentMainCat = "MEAT, FISH, EGGS & SEAFOOD"; currentSubCat = null; refreshProducts(); }));
        quickPromoStrip.add(createQuickBadge("NEW MEMBER", "+50 Bonus Pts", new Color(123, 44, 191), () -> {
            if (!ensureLoggedIn()) return;
            JOptionPane.showMessageDialog(this, "You are signed in as " + customerLabel + " and earning loyalty points on every order!");
        }));
        topStoreBlocks.add(quickPromoStrip);
        topStoreBlocks.add(Box.createRigidArea(new Dimension(0, 8)));

        JPanel mealBanner = new JPanel(new BorderLayout(0, 6));
        mealBanner.setBackground(new Color(230, 245, 236));
        mealBanner.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(180, 222, 198), 1, true), new EmptyBorder(6, 10, 6, 10)));
        mealBanner.setMaximumSize(new Dimension(2000, 240));
        mealBanner.setPreferredSize(new Dimension(800, 240));

        JPanel mealHeaderRow = new JPanel(new BorderLayout(12, 0));
        mealHeaderRow.setOpaque(false);

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 1));
        titleStack.setOpaque(false);
        JLabel lblMainCook = new JLabel("WHAT TO COOK TODAY?");
        lblMainCook.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblMainCook.setForeground(new Color(0, 114, 54));
        JLabel lblSubCook = new JLabel("(Scroll horizontally to browse all recipe videos)");
        lblSubCook.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSubCook.setForeground(new Color(74, 85, 104));
        titleStack.add(lblMainCook);
        titleStack.add(lblSubCook);
        mealHeaderRow.add(titleStack, BorderLayout.WEST);

        JPanel mealTags = new JPanel(new GridLayout(1, 5, 6, 0));
        mealTags.setOpaque(false);
        String[] tags = {"Savory Braised", "Soup & Broth", "Fresh Salads", "Fresh Fruits", "Party Platters"};
        for (String t : tags) {
            JButton bTag = new JButton(t);
            bTag.setFont(new Font("Segoe UI", Font.BOLD, 11));
            bTag.setBackground(Color.WHITE);
            bTag.setForeground(new Color(0, 114, 54));
            bTag.setFocusPainted(false);
            bTag.setMargin(new Insets(4, 6, 4, 6));
            bTag.addActionListener(e -> { currentMainCat = "ALL"; currentSubCat = null; refreshProducts(); });
            mealTags.add(bTag);
        }
        mealHeaderRow.add(mealTags, BorderLayout.CENTER);
        mealBanner.add(mealHeaderRow, BorderLayout.NORTH);

        videoCardsRow = new JPanel();
        videoCardsRow.setOpaque(false);
        rebuildVideoCards();

        JScrollPane videoScroll = new JScrollPane(videoCardsRow);
        videoScroll.setBorder(null);
        videoScroll.setOpaque(false);
        videoScroll.getViewport().setOpaque(false);
        videoScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        videoScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        videoScroll.getHorizontalScrollBar().setUnitIncrement(20);
        mealBanner.add(videoScroll, BorderLayout.CENTER);
        topStoreBlocks.add(mealBanner);

        centerPanel.add(topStoreBlocks, BorderLayout.NORTH);

        productGrid = new JPanel(new GridLayout(0, 3, 10, 10));
        productGrid.setBackground(new Color(238, 242, 246));
        JPanel gridWrapper = new JPanel(new BorderLayout());
        gridWrapper.setBackground(new Color(238, 242, 246));
        gridWrapper.add(productGrid, BorderLayout.NORTH);

        JScrollPane scrollGrid = new JScrollPane(gridWrapper);
        scrollGrid.setBorder(null);
        scrollGrid.getVerticalScrollBar().setUnitIncrement(16);
        centerPanel.add(scrollGrid, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        // --- RIGHT CART & FIFO CHECKOUT ---
        JPanel cartPanel = new JPanel(new BorderLayout());
        cartPanel.setBackground(Color.WHITE);

        JPanel cartHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        cartHeader.setBackground(new Color(255, 212, 0));
        cartHeader.add(new JLabel("<html><b style='color:#005A2B; font-size:13px;'>YOUR BASKET & FIFO CHECKOUT</b></html>"));
        cartPanel.add(cartHeader, BorderLayout.NORTH);

        cartModel = new DefaultTableModel(new String[]{"ID", "Product", "Qty", "Price", "Subtotal"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable cartTable = new JTable(cartModel);
        cartTable.setRowHeight(26);
        cartTable.getColumnModel().getColumn(0).setMinWidth(0);
        cartTable.getColumnModel().getColumn(0).setMaxWidth(0);
        cartTable.getColumnModel().getColumn(2).setMaxWidth(38);
        JScrollPane tableScroll = new JScrollPane(cartTable);
        tableScroll.setPreferredSize(new Dimension(320, 220));
        cartPanel.add(tableScroll, BorderLayout.CENTER);

        JPanel checkoutBox = new JPanel();
        checkoutBox.setLayout(new BoxLayout(checkoutBox, BoxLayout.Y_AXIS));
        checkoutBox.setBackground(Color.WHITE);
        checkoutBox.setBorder(new EmptyBorder(8, 10, 10, 10));

        lblTotal = new JLabel("Total Amount: 0 VND");
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTotal.setForeground(new Color(229, 25, 55));
        lblTotal.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel btnCartPanel = new JPanel(new GridLayout(1, 3, 6, 0));
        btnCartPanel.setMaximumSize(new Dimension(320, 30));
        btnCartPanel.setPreferredSize(new Dimension(320, 30));
        btnCartPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnAddCart = new JButton("Add (+1)");
        JButton btnEditCart = new JButton("Edit Qty");
        JButton btnDelCart = new JButton("Remove");
        btnAddCart.setMargin(new Insets(2, 4, 2, 4));
        btnEditCart.setMargin(new Insets(2, 4, 2, 4));
        btnDelCart.setMargin(new Insets(2, 4, 2, 4));

        btnDelCart.addActionListener(e -> {
            int r = cartTable.getSelectedRow();
            if (r >= 0) {
                cartModel.removeRow(r);
                updateTotal();
            } else JOptionPane.showMessageDialog(null, "Please select an item in the cart to remove!");
        });

        btnEditCart.addActionListener(e -> {
            int r = cartTable.getSelectedRow();
            if (r >= 0) {
                String newQtyStr = JOptionPane.showInputDialog("Enter new quantity:", cartModel.getValueAt(r, 2));
                if (newQtyStr != null && !newQtyStr.trim().isEmpty()) {
                    try {
                        int newQty = Integer.parseInt(newQtyStr);
                        if (newQty <= 0) {
                            cartModel.removeRow(r);
                        } else {
                            cartModel.setValueAt(newQty, r, 2);
                            try { cartModel.setValueAt(String.format("%,.0f", newQty * Double.parseDouble(cartModel.getValueAt(r, 3).toString())), r, 4); } catch (Exception ex) {}
                        }
                        updateTotal();
                        cartTable.repaint();
                    } catch (Exception ex) { JOptionPane.showMessageDialog(null, "Invalid quantity!"); }
                }
            } else JOptionPane.showMessageDialog(null, "Please select an item to edit!");
        });

        btnAddCart.addActionListener(e -> {
            int r = cartTable.getSelectedRow();
            if (r >= 0) {
                try {
                    int qty = Integer.parseInt(cartModel.getValueAt(r, 2).toString()) + 1;
                    cartModel.setValueAt(qty, r, 2);
                    try { cartModel.setValueAt(String.format("%,.0f", qty * Double.parseDouble(cartModel.getValueAt(r, 3).toString())), r, 4); } catch (Exception ex) {}
                    updateTotal();
                    cartTable.repaint();
                } catch (Exception ex) {}
            } else JOptionPane.showMessageDialog(null, "Please select an item to increase quantity!");
        });

        btnCartPanel.add(btnAddCart);
        btnCartPanel.add(btnEditCart);
        btnCartPanel.add(btnDelCart);

        JPanel btnGroup = new JPanel(new GridLayout(1, 2, 8, 0));
        btnGroup.setMaximumSize(new Dimension(320, 38));
        btnGroup.setPreferredSize(new Dimension(320, 38));
        btnGroup.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnClear = new JButton("Clear Cart");
        btnClear.addActionListener(e -> { cartModel.setRowCount(0); updateTotal(); });

        JButton btnPay = new JButton("ORDER & PAY");
        btnPay.setBackground(new Color(0, 136, 72));
        btnPay.setForeground(Color.WHITE);
        btnPay.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btnPay.addActionListener(e -> showPaymentDialogAndCheckout());

        btnGroup.add(btnClear);
        btnGroup.add(btnPay);

        checkoutBox.add(lblTotal);
        checkoutBox.add(Box.createRigidArea(new Dimension(0, 6)));
        checkoutBox.add(btnCartPanel);
        checkoutBox.add(Box.createRigidArea(new Dimension(0, 8)));
        checkoutBox.add(btnGroup);
        cartPanel.add(checkoutBox, BorderLayout.SOUTH);

        JScrollPane cartScrollPane = new JScrollPane(cartPanel);
        cartScrollPane.setPreferredSize(new Dimension(355, 550));
        cartScrollPane.setBorder(new MatteBorder(0, 1, 0, 0, new Color(210, 215, 220)));
        cartScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(cartScrollPane, BorderLayout.EAST);

        refreshProducts();
    }

    public void setAuthenticatedUser(String username, String fullName) {
        this.currentUsername = username;
        this.isLoggedIn = (username != null && !username.trim().isEmpty() && !username.equalsIgnoreCase("Guest"));
        this.customerLabel = this.isLoggedIn ? (fullName + " (" + username + ")") : null;
    }

    public void logoutUser() {
        this.currentUsername = null;
        this.isLoggedIn = false;
        this.customerLabel = null;
        this.cartModel.setRowCount(0);
        updateTotal();
    }

    private boolean ensureLoggedIn() {
        if (isLoggedIn) return true;
        JOptionPane.showMessageDialog(
            this,
            "You must sign in before purchasing products!\nIf you don't have an account yet, please visit a Bach Hoa XANH store directly to register.",
            "Login Required to Shop",
            JOptionPane.INFORMATION_MESSAGE
        );
        String[] user = onRequireLogin.get();
        if (user == null) return false;
        setAuthenticatedUser(user[0], user[2]);
        return true;
    }

    public void loadRecipeConfig() {
        recipeList.clear();
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS recipe_videos (slot INTEGER PRIMARY KEY, title TEXT, img_path TEXT, video_path TEXT)");
            ResultSet rsCount = st.executeQuery("SELECT COUNT(*) FROM recipe_videos");
            if (rsCount.next() && rsCount.getInt(1) == 0) {
                for (int i = 0; i < 5; i++) {
                    recipeList.add(new VideoItem(i, DEFAULT_TITLES[i], "", DEFAULT_URLS[i]));
                }
                return;
            }
            ResultSet rs = st.executeQuery("SELECT slot, title, img_path, video_path FROM recipe_videos ORDER BY slot ASC");
            while (rs.next()) {
                int slot = rs.getInt("slot");
                String t = rs.getString("title");
                String img = rs.getString("img_path");
                String vid = rs.getString("video_path");
                recipeList.add(new VideoItem(
                    slot,
                    (t != null && !t.isEmpty()) ? t : ("Dish #" + (slot + 1)),
                    (img != null) ? img : "",
                    (vid != null) ? vid : ""
                ));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public void rebuildVideoCards() {
        videoCardsRow.removeAll();
        int count = recipeList.size();
        if (count <= 5) {
            videoCardsRow.setLayout(new GridLayout(1, Math.max(1, count), 8, 0));
        } else {
            videoCardsRow.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 0));
        }

        for (VideoItem item : recipeList) {
            Color c1 = DEFAULT_COLORS1[Math.abs(item.slot) % DEFAULT_COLORS1.length];
            Color c2 = DEFAULT_COLORS2[Math.abs(item.slot) % DEFAULT_COLORS2.length];
            RecipeVideoCard card = new RecipeVideoCard(
                item.slot,
                item.title,
                item.imgPath,
                item.videoPath,
                c1,
                c2,
                () -> openVideoUrl(item.videoPath),
                () -> showRecipeIngredientsDialog(item.title, item.videoPath)
            );
            if (count > 5) {
                card.setPreferredSize(new Dimension(145, 168));
            }
            videoCardsRow.add(card);
        }
        videoCardsRow.revalidate();
        videoCardsRow.repaint();
    }

    private void showRecipeIngredientsDialog(String dishTitle, String videoUrl) {
        if (!ensureLoggedIn()) return;

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Ingredients for " + dishTitle, true);
        dialog.setSize(640, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(0, 0));
        dialog.getContentPane().setBackground(Color.WHITE);

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);
        headerPanel.setBorder(new EmptyBorder(12, 16, 8, 16));

        JLabel lblHeading = new JLabel("Ingredients for " + dishTitle);
        lblHeading.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblHeading.setForeground(new Color(15, 23, 42));
        headerPanel.add(lblHeading, BorderLayout.NORTH);

        JPanel watchGuideBar = new JPanel(new BorderLayout());
        watchGuideBar.setBackground(new Color(240, 253, 244));
        watchGuideBar.setBorder(BorderFactory.createCompoundBorder(
            new EmptyBorder(8, 0, 0, 0),
            BorderFactory.createCompoundBorder(new LineBorder(new Color(187, 247, 208), 1, true), new EmptyBorder(8, 12, 8, 12))
        ));
        watchGuideBar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        JLabel lblGuide = new JLabel("▶  Watch Full Cooking Video (.mp4)");
        lblGuide.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblGuide.setForeground(new Color(0, 136, 72));
        JLabel lblArrow = new JLabel("▸");
        lblArrow.setForeground(new Color(0, 136, 72));
        watchGuideBar.add(lblGuide, BorderLayout.WEST);
        watchGuideBar.add(lblArrow, BorderLayout.EAST);
        watchGuideBar.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { openVideoUrl(videoUrl); }
        });
        headerPanel.add(watchGuideBar, BorderLayout.SOUTH);
        dialog.add(headerPanel, BorderLayout.NORTH);

        JPanel centerBox = new JPanel(new BorderLayout(0, 8));
        centerBox.setBackground(Color.WHITE);
        centerBox.setBorder(new EmptyBorder(4, 16, 10, 16));

        JLabel lblSection = new JLabel("Main Ingredients (Select items to add to your basket):");
        lblSection.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSection.setForeground(new Color(51, 65, 85));
        centerBox.add(lblSection, BorderLayout.NORTH);

        List<Object[]> allProducts = DatabaseHelper.getProducts("ALL", null, "", true);
        JPanel cardsGrid = new JPanel(new GridLayout(0, 3, 10, 10));
        cardsGrid.setBackground(Color.WHITE);

        List<Object[]> selectedIngredients = new ArrayList<>();
        JButton btnConfirmAdd = new JButton("ADD TO BASKET");
        btnConfirmAdd.setEnabled(false);
        btnConfirmAdd.setBackground(new Color(203, 213, 225));
        btnConfirmAdd.setForeground(Color.WHITE);
        btnConfirmAdd.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnConfirmAdd.setPreferredSize(new Dimension(0, 44));
        btnConfirmAdd.setFocusPainted(false);

        int count = 0;
        for (Object[] p : allProducts) {
            int stock = (int) p[5];
            if (stock <= 0) continue;
            if (count >= 6) break;
            count++;

            String name = (String) p[3];
            double price = (double) p[4];
            String imgPath = (String) p[9];

            JPanel itemCard = new JPanel(new BorderLayout(4, 4));
            itemCard.setBackground(Color.WHITE);
            itemCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(6, 6, 6, 6)
            ));

            JLabel lblImg = new JLabel("", SwingConstants.CENTER);
            lblImg.setPreferredSize(new Dimension(120, 75));
            lblImg.setOpaque(true);
            lblImg.setBackground(new Color(248, 250, 252));
            if (imgPath != null && !imgPath.isEmpty() && (imgPath.startsWith("http") || new File(imgPath).exists())) {
                lblImg.setIcon(DatabaseHelper.loadSmartIcon(imgPath));
            } else {
                lblImg.setText("[Product Image]");
            }
            itemCard.add(lblImg, BorderLayout.NORTH);

            JPanel infoBox = new JPanel(new GridLayout(2, 1, 0, 2));
            infoBox.setBackground(Color.WHITE);
            JLabel lblName = new JLabel("<html><b>" + name + "</b></html>");
            lblName.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            JLabel lblPrice = new JLabel(String.format("%,.0f VND", price));
            lblPrice.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lblPrice.setForeground(new Color(15, 23, 42));
            infoBox.add(lblName);
            infoBox.add(lblPrice);
            itemCard.add(infoBox, BorderLayout.CENTER);

            JButton btnSelect = new JButton("BUY");
            btnSelect.setBackground(new Color(236, 253, 245));
            btnSelect.setForeground(new Color(0, 136, 72));
            btnSelect.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnSelect.setBorder(new LineBorder(new Color(0, 136, 72), 1, true));
            btnSelect.setPreferredSize(new Dimension(0, 28));
            btnSelect.setFocusPainted(false);

            btnSelect.addActionListener(e -> {
                if (!selectedIngredients.contains(p)) {
                    selectedIngredients.add(p);
                    btnSelect.setText("SELECTED");
                    btnSelect.setBackground(new Color(0, 136, 72));
                    btnSelect.setForeground(Color.WHITE);
                    itemCard.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(0, 136, 72), 2, true),
                        new EmptyBorder(5, 5, 5, 5)
                    ));
                } else {
                    selectedIngredients.remove(p);
                    btnSelect.setText("BUY");
                    btnSelect.setBackground(new Color(236, 253, 245));
                    btnSelect.setForeground(new Color(0, 136, 72));
                    itemCard.setBorder(BorderFactory.createCompoundBorder(
                        new LineBorder(new Color(226, 232, 240), 1, true),
                        new EmptyBorder(6, 6, 6, 6)
                    ));
                }
                boolean hasSelection = !selectedIngredients.isEmpty();
                btnConfirmAdd.setEnabled(hasSelection);
                btnConfirmAdd.setBackground(hasSelection ? new Color(0, 136, 72) : new Color(203, 213, 225));
                btnConfirmAdd.setText(hasSelection ? "ADD TO BASKET (" + selectedIngredients.size() + " ITEMS)" : "ADD TO BASKET");
            });
            itemCard.add(btnSelect, BorderLayout.SOUTH);
            cardsGrid.add(itemCard);
        }

        JScrollPane scrollIngredients = new JScrollPane(cardsGrid);
        scrollIngredients.setBorder(null);
        centerBox.add(scrollIngredients, BorderLayout.CENTER);
        dialog.add(centerBox, BorderLayout.CENTER);

        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(new EmptyBorder(8, 16, 12, 16));
        btnConfirmAdd.addActionListener(e -> {
            if (!ensureLoggedIn()) return;
            for (Object[] item : selectedIngredients) {
                addToCart((int) item[0], (String) item[3], (double) item[4], (int) item[5]);
            }
            dialog.dispose();
        });
        footerPanel.add(btnConfirmAdd, BorderLayout.CENTER);
        dialog.add(footerPanel, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private void openVideoUrl(String videoPath) {
        if (videoPath == null || videoPath.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "No local video configured for this dish!");
            return;
        }
        File localFile = new File(videoPath.trim());
        if (!localFile.exists()) {
            JOptionPane.showMessageDialog(this,
                "Local video file not found:\n" + localFile.getAbsolutePath() +
                "\n\nPlease upload an .mp4 file in Admin Management -> Video!",
                "Missing Video File", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Desktop.getDesktop().open(localFile);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Unable to play video: " + ex.getMessage());
        }
    }

    private JPanel createQuickBadge(String title, String sub, Color accent, Runnable onClick) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setBackground(new Color(248, 251, 249));
        p.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(225, 232, 228), 1, true), new EmptyBorder(4, 8, 4, 8)));
        p.setCursor(new Cursor(Cursor.HAND_CURSOR));
        JLabel l1 = new JLabel(title, SwingConstants.CENTER);
        l1.setFont(new Font("Segoe UI", Font.BOLD, 11));
        l1.setForeground(accent);
        JLabel l2 = new JLabel(sub, SwingConstants.CENTER);
        l2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        l2.setForeground(Color.DARK_GRAY);
        p.add(l1);
        p.add(l2);
        p.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { onClick.run(); }
        });
        return p;
    }

    public void refreshProducts() {
        productGrid.removeAll();
        for (Object[] p : DatabaseHelper.getProducts(currentMainCat, currentSubCat, txtSearch.getText(), true)) {
            int id = (int) p[0];
            String name = (String) p[3];
            double price = (double) p[4];
            int stock = (int) p[5];
            String promo = (String) p[7];
            String imgPath = (String) p[9];

            JPanel card = new JPanel(new BorderLayout(4, 4));
            card.setBackground(Color.WHITE);
            card.setPreferredSize(new Dimension(170, 225));
            card.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(218, 224, 230), 1, true), new EmptyBorder(4, 8, 4, 8)));

            JLabel lblImg = new JLabel("", SwingConstants.CENTER);
            lblImg.setPreferredSize(new Dimension(150, 95));
            lblImg.setOpaque(true);
            lblImg.setBackground(new Color(248, 250, 252));
            lblImg.setCursor(new Cursor(Cursor.HAND_CURSOR));
            lblImg.setToolTipText("Click to enlarge product image");
            if (imgPath != null && !imgPath.isEmpty() && (imgPath.startsWith("http") || new java.io.File(imgPath).exists())) {
                lblImg.setIcon(DatabaseHelper.loadSmartIcon(imgPath));
            } else {
                lblImg.setText("<html><center><span style='color:#9AA5B1;font-size:11px;'>[Product Image]</span></center></html>");
            }
            lblImg.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    showEnlargedProductImage(id, name, price, stock, promo, imgPath);
                }
            });
            card.add(lblImg, BorderLayout.NORTH);

            String promoBadge = !"None".equals(promo) ? "<span style='background:#E51937;color:white;padding:1px 5px;font-size:10px;font-weight:bold;'>" + promo + "</span><br>" : "";
            card.add(new JLabel("<html>" + promoBadge + "<b>" + name + "</b></html>"), BorderLayout.CENTER);

            JPanel bottomCard = new JPanel(new BorderLayout(0, 4));
            bottomCard.setBackground(Color.WHITE);
            JLabel lblPrice = new JLabel(String.format("%,.0f VND (Stock: %d)", price, stock));
            lblPrice.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblPrice.setForeground(new Color(0, 114, 54));

            JButton btnAdd = new JButton("BUY NOW");
            btnAdd.setBackground(stock > 0 ? new Color(230, 245, 236) : Color.LIGHT_GRAY);
            btnAdd.setForeground(stock > 0 ? new Color(0, 114, 54) : Color.DARK_GRAY);
            btnAdd.setBorder(new LineBorder(new Color(0, 136, 72), 1, true));
            btnAdd.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnAdd.setPreferredSize(new Dimension(150, 30));
            btnAdd.setEnabled(stock > 0);
            btnAdd.addActionListener(e -> {
                if (!ensureLoggedIn()) return;
                addToCart(id, name, price, stock);
            });

            bottomCard.add(lblPrice, BorderLayout.NORTH);
            bottomCard.add(btnAdd, BorderLayout.SOUTH);
            card.add(bottomCard, BorderLayout.SOUTH);
            productGrid.add(card);
        }
        productGrid.revalidate();
        productGrid.repaint();
    }

    private void showEnlargedProductImage(int id, String name, double price, int stock, String promo, String imgPath) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, name, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(520, 520);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(10, 10));
        dlg.getContentPane().setBackground(Color.WHITE);

        BufferedImage loadedImg = null;
        if (imgPath != null && !imgPath.trim().isEmpty()) {
            String cleanPath = imgPath.trim();
            try {
                if (cleanPath.startsWith("http://") || cleanPath.startsWith("https://")) {
                    java.net.URLConnection conn = java.net.URI.create(cleanPath).toURL().openConnection();
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                    conn.setConnectTimeout(4000);
                    conn.setReadTimeout(4000);
                    try (InputStream is = conn.getInputStream()) {
                        loadedImg = ImageIO.read(is);
                    }
                } else {
                    File f1 = new File(cleanPath);
                    File f2 = new File("images", f1.getName());
                    File f3 = new File("src/images", f1.getName());
                    if (f1.exists()) loadedImg = ImageIO.read(f1);
                    else if (f2.exists()) loadedImg = ImageIO.read(f2);
                    else if (f3.exists()) loadedImg = ImageIO.read(f3);
                }
            } catch (Exception ignored) {}

            if (loadedImg == null) {
                ImageIcon smart = DatabaseHelper.loadSmartIcon(cleanPath);
                if (smart != null && smart.getIconWidth() > 0) {
                    loadedImg = new BufferedImage(smart.getIconWidth(), smart.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
                    Graphics2D gTmp = loadedImg.createGraphics();
                    smart.paintIcon(null, gTmp, 0, 0);
                    gTmp.dispose();
                }
            }
        }

        final BufferedImage finalImg = loadedImg;
        JPanel zoomCanvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int pad = 16;
                int availW = getWidth() - pad * 2;
                int availH = getHeight() - pad * 2;
                if (finalImg != null && availW > 0 && availH > 0) {
                    double maxAllowedScale = (finalImg.getWidth() <= 140) ? 1.8 : 1.2;
                    double scale = Math.min(maxAllowedScale, Math.min((double) availW / finalImg.getWidth(), (double) availH / finalImg.getHeight()));
                    int drawW = (int) Math.round(finalImg.getWidth() * scale);
                    int drawH = (int) Math.round(finalImg.getHeight() * scale);
                    int x = (getWidth() - drawW) / 2;
                    int y = (getHeight() - drawH) / 2;
                    g2.drawImage(finalImg, x, y, drawW, drawH, null);
                } else {
                    g2.setColor(new Color(148, 163, 184));
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                    String msg = "[No Product Image Available]";
                    int sw = g2.getFontMetrics().stringWidth(msg);
                    g2.drawString(msg, (getWidth() - sw) / 2, getHeight() / 2);
                }
                g2.dispose();
            }
        };
        zoomCanvas.setBackground(new Color(248, 250, 252));
        dlg.add(zoomCanvas, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setBackground(Color.WHITE);
        bottom.setBorder(new EmptyBorder(10, 16, 14, 16));

        String promoTag = (promo != null && !"None".equals(promo)) ? " [" + promo + "]" : "";
        JLabel lblInfo = new JLabel("<html><b style='font-size:15px;'>" + name + promoTag + "</b><br>"
                + "<span style='color:#007236; font-size:14px; font-weight:bold;'>" + String.format("%,.0f VND", price) + "</span>"
                + " &nbsp;|&nbsp; <span style='color:#555;'>Stock: " + stock + "</span></html>");
        bottom.add(lblInfo, BorderLayout.CENTER);

        JButton btnBuyBig = new JButton("BUY NOW");
        btnBuyBig.setBackground(new Color(0, 136, 72));
        btnBuyBig.setForeground(Color.WHITE);
        btnBuyBig.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnBuyBig.setPreferredSize(new Dimension(120, 38));
        btnBuyBig.setEnabled(stock > 0);
        btnBuyBig.addActionListener(ev -> {
            if (!ensureLoggedIn()) return;
            addToCart(id, name, price, stock);
            dlg.dispose();
        });
        bottom.add(btnBuyBig, BorderLayout.EAST);

        dlg.add(bottom, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void addToCart(int id, String name, double price, int maxStock) {
        if (!ensureLoggedIn()) return;
        for (int i = 0; i < cartModel.getRowCount(); i++) {
            if ((int) cartModel.getValueAt(i, 0) == id) {
                int qty = (int) cartModel.getValueAt(i, 2);
                if (qty + 1 > maxStock) { JOptionPane.showMessageDialog(this, "Exceeds available stock!"); return; }
                cartModel.setValueAt(qty + 1, i, 2);
                cartModel.setValueAt(String.format("%,.0f", (qty + 1) * price), i, 4);
                updateTotal();
                return;
            }
        }
        cartModel.addRow(new Object[]{id, name, 1, price, String.format("%,.0f", price)});
        updateTotal();
    }

    private double updateTotal() {
        double sum = 0;
        for (int i = 0; i < cartModel.getRowCount(); i++) sum += ((int) cartModel.getValueAt(i, 2)) * ((double) cartModel.getValueAt(i, 3));
        lblTotal.setText(String.format("Total Amount: %,.0f VND", sum));
        return sum;
    }

    private String appliedVoucherCode = "";
    private double appliedDiscountAmount = 0.0;
    private String lastOrderId = "";
    private String lastOrderDateStr = "";
    private static final String STORE_HOTLINE = "1900 1908";

    private boolean processCheckout(double finalPayableTotal) {
        if (!ensureLoggedIn()) return false;
        if (cartModel.getRowCount() == 0) { JOptionPane.showMessageDialog(this, "Your cart is empty!"); return false; }

        List<Object[]> items = new ArrayList<>();
        StringBuilder itemsSummaryBuilder = new StringBuilder();
        for (int i = 0; i < cartModel.getRowCount(); i++) {
            Object idObj = cartModel.getValueAt(i, 0);
            Object nameObj = cartModel.getValueAt(i, 1);
            Object qtyObj = cartModel.getValueAt(i, 2);
            Object priceObj = cartModel.getValueAt(i, 3);
            items.add(new Object[]{idObj, nameObj, qtyObj, priceObj});
            itemsSummaryBuilder.append(nameObj).append(" (x").append(qtyObj).append("), ");
        }
        if (!appliedVoucherCode.isEmpty() && appliedDiscountAmount > 0) {
            itemsSummaryBuilder.append("[Voucher ").append(appliedVoucherCode).append(": -").append(String.format("%,.0f", appliedDiscountAmount)).append(" VND], ");
        }
        String itemsSummary = itemsSummaryBuilder.length() > 2
                ? itemsSummaryBuilder.substring(0, itemsSummaryBuilder.length() - 2)
                : "Bach Hoa XANH Order";

        if (DatabaseHelper.checkoutOrderFIFO(customerLabel, currentUsername, staffName, "Morning Shift (6AM-2PM)", items, finalPayableTotal)) {
            if (!appliedVoucherCode.isEmpty() && appliedDiscountAmount > 0) {
                DatabaseHelper.consumeVoucherUsage(appliedVoucherCode);
            }
            saveOrderRecordToHistory(itemsSummary, finalPayableTotal, selectedPaymentMethod);

            int earnedPts = Math.max(5, (int) (finalPayableTotal / 10000));
            JOptionPane.showMessageDialog(this, "Checkout & FIFO Stock Dispatch Successful! Earned +" + earnedPts + " loyalty points.");
            cartModel.setRowCount(0);
            appliedVoucherCode = "";
            appliedDiscountAmount = 0.0;
            updateTotal();
            refreshProducts();
            onPurchaseDone.run();
            return true;
        }
        return false;
    }

    private void saveOrderRecordToHistory(String itemsSummary, double totalAmount, String paymentMethod) {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db")) {
            try (Statement st = conn.createStatement()) {
                st.execute("PRAGMA busy_timeout = 5000");
                st.execute("CREATE TABLE IF NOT EXISTS orders (" +
                        "order_id TEXT PRIMARY KEY, " +
                        "customer_username TEXT, " +
                        "customer_name TEXT, " +
                        "order_date TEXT, " +
                        "items_summary TEXT, " +
                        "total_amount REAL, " +
                        "payment_method TEXT, " +
                        "status TEXT DEFAULT 'COMPLETED', " +
                        "return_reason TEXT)");
                try { st.execute("ALTER TABLE orders ADD COLUMN packing_staff TEXT DEFAULT ''"); } catch (Exception ignored) {}
            }
            lastOrderId = "ORD-" + new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
            lastOrderDateStr = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date());
            String dbDateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());
            String uName = (currentUsername != null && !currentUsername.trim().isEmpty()) ? currentUsername.trim() : "khach1";
            String cName = (customerLabel != null && !customerLabel.trim().isEmpty()) ? customerLabel : uName;
            String packer = (staffName != null && !staffName.trim().isEmpty()) ? staffName : "Warehouse Staff";

            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO orders (order_id, customer_username, customer_name, order_date, items_summary, total_amount, payment_method, status, return_reason, packing_staff) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, 'COMPLETED', '', ?)")) {
                ps.setString(1, lastOrderId);
                ps.setString(2, uName);
                ps.setString(3, cName);
                ps.setString(4, dbDateStr);
                ps.setString(5, itemsSummary);
                ps.setDouble(6, totalAmount);
                ps.setString(7, paymentMethod);
                ps.setString(8, packer);
                ps.executeUpdate();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Order History Save Error: " + ex.getMessage());
        }
    }

    private String selectedPaymentMethod = "COD";

    private void showPaymentDialogAndCheckout() {
        if (!ensureLoggedIn()) return;
        if (cartModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Your cart is empty! Please add products first.", "Empty Cart", JOptionPane.WARNING_MESSAGE);
            return;
        }

        final double subtotalAmount = updateTotal();
        appliedVoucherCode = "";
        appliedDiscountAmount = 0.0;
        String previewDate = new SimpleDateFormat("dd/MM/yyyy").format(new Date());
        String packerName = (staffName != null && !staffName.trim().isEmpty()) ? staffName : "Warehouse Staff";

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setPreferredSize(new Dimension(520, 540));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(6, 6, 6, 6));

        JPanel billSection = new JPanel(new BorderLayout(0, 6));
        billSection.setBackground(new Color(248, 251, 249));
        billSection.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0, 136, 72), 1, true),
                "ORDER SUMMARY / ONLINE RECEIPT (" + customerLabel + ")",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                new Color(0, 114, 54)
            ),
            new EmptyBorder(6, 8, 6, 8)
        ));

        JLabel lblMeta = new JLabel(
            "<html><b>Date:</b> " + previewDate +
            " &nbsp;|&nbsp; <b>Packing Staff (Online):</b> " + packerName +
            " &nbsp;|&nbsp; <b>Hotline:</b> " + STORE_HOTLINE + "</html>"
        );
        lblMeta.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblMeta.setForeground(new Color(51, 65, 85));
        billSection.add(lblMeta, BorderLayout.NORTH);

        DefaultTableModel billModel = new DefaultTableModel(new String[]{"Product Name", "Qty", "Unit Price", "Subtotal"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        int totalItemsCount = 0;
        for (int i = 0; i < cartModel.getRowCount(); i++) {
            String pName = String.valueOf(cartModel.getValueAt(i, 1));
            int qty = Integer.parseInt(String.valueOf(cartModel.getValueAt(i, 2)));
            double unitPrice = Double.parseDouble(String.valueOf(cartModel.getValueAt(i, 3)));
            double sub = qty * unitPrice;
            totalItemsCount += qty;
            billModel.addRow(new Object[]{
                pName,
                qty,
                String.format("%,.0f VND", unitPrice),
                String.format("%,.0f VND", sub)
            });
        }

        JTable billTable = new JTable(billModel);
        billTable.setRowHeight(26);
        billTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        billTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        billTable.getColumnModel().getColumn(1).setMaxWidth(50);
        billTable.getColumnModel().getColumn(2).setPreferredWidth(105);
        billTable.getColumnModel().getColumn(3).setPreferredWidth(115);

        JScrollPane billScroll = new JScrollPane(billTable);
        billScroll.setPreferredSize(new Dimension(480, 125));
        billSection.add(billScroll, BorderLayout.CENTER);

        // --- VOUCHER / PROMO CODE ROW ---
        JPanel voucherRow = new JPanel(new BorderLayout(6, 4));
        voucherRow.setOpaque(false);
        voucherRow.setBorder(new EmptyBorder(4, 0, 4, 0));

        JTextField txtPromoCode = new JTextField();
        txtPromoCode.setToolTipText("Enter promo code (e.g. BHX10, GIAM20K, NEW50K)");
        JButton btnApplyPromo = new JButton("Apply Code");
        btnApplyPromo.setBackground(new Color(0, 119, 182));
        btnApplyPromo.setForeground(Color.WHITE);
        btnApplyPromo.setFont(new Font("Segoe UI", Font.BOLD, 12));

        JLabel lblVoucherStatus = new JLabel("Available codes: BHX10, GIAM20K, NEW50K");
        lblVoucherStatus.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblVoucherStatus.setForeground(new Color(71, 85, 105));

        JPanel promoInputGroup = new JPanel(new BorderLayout(6, 0));
        promoInputGroup.setOpaque(false);
        promoInputGroup.add(new JLabel("<html><b>Promo Code:</b></html>"), BorderLayout.WEST);
        promoInputGroup.add(txtPromoCode, BorderLayout.CENTER);
        promoInputGroup.add(btnApplyPromo, BorderLayout.EAST);

        voucherRow.add(promoInputGroup, BorderLayout.NORTH);
        voucherRow.add(lblVoucherStatus, BorderLayout.SOUTH);

        JPanel billFooter = new JPanel(new BorderLayout());
        billFooter.setOpaque(false);
        JLabel lblSummaryCount = new JLabel("Items: " + totalItemsCount + " | Subtotal: " + String.format("%,.0f VND", subtotalAmount));
        lblSummaryCount.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblSummaryCount.setForeground(new Color(55, 65, 81));

        JLabel lblSummaryTotal = new JLabel(String.format("TOTAL PAYMENT: %,.0f VND", subtotalAmount));
        lblSummaryTotal.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblSummaryTotal.setForeground(new Color(229, 25, 55));

        billFooter.add(lblSummaryCount, BorderLayout.WEST);
        billFooter.add(lblSummaryTotal, BorderLayout.EAST);

        JPanel billBottomStack = new JPanel(new BorderLayout(0, 4));
        billBottomStack.setOpaque(false);
        billBottomStack.add(voucherRow, BorderLayout.NORTH);
        billBottomStack.add(billFooter, BorderLayout.SOUTH);
        billSection.add(billBottomStack, BorderLayout.SOUTH);

        btnApplyPromo.addActionListener(e -> {
            String codeInput = txtPromoCode.getText().trim().toUpperCase();
            String[] msg = new String[1];
            double disc = DatabaseHelper.calculateVoucherDiscount(codeInput, subtotalAmount, msg);
            if (disc >= 0) {
                appliedVoucherCode = codeInput;
                appliedDiscountAmount = disc;
                double finalAmt = Math.max(0, subtotalAmount - disc);
                lblVoucherStatus.setForeground(new Color(0, 136, 72));
                lblVoucherStatus.setText("✓ " + msg[0]);
                lblSummaryTotal.setText(String.format("TOTAL PAYMENT: %,.0f VND", finalAmt));
            } else {
                appliedVoucherCode = "";
                appliedDiscountAmount = 0.0;
                lblVoucherStatus.setForeground(new Color(229, 25, 55));
                lblVoucherStatus.setText("✗ " + msg[0]);
                lblSummaryTotal.setText(String.format("TOTAL PAYMENT: %,.0f VND", subtotalAmount));
            }
        });

        panel.add(billSection, BorderLayout.NORTH);

        JPanel paySection = new JPanel(new BorderLayout(6, 6));
        paySection.setBackground(Color.WHITE);
        paySection.add(new JLabel("<html><b>Select Payment Method:</b></html>"), BorderLayout.NORTH);

        JRadioButton rbCod = new JRadioButton("Cash on Delivery (COD)", true);
        JRadioButton rbCard = new JRadioButton("Credit / Debit Card (Visa, Mastercard)");
        JRadioButton rbMomo = new JRadioButton("MoMo E-Wallet");
        JRadioButton rbBank = new JRadioButton("Bank Transfer (Card / Account)");
        rbCod.setBackground(Color.WHITE);
        rbCard.setBackground(Color.WHITE);
        rbMomo.setBackground(Color.WHITE);
        rbBank.setBackground(Color.WHITE);

        ButtonGroup group = new ButtonGroup();
        group.add(rbCod); group.add(rbCard); group.add(rbMomo); group.add(rbBank);

        JPanel radioPanel = new JPanel(new GridLayout(4, 1, 2, 2));
        radioPanel.setBackground(Color.WHITE);
        radioPanel.add(rbCod); radioPanel.add(rbCard); radioPanel.add(rbMomo); radioPanel.add(rbBank);

        JTextField txtDetail = new JTextField();
        txtDetail.setBorder(BorderFactory.createTitledBorder("Payment Details / Card Number / Phone (Optional for COD)"));

        JPanel centerBox = new JPanel(new BorderLayout(4, 6));
        centerBox.setBackground(Color.WHITE);
        centerBox.add(radioPanel, BorderLayout.NORTH);
        centerBox.add(txtDetail, BorderLayout.CENTER);
        paySection.add(centerBox, BorderLayout.CENTER);

        panel.add(paySection, BorderLayout.CENTER);

        int res = JOptionPane.showConfirmDialog(this, panel, "Checkout & Online Payment Bill", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String detail = txtDetail.getText().trim();
        if (rbCard.isSelected()) {
            selectedPaymentMethod = "CREDIT_CARD";
            if (detail.isEmpty()) { JOptionPane.showMessageDialog(this, "Please enter your Credit Card number!"); return; }
        } else if (rbMomo.isSelected()) {
            selectedPaymentMethod = "MOMO";
            if (detail.isEmpty()) { JOptionPane.showMessageDialog(this, "Please enter your MoMo phone number!"); return; }
        } else if (rbBank.isSelected()) {
            selectedPaymentMethod = "BANK_TRANSFER";
            if (detail.isEmpty()) { JOptionPane.showMessageDialog(this, "Please enter your Bank Card / Account number!"); return; }
        } else {
            selectedPaymentMethod = "COD";
        }

        final double finalPayable = Math.max(0, subtotalAmount - appliedDiscountAmount);

        StringBuilder receiptLines = new StringBuilder();
        for (int i = 0; i < billModel.getRowCount(); i++) {
            receiptLines.append("• ")
                .append(billModel.getValueAt(i, 0))
                .append("  x").append(billModel.getValueAt(i, 1))
                .append("  =  ").append(billModel.getValueAt(i, 3))
                .append("\n");
        }

        String discountLine = (appliedDiscountAmount > 0)
            ? String.format("Promo Code (%s): -%,.0f VND\n", appliedVoucherCode, appliedDiscountAmount)
            : "";

        if (processCheckout(finalPayable)) {
            JOptionPane.showMessageDialog(
                this,
                "=== BACH HOA XANH ONLINE RECEIPT ===\n\n" +
                "Invoice No: " + lastOrderId + "\n" +
                "Date: " + lastOrderDateStr + "\n" +
                "Customer: " + customerLabel + "\n" +
                "Packing Staff (Online): " + packerName + "\n" +
                "Support / Return Hotline: " + STORE_HOTLINE + "\n\n" +
                receiptLines +
                "\n----------------------------------------\n" +
                String.format("Subtotal: %,.0f VND\n", subtotalAmount) +
                discountLine +
                String.format("Total Paid: %,.0f VND\n", finalPayable) +
                "Payment Method: " + selectedPaymentMethod +
                (detail.isEmpty() ? "" : "\nReference: " + detail),
                "Payment Confirmed",
                JOptionPane.INFORMATION_MESSAGE
            );
        }
    }
}

class RecipeVideoCard extends JPanel {
    private final List<BufferedImage> videoFrames = new ArrayList<>();
    private Image bgGifOrPhoto = null;
    private boolean isAnimatedGif = false;
    private int currentFrameIdx = 0;
    private float animPhase = (float) (Math.random() * Math.PI * 2);

    public RecipeVideoCard(int slot, String title, String imagePath, String videoPath, Color c1, Color c2, Runnable onPlayVideo, Runnable onBuyIngredients) {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(205, 228, 214), 1, true));
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        File frameDir = new File("videos/frames_" + slot);
        if (imagePath != null && !imagePath.isEmpty() && new File(imagePath).isDirectory()) {
            frameDir = new File(imagePath);
        }
        if (frameDir.exists() && frameDir.isDirectory()) {
            File[] frameFiles = frameDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".jpg") || name.toLowerCase().endsWith(".png"));
            if (frameFiles != null && frameFiles.length > 0) {
                Arrays.sort(frameFiles, Comparator.comparing(File::getName));
                for (File ff : frameFiles) {
                    try {
                        BufferedImage bi = ImageIO.read(ff);
                        if (bi != null) videoFrames.add(bi);
                    } catch (Exception ignored) {}
                }
            }
        }

        if (videoFrames.isEmpty()) {
            List<File> candidates = new ArrayList<>();
            if (imagePath != null && !imagePath.isEmpty()) candidates.add(new File(imagePath));
            if (videoPath != null && !videoPath.isEmpty()) {
                String base = videoPath.replaceFirst("\\.[^.]+$", "");
                candidates.add(new File(base + ".gif"));
            }
            candidates.add(new File("videos/video_" + slot + ".gif"));

            for (File f : candidates) {
                if (f.exists() && f.isFile()) {
                    String lower = f.getName().toLowerCase();
                    if (lower.endsWith(".gif")) {
                        bgGifOrPhoto = Toolkit.getDefaultToolkit().createImage(f.getAbsolutePath());
                        isAnimatedGif = true;
                    } else {
                        bgGifOrPhoto = new ImageIcon(f.getAbsolutePath()).getImage();
                    }
                    break;
                }
            }
        }

        JPanel artPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int w = getWidth(), h = getHeight();

                if (!videoFrames.isEmpty()) {
                    BufferedImage frame = videoFrames.get(currentFrameIdx % videoFrames.size());
                    g2.drawImage(frame, 0, 0, w, h, null);
                } else if (bgGifOrPhoto != null) {
                    if (isAnimatedGif) {
                        g2.drawImage(bgGifOrPhoto, 0, 0, w, h, this);
                    } else {
                        int zoom = (int) (10 + 10 * Math.sin(animPhase));
                        int offsetX = (int) (5 * Math.cos(animPhase * 0.7));
                        g2.drawImage(bgGifOrPhoto, -zoom + offsetX, -zoom, w + zoom * 2, h + zoom * 2, null);
                    }
                } else {
                    int shiftX = (int) (w * 0.3 * Math.sin(animPhase));
                    int shiftY = (int) (h * 0.3 * Math.cos(animPhase));
                    g2.setPaint(new GradientPaint(shiftX, shiftY, c1, w - shiftX, h - shiftY, c2));
                    g2.fillRect(0, 0, w, h);

                    int pulse = (int) (6 * Math.sin(animPhase * 1.5));
                    g2.setColor(new Color(255, 255, 255, 45));
                    g2.fillOval(w / 2 - 42 - pulse, h / 2 - 46 - pulse, 84 + pulse * 2, 84 + pulse * 2);

                    g2.setColor(new Color(255, 255, 255, 220));
                    g2.fillOval(w / 2 - 30, h / 2 - 34, 60, 60);

                    int sway = (int) (3 * Math.sin(animPhase * 2));
                    g2.setColor(c1.darker());
                    g2.fillOval(w / 2 - 21 + sway, h / 2 - 21, 23, 17);
                    g2.setColor(new Color(240, 175, 45));
                    g2.fillOval(w / 2 - 1 + sway, h / 2 - 17, 23, 19);
                    g2.setColor(new Color(42, 150, 72));
                    g2.fillOval(w / 2 - 13 + sway, h / 2 - 5, 27, 13);
                }

                g2.setColor(new Color(0, 0, 0, 145));
                g2.fillOval(w - 28, 6, 20, 20);
                g2.setColor(Color.WHITE);
                g2.fillPolygon(new int[]{w - 20, w - 20, w - 13}, new int[]{11, 21, 16}, 3);

                g2.setPaint(new GradientPaint(0, h - 42, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 220)));
                g2.fillRect(0, h - 42, w, 42);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g2.drawString(title, 7, h - 8);
                g2.dispose();
            }
        };

        Timer bgLoopTimer = new Timer(65, e -> {
            if (artPanel.isShowing()) {
                if (!videoFrames.isEmpty()) {
                    currentFrameIdx = (currentFrameIdx + 1) % videoFrames.size();
                } else {
                    animPhase += 0.08f;
                }
                artPanel.repaint();
            }
        });
        bgLoopTimer.start();

        artPanel.setToolTipText("Click to open full screen video");
        artPanel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (onPlayVideo != null) onPlayVideo.run();
            }
        });
        add(artPanel, BorderLayout.CENTER);

        JButton btnBuy = new JButton("BUY INGREDIENTS");
        btnBuy.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btnBuy.setForeground(new Color(0, 136, 72));
        btnBuy.setBackground(Color.WHITE);
        btnBuy.setFocusPainted(false);
        btnBuy.setMargin(new Insets(2, 2, 2, 2));
        btnBuy.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(215, 232, 222)));
        btnBuy.setPreferredSize(new Dimension(0, 26));
        btnBuy.addActionListener(e -> { if (onBuyIngredients != null) onBuyIngredients.run(); });
        add(btnBuy, BorderLayout.SOUTH);
    }
}
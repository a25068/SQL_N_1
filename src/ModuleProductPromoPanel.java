import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.nio.file.*;
import java.util.List;

public class ModuleProductPromoPanel extends JPanel {
    private DefaultTableModel prodModel;
    private JTable prodTable;
    private DefaultTableModel promoReportModel;
    private DefaultTableModel voucherModel;
    private JTable voucherTable;

    public ModuleProductPromoPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(240, 244, 248));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        // =====================================================================
        // TAB 1: PRODUCT CATALOG, VISIBILITY, IMAGES & PROMOTIONS
        // =====================================================================
        JPanel catalogPanel = new JPanel(new BorderLayout(10, 10));
        catalogPanel.setBackground(new Color(240, 244, 248));
        catalogPanel.setBorder(new EmptyBorder(12, 15, 12, 15));

        JPanel topBar = new JPanel(new BorderLayout(0, 8));
        topBar.setBackground(new Color(240, 244, 248));
        JLabel lblTitle = new JLabel("PRODUCT CATALOG, VISIBILITY, IMAGES & PROMOTIONS");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(new Color(0, 114, 54));
        topBar.add(lblTitle, BorderLayout.NORTH);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnBar.setBackground(new Color(240, 244, 248));
        JButton btnAdd = new JButton("+ Add Product");
        btnAdd.setBackground(new Color(0, 136, 72));
        btnAdd.setForeground(Color.WHITE);
        btnAdd.addActionListener(e -> showProductDialog(false));

        JButton btnEdit = new JButton("✎ Edit Product / Hide-Show / Promo");
        btnEdit.setBackground(new Color(255, 193, 7));
        btnEdit.addActionListener(e -> showProductDialog(true));

        JButton btnDel = new JButton("🗑 Delete");
        btnDel.setBackground(new Color(229, 25, 55));
        btnDel.setForeground(Color.WHITE);
        btnDel.addActionListener(e -> {
            int r = prodTable.getSelectedRow();
            if (r >= 0) {
                if (JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this product?", "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    DatabaseHelper.deleteProduct((int) prodModel.getValueAt(r, 0));
                    reloadAll();
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a product to delete!");
            }
        });

        btnBar.add(btnAdd);
        btnBar.add(btnEdit);
        btnBar.add(btnDel);
        topBar.add(btnBar, BorderLayout.SOUTH);
        catalogPanel.add(topBar, BorderLayout.NORTH);

        prodModel = new DefaultTableModel(new String[]{"ID", "Main Category", "Subcategory", "Product Name", "Price", "Stock", "Alert Level", "Promotion Campaign", "Visibility", "Image"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        prodTable = new JTable(prodModel);
        prodTable.setRowHeight(28);
        catalogPanel.add(new JScrollPane(prodTable), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 6));
        bottomPanel.setPreferredSize(new Dimension(1000, 180));
        bottomPanel.setBackground(new Color(240, 244, 248));
        JLabel lblRep = new JLabel("📊 ANNUAL REPORT: ORDER COUNT & REVENUE BY PROMOTION CAMPAIGN (2026)");
        lblRep.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblRep.setForeground(new Color(0, 114, 54));
        bottomPanel.add(lblRep, BorderLayout.NORTH);

        promoReportModel = new DefaultTableModel(new String[]{"Promotion Campaign Name", "Total Orders Placed", "Campaign Revenue"}, 0);
        JTable repTable = new JTable(promoReportModel);
        repTable.setRowHeight(26);
        bottomPanel.add(new JScrollPane(repTable), BorderLayout.CENTER);
        catalogPanel.add(bottomPanel, BorderLayout.SOUTH);

        // =====================================================================
        // TAB 2: PROMO CODES & VOUCHERS MANAGEMENT
        // =====================================================================
        JPanel voucherPanel = new JPanel(new BorderLayout(10, 10));
        voucherPanel.setBackground(new Color(240, 244, 248));
        voucherPanel.setBorder(new EmptyBorder(12, 15, 12, 15));

        JPanel vTopBar = new JPanel(new BorderLayout(0, 8));
        vTopBar.setBackground(new Color(240, 244, 248));
        JLabel lblVTitle = new JLabel("DISCOUNT VOUCHERS & PROMO CODES MANAGEMENT");
        lblVTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblVTitle.setForeground(new Color(0, 114, 54));
        vTopBar.add(lblVTitle, BorderLayout.NORTH);

        JPanel vBtnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        vBtnBar.setBackground(new Color(240, 244, 248));

        JButton btnAddVoucher = new JButton("+ Create Promo Code");
        btnAddVoucher.setBackground(new Color(0, 136, 72));
        btnAddVoucher.setForeground(Color.WHITE);
        btnAddVoucher.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnAddVoucher.addActionListener(e -> showCreateVoucherDialog());

        JButton btnDelVoucher = new JButton("🗑 Delete Promo Code");
        btnDelVoucher.setBackground(new Color(229, 25, 55));
        btnDelVoucher.setForeground(Color.WHITE);
        btnDelVoucher.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnDelVoucher.addActionListener(e -> {
            int r = voucherTable.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Please select a promo code to delete!");
                return;
            }
            String code = voucherModel.getValueAt(r, 0).toString();
            DatabaseHelper.deleteVoucher(code);
            reloadAll();
        });

        vBtnBar.add(btnAddVoucher);
        vBtnBar.add(btnDelVoucher);
        vTopBar.add(vBtnBar, BorderLayout.SOUTH);
        voucherPanel.add(vTopBar, BorderLayout.NORTH);

        voucherModel = new DefaultTableModel(
            new String[]{"Promo Code", "Discount Type", "Discount Value", "Minimum Order", "Remaining Uses", "Description"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        voucherTable = new JTable(voucherModel);
        voucherTable.setRowHeight(28);
        voucherTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        voucherTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        voucherTable.getTableHeader().setBackground(new Color(0, 114, 54));
        voucherTable.getTableHeader().setForeground(Color.WHITE);
        voucherPanel.add(new JScrollPane(voucherTable), BorderLayout.CENTER);

        tabs.addTab("Products & Campaigns", catalogPanel);
        tabs.addTab("Promo Codes & Vouchers", voucherPanel);
        add(tabs, BorderLayout.CENTER);

        reloadAll();
    }

    public void reloadAll() {
        prodModel.setRowCount(0);
        for (Object[] r : DatabaseHelper.getProducts("ALL", null, "", false)) {
            prodModel.addRow(new Object[]{r[0], r[1], r[2], r[3], String.format("%,.0f", (double) r[4]), r[5], r[6], r[7], r[8], r[9]});
        }
        promoReportModel.setRowCount(0);
        for (Object[] r : DatabaseHelper.getPromoReport()) promoReportModel.addRow(r);

        if (voucherModel != null) {
            voucherModel.setRowCount(0);
            for (Object[] v : DatabaseHelper.getAllVouchers()) voucherModel.addRow(v);
        }
    }

    private void showCreateVoucherDialog() {
        JTextField txtCode = new JTextField();
        JComboBox<String> cbType = new JComboBox<>(new String[]{"PERCENT", "FIXED"});
        JTextField txtVal = new JTextField("15");
        JTextField txtMinOrder = new JTextField("100000");
        JTextField txtLimit = new JTextField("50");
        JTextField txtDesc = new JTextField("Special Discount Voucher");

        Object[] fields = {
            "Promo Code (e.g., BHX15, SALE50K):", txtCode,
            "Discount Type (PERCENT = %, FIXED = VND):", cbType,
            "Discount Value (% or VND):", txtVal,
            "Minimum Order Amount (VND):", txtMinOrder,
            "Usage Limit (Quantity):", txtLimit,
            "Description:", txtDesc
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Create New Promo Code", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String code = txtCode.getText().trim().toUpperCase();
            if (code.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Promo code cannot be empty!");
                return;
            }
            for (int i = 0; i < voucherModel.getRowCount(); i++) {
                if (code.equalsIgnoreCase(voucherModel.getValueAt(i, 0).toString().trim())) {
                    JOptionPane.showMessageDialog(this, "Promo code \"" + code + "\" already exists!", "Duplicate Promo Code", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            try {
                String type = String.valueOf(cbType.getSelectedItem());
                double val = Double.parseDouble(txtVal.getText().trim().replaceAll("[^0-9.]", ""));
                double minOrd = Double.parseDouble(txtMinOrder.getText().trim().replaceAll("[^0-9.]", ""));
                int limit = Integer.parseInt(txtLimit.getText().trim());
                DatabaseHelper.addOrUpdateVoucher(code, type, val, minOrd, limit, txtDesc.getText().trim());
                reloadAll();
                JOptionPane.showMessageDialog(this, "Promo code '" + code + "' created successfully!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid numeric input!");
            }
        }
    }

    private void showProductDialog(boolean isEdit) {
        int row = prodTable.getSelectedRow();
        if (isEdit && row < 0) {
            JOptionPane.showMessageDialog(this, "Select a product to edit!");
            return;
        }

        JComboBox<String> cbMain = new JComboBox<>();
        for (String k : CategoryMenuPanel.CATEGORY_TREE.keySet()) {
            if (!"ALL PRODUCTS".equals(k) && !"FLASH PROMOTIONS".equals(k)) cbMain.addItem(k);
        }
        JComboBox<String> cbSub = new JComboBox<>();
        cbMain.addActionListener(e -> {
            cbSub.removeAllItems();
            List<String> subs = CategoryMenuPanel.CATEGORY_TREE.get((String) cbMain.getSelectedItem());
            if (subs != null) subs.forEach(cbSub::addItem);
        });
        cbMain.setSelectedIndex(0);

        JTextField txtName = new JTextField(isEdit ? prodModel.getValueAt(row, 3).toString() : "");
        String cleanOldPrice = isEdit ? prodModel.getValueAt(row, 4).toString().replaceAll("[^0-9]", "") : "";
        JTextField txtPrice = new JTextField(cleanOldPrice);

        JButton btnAddZeros = new JButton("+000");
        btnAddZeros.setToolTipText("Append 000 to price");
        btnAddZeros.addActionListener(e -> {
            String cur = txtPrice.getText().replaceAll("[^0-9]", "");
            txtPrice.setText((cur.isEmpty() ? "1" : cur) + "000");
            txtPrice.requestFocusInWindow();
        });
        JPanel priceBox = new JPanel(new BorderLayout(5, 0));
        priceBox.add(txtPrice, BorderLayout.CENTER);
        priceBox.add(btnAddZeros, BorderLayout.EAST);

        JTextField txtStock = new JTextField(isEdit ? prodModel.getValueAt(row, 5).toString() : "30");
        JTextField txtAlert = new JTextField(isEdit ? prodModel.getValueAt(row, 6).toString() : "15");
        JComboBox<String> cbPromo = new JComboBox<>(new String[]{"None", "Lunar New Year 2026", "Super Spice Sale 2026", "Fresh Daily Deals 2026", "Noodle Festival 2026"});
        if (isEdit) cbPromo.setSelectedItem(prodModel.getValueAt(row, 7));
        JCheckBox chkVisible = new JCheckBox("Visible in Storefront", !isEdit || "Visible".equals(prodModel.getValueAt(row, 8)));
        JTextField txtImg = new JTextField(isEdit && prodModel.getValueAt(row, 9) != null ? prodModel.getValueAt(row, 9).toString() : "");
        txtImg.setEditable(true);

        JButton btnBrowse = new JButton("Choose Image...");
        btnBrowse.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new FileNameExtensionFilter("Images (JPG, PNG)", "jpg", "jpeg", "png"));
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    File f = fc.getSelectedFile();
                    new File("images").mkdirs();
                    String destName = System.currentTimeMillis() + "_" + f.getName();
                    Files.copy(f.toPath(), Paths.get("images", destName), StandardCopyOption.REPLACE_EXISTING);
                    txtImg.setText("images/" + destName);
                } catch (Exception ex) { ex.printStackTrace(); }
            }
        });
        JPanel imgBox = new JPanel(new BorderLayout(5, 0));
        imgBox.add(txtImg, BorderLayout.CENTER);
        imgBox.add(btnBrowse, BorderLayout.EAST);

        Object[] fields = isEdit
                ? new Object[]{"Product Name:", txtName, "Unit Price (VND):", priceBox, "Stock Quantity:", txtStock, "Low Stock Alert Level:", txtAlert, "Promotion Campaign:", cbPromo, "Product Image:", imgBox, chkVisible}
                : new Object[]{"Main Category:", cbMain, "Subcategory:", cbSub, "Product Name:", txtName, "Unit Price (VND):", priceBox, "Stock Quantity:", txtStock, "Low Stock Alert Level:", txtAlert, "Promotion Campaign:", cbPromo, "Product Image:", imgBox, chkVisible};

        if (JOptionPane.showConfirmDialog(this, fields, isEdit ? "Update Product" : "Add New Product", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String prodName = txtName.getText().trim();
            if (prodName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Product name cannot be empty!");
                return;
            }
            int excludeId = isEdit ? (int) prodModel.getValueAt(row, 0) : -1;
            if (DatabaseHelper.isProductNameExists(prodName, excludeId)) {
                JOptionPane.showMessageDialog(this, "Product \"" + prodName + "\" already exists and cannot be added again!", "Duplicate Product", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                String rawPrice = txtPrice.getText().trim().replaceAll("[.,\\s]", "");
                double parsedPrice = Double.parseDouble(rawPrice);
                int parsedStock = Integer.parseInt(txtStock.getText().trim());
                int parsedAlert = Integer.parseInt(txtAlert.getText().trim());

                if (isEdit) {
                    DatabaseHelper.updateProduct(excludeId, prodName, parsedPrice, parsedStock, parsedAlert, (String) cbPromo.getSelectedItem(), chkVisible.isSelected(), txtImg.getText().trim());
                } else {
                    DatabaseHelper.addProduct((String) cbMain.getSelectedItem(), (String) cbSub.getSelectedItem(), prodName, parsedPrice, parsedStock, parsedAlert, (String) cbPromo.getSelectedItem(), chkVisible.isSelected(), txtImg.getText().trim());
                }
                reloadAll();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid numeric format!");
            }
        }
    }
}
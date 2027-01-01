import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class ModuleWarehousePanel extends JPanel {
    private final DefaultTableModel batchModel, alertModel, damagedModel, nccModel;
    private JComboBox<String> cbDmgPeriodFilter;
    private JComboBox<String> cbDmgSubFilter;
    private JComboBox<String> cbDmgYearFilter;

    public ModuleWarehousePanel() {
        ensureSupplierColumns();
        this.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                javax.swing.SwingUtilities.invokeLater(this::reloadAll);
            }
        });
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(240, 244, 248));
        setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel topBar = new JPanel(new BorderLayout(0, 8));
        topBar.setBackground(new Color(240, 244, 248));
        JLabel lblTitle = new JLabel("WAREHOUSE, SUPPLIERS, FIFO STOCK-IN & DAMAGED GOODS");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(new Color(0, 114, 54));
        topBar.add(lblTitle, BorderLayout.NORTH);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnBar.setBackground(new Color(240, 244, 248));
        JButton btnImport = new JButton("+ Stock-In Batch (FIFO)");
        btnImport.setBackground(new Color(0, 136, 72));
        btnImport.setForeground(Color.WHITE);
        btnImport.addActionListener(e -> showImportDialog());

        JButton btnStockOut = new JButton("- Stock-Out Dispatch");
        btnStockOut.setBackground(new Color(14, 165, 233));
        btnStockOut.setForeground(Color.WHITE);
        btnStockOut.addActionListener(e -> showStockOutDialog());

        JButton btnDamage = new JButton("⚠ Record Damaged Goods");
        btnDamage.setBackground(new Color(229, 25, 55));
        btnDamage.setForeground(Color.WHITE);
        btnDamage.addActionListener(e -> showDamagedDialog());

        JButton btnAddNCC = new JButton("+ Add Supplier");
        btnAddNCC.setBackground(new Color(0, 119, 182));
        btnAddNCC.setForeground(Color.WHITE);
        btnAddNCC.addActionListener(e -> showNCCDialog());

        JButton btnFormula = new JButton("Stock Formula");
        btnFormula.setBackground(new Color(100, 116, 139));
        btnFormula.setForeground(Color.WHITE);
        btnFormula.addActionListener(e -> showStockFormulaDialog());

        btnBar.add(btnImport);
        btnBar.add(btnStockOut);
        btnBar.add(btnDamage);
        btnBar.add(btnAddNCC);
        btnBar.add(btnFormula);
        topBar.add(btnBar, BorderLayout.SOUTH);
        add(topBar, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 2, 12, 12));
        grid.setBackground(new Color(240, 244, 248));

        batchModel = new DefaultTableModel(new String[]{"Batch ID", "Product", "Supplier", "Import Date", "Expiry Date", "Remaining"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        grid.add(wrapTable("1. WAREHOUSE INVENTORY BATCHES (FIFO DISPATCH ORDER)", batchModel, new Color(0, 136, 72), true));

        alertModel = new DefaultTableModel(new String[]{"ID", "Product Name", "Current Stock", "Alert Threshold", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        grid.add(wrapTable("2. LOW STOCK REORDER ALERTS (BELOW SAFETY LEVEL)", alertModel, new Color(229, 25, 55), true));

        damagedModel = new DefaultTableModel(new String[]{"Rank", "Product Name", "Damaged Qty", "Primary Cause", "Resolution"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        grid.add(wrapTable("3. REPORT: TOP 20 MOST DAMAGED / BROKEN PRODUCTS", damagedModel, new Color(217, 119, 6), true));

        nccModel = new DefaultTableModel(new String[]{"ID", "Supplier Name", "Phone", "Address", "Status", "Inactive Since / Months"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        grid.add(wrapTable("4. REGISTERED SUPPLIERS DIRECTORY", nccModel, new Color(0, 119, 182), true));

        add(grid, BorderLayout.CENTER);
        reloadAll();
    }

    private void ensureSupplierColumns() {
        try (Connection conn = DatabaseHelper.getConnection();
             Statement st = conn.createStatement()) {
            try { st.execute("ALTER TABLE NhaCungCap ADD COLUMN trang_thai TEXT DEFAULT 'ACTIVE'"); } catch (Exception ignored) {}
            try { st.execute("ALTER TABLE NhaCungCap ADD COLUMN ngay_ngung TEXT DEFAULT ''"); } catch (Exception ignored) {}
            try { st.execute("ALTER TABLE NhaCungCap ADD COLUMN ghi_chu TEXT DEFAULT ''"); } catch (Exception ignored) {}
        } catch (Exception ignored) {}
    }

    private boolean isSupplierDuplicate(String name, String phone, int excludeId) {
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM NhaCungCap WHERE (LOWER(TRIM(ten_ncc)) = LOWER(TRIM(?)) OR (TRIM(?) <> '' AND TRIM(sdt) = TRIM(?))) AND id <> ?")) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, phone);
            ps.setInt(4, excludeId);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void applyLowStockHighlight(JTable table, int qtyColIndex) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    boolean lowStock = false;
                    int modelRow = tbl.convertRowIndexToModel(row);
                    Object qtyObj = tbl.getModel().getValueAt(modelRow, qtyColIndex);
                    if (qtyObj != null) {
                        try {
                            int qty = Integer.parseInt(qtyObj.toString().trim());
                            if (qty < 25) {
                                lowStock = true;
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                    if (lowStock) {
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
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    private JPanel wrapTable(String title, DefaultTableModel model, Color headerColor, boolean showBtns) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(8, 8, 8, 8));

        JTable t = new JTable(model);
        t.setRowHeight(25);

        if (title.startsWith("1.")) {
            applyLowStockHighlight(t, 5); // "Remaining" column
        } else if (title.startsWith("2.")) {
            applyLowStockHighlight(t, 2); // "Current Stock" column
        }

        JPanel header = new JPanel(new BorderLayout(0, 5));
        header.setBackground(Color.WHITE);

        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(headerColor);
        header.add(lbl, BorderLayout.NORTH);

        if (showBtns) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
            btns.setBackground(Color.WHITE);

            if (title.startsWith("3.")) {
                cbDmgPeriodFilter = new JComboBox<>(new String[]{"Month", "Quarter", "Year"});
                cbDmgPeriodFilter.setFont(new Font("Segoe UI", Font.PLAIN, 11));

                cbDmgSubFilter = new JComboBox<>();
                cbDmgSubFilter.setFont(new Font("Segoe UI", Font.PLAIN, 11));

                cbDmgYearFilter = new JComboBox<>(new String[]{"2025", "2026", "2027", "2028"});
                cbDmgYearFilter.setSelectedItem("2026");
                cbDmgYearFilter.setFont(new Font("Segoe UI", Font.PLAIN, 11));

                Runnable updateWarehouseSubCombo = () -> {
                    cbDmgSubFilter.removeAllItems();
                    String pSel = (String) cbDmgPeriodFilter.getSelectedItem();
                    if ("Month".equals(pSel)) {
                        cbDmgSubFilter.setVisible(true);
                        for (int m = 1; m <= 12; m++) cbDmgSubFilter.addItem("M" + m);
                        cbDmgSubFilter.setSelectedItem("M12");
                    } else if ("Quarter".equals(pSel)) {
                        cbDmgSubFilter.setVisible(true);
                        cbDmgSubFilter.addItem("Q1");
                        cbDmgSubFilter.addItem("Q2");
                        cbDmgSubFilter.addItem("Q3");
                        cbDmgSubFilter.addItem("Q4");
                        cbDmgSubFilter.setSelectedItem("Q4");
                    } else {
                        cbDmgSubFilter.setVisible(false);
                    }
                };
                updateWarehouseSubCombo.run();

                cbDmgPeriodFilter.addActionListener(e -> {
                    updateWarehouseSubCombo.run();
                    reloadDamagedTable();
                });
                cbDmgSubFilter.addActionListener(e -> reloadDamagedTable());
                cbDmgYearFilter.addActionListener(e -> reloadDamagedTable());

                btns.add(cbDmgPeriodFilter);
                btns.add(cbDmgSubFilter);
                btns.add(cbDmgYearFilter);
            }

            JButton btnAdd = new JButton("+ Add");
            btnAdd.setBackground(new Color(0, 136, 72));
            btnAdd.setForeground(Color.WHITE);
            btnAdd.addActionListener(e -> {
                if (title.startsWith("1.")) {
                    showImportDialog();
                } else if (title.startsWith("2.")) {
                    showAlertAddDialog();
                } else if (title.startsWith("3.")) {
                    showDamagedDialog();
                } else if (title.startsWith("4.")) {
                    showNCCDialog();
                }
            });

            JButton btnEdit = new JButton("Edit");
            btnEdit.setBackground(new Color(255, 193, 7));
            btnEdit.setForeground(Color.BLACK);
            btnEdit.addActionListener(e -> {
                int r = t.getSelectedRow();
                if (r == -1) {
                    JOptionPane.showMessageDialog(this, "Please select a row from the table before clicking Edit!");
                    return;
                }
                int modelRow = t.convertRowIndexToModel(r);
                try {
                    if (title.startsWith("1.")) {
                        int id = Integer.parseInt(model.getValueAt(modelRow, 0).toString().replace("BATCH-", ""));
                        JTextField txtNcc = new JTextField(model.getValueAt(modelRow, 2).toString());
                        JTextField txtHsd = new JTextField(model.getValueAt(modelRow, 4).toString());
                        JTextField txtQty = new JTextField(model.getValueAt(modelRow, 5).toString());
                        Object[] inputs = {"Supplier:", txtNcc, "Expiry Date:", txtHsd, "Remaining Qty:", txtQty};
                        if (JOptionPane.showConfirmDialog(this, inputs, "Edit Batch", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                            if (DatabaseHelper.updateBatchRemaining(id, Integer.parseInt(txtQty.getText().trim()),
                                    txtNcc.getText().trim(), txtHsd.getText().trim())) {
                                reloadAll();
                            } else {
                                JOptionPane.showMessageDialog(this,
                                        "Remaining quantity must be between zero and the quantity originally received.",
                                        "Invalid Batch Quantity", JOptionPane.WARNING_MESSAGE);
                            }
                        }
                    } else if (title.startsWith("2.")) {
                        int id = Integer.parseInt(model.getValueAt(modelRow, 0).toString());
                        JTextField txtStock = new JTextField(model.getValueAt(modelRow, 2).toString());
                        JTextField txtAlert = new JTextField(model.getValueAt(modelRow, 3).toString());
                        Object[] inputs = {"Current Stock:", txtStock, "Alert Threshold:", txtAlert};
                        if (JOptionPane.showConfirmDialog(this, inputs, "Edit Stock Alert", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                            if (DatabaseHelper.updateProductStock(id,
                                    Integer.parseInt(txtStock.getText().trim()),
                                    Integer.parseInt(txtAlert.getText().trim()))) {
                                reloadAll();
                            } else {
                                JOptionPane.showMessageDialog(this,
                                        "Stock and alert level must be non-negative, and product must exist.",
                                        "Invalid Stock", JOptionPane.WARNING_MESSAGE);
                            }
                        }
                    } else if (title.startsWith("3.")) {
                        String tenSp = model.getValueAt(modelRow, 1).toString();
                        JTextField txtQty = new JTextField(model.getValueAt(modelRow, 2).toString());
                        JTextField txtReason = new JTextField(model.getValueAt(modelRow, 3).toString());
                        JTextField txtStatus = new JTextField(model.getValueAt(modelRow, 4).toString());
                        Object[] inputs = {"Damaged Qty:", txtQty, "Reason:", txtReason, "Resolution Status:", txtStatus};
                        if (JOptionPane.showConfirmDialog(this, inputs, "Edit Damaged Goods", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                            runUpdate("UPDATE HangHuBe SET so_luong_hong=?, nguyen_nhan=?, trang_thai_xu_ly=? WHERE ten_sp=?",
                                    Integer.parseInt(txtQty.getText().trim()), txtReason.getText().trim(), txtStatus.getText().trim(), tenSp);
                            reloadAll();
                        }
                    } else if (title.startsWith("4.")) {
                        int id = Integer.parseInt(model.getValueAt(modelRow, 0).toString());
                        JTextField txtName = new JTextField(model.getValueAt(modelRow, 1).toString());
                        JTextField txtPhone = new JTextField(model.getValueAt(modelRow, 2).toString());
                        JTextField txtAddress = new JTextField(model.getValueAt(modelRow, 3).toString());
                        JComboBox<String> cbStatus = new JComboBox<>(new String[]{"ACTIVE", "INACTIVE"});
                        cbStatus.setSelectedItem(model.getValueAt(modelRow, 4).toString().startsWith("INACTIVE") ? "INACTIVE" : "ACTIVE");
                        Object[] inputs = {"Supplier Name:", txtName, "Phone Number:", txtPhone, "Address:", txtAddress, "Status:", cbStatus};
                        if (JOptionPane.showConfirmDialog(this, inputs, "Edit Supplier Info", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                            String newName = txtName.getText().trim();
                            String newPhone = txtPhone.getText().trim();
                            if (newName.isEmpty()) {
                                JOptionPane.showMessageDialog(this, "Supplier name cannot be empty!");
                                return;
                            }
                            if (isSupplierDuplicate(newName, newPhone, id)) {
                                JOptionPane.showMessageDialog(this, "This supplier (name or phone) already exists!", "Duplicate Supplier", JOptionPane.WARNING_MESSAGE);
                                return;
                            }
                            String stVal = String.valueOf(cbStatus.getSelectedItem());
                            String stopDate = "INACTIVE".equals(stVal) ? LocalDate.now().toString() : "";
                            runUpdate("UPDATE NhaCungCap SET ten_ncc=?, sdt=?, dia_chi=?, trang_thai=?, ngay_ngung=? WHERE id=?",
                                    newName, newPhone, txtAddress.getText().trim(), stVal, stopDate, id);
                            reloadAll();
                        }
                    }
                } catch (NumberFormatException nfe) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid numeric value!");
                }
            });

            JButton btnDel = new JButton("Delete");
            btnDel.setBackground(new Color(220, 53, 69));
            btnDel.setForeground(Color.WHITE);
            btnDel.addActionListener(e -> {
                int r = t.getSelectedRow();
                if (r == -1) {
                    JOptionPane.showMessageDialog(this, "Please select a row from the table before clicking Delete!");
                    return;
                }
                int modelRow = t.convertRowIndexToModel(r);
                if (title.startsWith("4.")) {
                    if (JOptionPane.showConfirmDialog(this,
                            "Soft-delete this supplier (mark as INACTIVE and record stop date)?",
                            "Confirm Soft Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                        return;
                    }
                    int id = Integer.parseInt(model.getValueAt(modelRow, 0).toString());
                    String today = LocalDate.now().toString();
                    runUpdate("UPDATE NhaCungCap SET trang_thai='INACTIVE', ngay_ngung=? WHERE id=?", today, id);
                    reloadAll();
                    JOptionPane.showMessageDialog(this, "Supplier marked as INACTIVE since " + today + " (Soft Delete).");
                    return;
                }

                if (JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this row?", "Confirm Deletion", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                    return;
                }
                if (title.startsWith("1.")) {
                    int id = Integer.parseInt(model.getValueAt(modelRow, 0).toString().replace("BATCH-", ""));
                    runUpdate("DELETE FROM LoNhapKho WHERE id=?", id);
                    reloadAll();
                } else if (title.startsWith("2.")) {
                    int id = Integer.parseInt(model.getValueAt(modelRow, 0).toString());
                    runUpdate("UPDATE SanPham SET muc_bao_dong=0 WHERE id=?", id);
                    reloadAll();
                } else if (title.startsWith("3.")) {
                    String tenSp = model.getValueAt(modelRow, 1).toString();
                    runUpdate("DELETE FROM HangHuBe WHERE ten_sp=?", tenSp);
                    reloadAll();
                }
            });

            btns.add(btnAdd);
            btns.add(btnEdit);
            btns.add(btnDel);
            header.add(btns, BorderLayout.SOUTH);
        }

        p.add(header, BorderLayout.NORTH);
        p.add(new JScrollPane(t), BorderLayout.CENTER);
        return p;
    }

    private void runUpdate(String sql, Object... params) {
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "SQLite update error: " + ex.getMessage());
        }
    }

    public void reloadAll() {
        batchModel.setRowCount(0);
        for (Object[] r : DatabaseHelper.getBatchesFIFO()) {
            batchModel.addRow(new Object[]{"BATCH-" + r[0], r[1], r[2], r[3], r[4], r[6]});
        }

        alertModel.setRowCount(0);
        for (Object[] p : DatabaseHelper.getProducts("ALL", null, "", false)) {
            int stock = (int) p[5], alert = (int) p[6];
            if (stock <= alert && alert > 0) {
                alertModel.addRow(new Object[]{p[0], p[3], stock, alert, "🚨 REORDER REQUIRED"});
            }
        }

        reloadDamagedTable();
        reloadSuppliersTable();
    }

    private void reloadSuppliersTable() {
        nccModel.setRowCount(0);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        LocalDate now = LocalDate.now();
        try (Connection conn = DatabaseHelper.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, ten_ncc, sdt, dia_chi, COALESCE(trang_thai,'ACTIVE'), COALESCE(ngay_ngung,'') FROM NhaCungCap ORDER BY id ASC")) {
            while (rs.next()) {
                int id = rs.getInt(1);
                String name = rs.getString(2);
                String phone = rs.getString(3);
                String addr = rs.getString(4);
                String status = rs.getString(5);
                String stopDateStr = rs.getString(6);

                String inactiveInfo = "-";
                if ("INACTIVE".equalsIgnoreCase(status) && !stopDateStr.isEmpty()) {
                    try {
                        LocalDate stopDate = LocalDate.parse(stopDateStr);
                        long months = ChronoUnit.MONTHS.between(stopDate, now);
                        inactiveInfo = "Stopped " + stopDate.format(fmt) + " (" + months + " mos)";
                        if (months >= 6) status = "INACTIVE (6+ mos)";
                    } catch (Exception ignored) {
                        inactiveInfo = "Stopped " + stopDateStr;
                    }
                }
                nccModel.addRow(new Object[]{id, name, phone, addr, status, inactiveInfo});
            }
        } catch (Exception ex) {
            for (Object[] r : DatabaseHelper.getSuppliers()) {
                nccModel.addRow(new Object[]{r[0], r[1], r[2], r[3], "ACTIVE", "-"});
            }
        }
    }

    public void reloadDamagedTable() {
        if (damagedModel == null) return;
        damagedModel.setRowCount(0);
        String pType = cbDmgPeriodFilter != null ? (String) cbDmgPeriodFilter.getSelectedItem() : "Month";
        String yVal = cbDmgYearFilter != null ? (String) cbDmgYearFilter.getSelectedItem() : "2026";
        String subVal = cbDmgSubFilter != null && cbDmgSubFilter.getSelectedItem() != null ? cbDmgSubFilter.getSelectedItem().toString() : "M12";

        String pTypeParam = "MONTH";
        String mParam = subVal.replace("M", "");
        String qParam = subVal;
        if ("Quarter".equalsIgnoreCase(pType)) {
            pTypeParam = "QUARTER";
        } else if ("Year".equalsIgnoreCase(pType)) {
            pTypeParam = "YEAR";
        }

        for (Object[] r : DatabaseHelper.getDamagedReportTop20(pTypeParam, yVal, mParam, qParam)) {
            damagedModel.addRow(r);
        }
    }

    private void showAlertAddDialog() {
        List<Object[]> prods = DatabaseHelper.getProducts("ALL", null, "", false);
        JComboBox<String> cbProd = new JComboBox<>();
        for (Object[] p : prods) {
            cbProd.addItem(p[0] + " - " + p[3] + " (Stock: " + p[5] + ")");
        }
        JTextField txtAlert = new JTextField("50");
        if (JOptionPane.showConfirmDialog(this, new Object[]{"Select Product:", cbProd, "Set Alert Threshold:", txtAlert}, "Add Stock Alert", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String sel = (String) cbProd.getSelectedItem();
                int id = Integer.parseInt(sel.split(" - ")[0]);
                runUpdate("UPDATE SanPham SET muc_bao_dong=? WHERE id=?", Integer.parseInt(txtAlert.getText().trim()), id);
                reloadAll();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid quantity format!");
            }
        }
    }

    private void showImportDialog() {
        List<Object[]> prods = DatabaseHelper.getProducts("ALL", null, "", false);
        JComboBox<String> cbProd = new JComboBox<>();
        for (Object[] p : prods) {
            cbProd.addItem(p[0] + " - " + p[3]);
        }
        cbProd.setEditable(true);

        JComboBox<String> cbNCC = new JComboBox<>();
        for (Object[] supplier : DatabaseHelper.getSuppliers()) {
            cbNCC.addItem((String) supplier[1]);
        }
        cbNCC.setEditable(true);
        JTextField txtHSD = new JTextField("30/12/2027");
        JTextField txtQty = new JTextField("30");
        if (JOptionPane.showConfirmDialog(this, new Object[]{"Select Product:", cbProd, "Supplier:", cbNCC, "Expiry Date:", txtHSD, "Import Quantity:", txtQty}, "Stock-In New Batch (FIFO)", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                Object[] product = findProduct(prods, cbProd.getEditor().getItem());
                if (product == null) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid product name or ID!");
                    return;
                }
                Object supplierInput = cbNCC.getEditor().getItem();
                String supplier = supplierInput == null ? "" : supplierInput.toString().trim();
                if (supplier.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter a supplier name!");
                    return;
                }
                DatabaseHelper.importBatch((int) product[0], (String) product[3], supplier, txtHSD.getText(), Integer.parseInt(txtQty.getText()));
                reloadAll();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid quantity!");
            }
        }
    }

    private void showDamagedDialog() {
        List<Object[]> prods = DatabaseHelper.getProducts("ALL", null, "", false);
        JComboBox<String> cbProd = new JComboBox<>();
        for (Object[] p : prods) {
            cbProd.addItem(p[0] + " - " + p[3]);
        }
        cbProd.setEditable(true);
        JTextField txtQty = new JTextField("1");
        JComboBox<String> cbReason = new JComboBox<>(new String[]{"Broken during transit", "Torn packaging / Dented can", "Expired / Spoiled goods"});
        cbReason.setEditable(true);
        if (JOptionPane.showConfirmDialog(this, new Object[]{"Damaged Product:", cbProd, "Damaged Quantity:", txtQty, "Damage Cause:", cbReason}, "Record & Deduct Damaged Goods", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                Object[] product = findProduct(prods, cbProd.getEditor().getItem());
                if (product == null) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid product name or ID!");
                    return;
                }
                int qty = Integer.parseInt(txtQty.getText().trim());
                if (qty <= 0) throw new NumberFormatException();
                Object reasonInput = cbReason.getEditor().getItem();
                String reason = reasonInput == null ? "" : reasonInput.toString().trim();
                if (reason.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the damage cause!");
                    return;
                }
                if (DatabaseHelper.recordDamagedGoods((int) product[0], (String) product[3], qty, reason)) {
                    reloadAll();
                    JOptionPane.showMessageDialog(this, "Damaged goods recorded and stock deducted successfully!");
                } else {
                    JOptionPane.showMessageDialog(this, "Damaged quantity exceeds available stock!", "Stock Error", JOptionPane.WARNING_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid quantity!");
            }
        }
    }

    private void showStockFormulaDialog() {
        JLabel formula = new JLabel("<html><div style='width:620px'>" +
                "<b>FORMULA XUAT - NHAP KHO</b><br><br>" +
                "<b>Ton cuoi = Ton dau + Nhap moi - Xuat kho - Hang hong - Ban hang + Hang tra</b><br>" +
                "<b>So luong con cua lo = So luong nhap - Tong luong da xuat tu lo</b><br>" +
                "<b>Canh bao = Ton kho hien tai <= Muc bao dong</b><br><br>" +
                "Nguyen tac FIFO: xuat hang tu lo co id/nhap cu nhat truoc.<br>" +
                "Tra hang: cong lai ton kho san pham; Doi/tra hang khong duoc am.<br>" +
                "Hang hong: giam ton kho san pham va giam dung luong cac lo FIFO tu cu den moi." +
                "</div></html>");
        JOptionPane.showMessageDialog(this, formula, "Công thức tính xuất nhập kho", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showStockOutDialog() {
        List<Object[]> batches = DatabaseHelper.getBatchesFIFO();
        JComboBox<String> cbBatch = new JComboBox<>();
        cbBatch.setEditable(true);
        for (Object[] b : batches) {
            int rem = (int) b[6];
            if (rem > 0) {
                cbBatch.addItem("BATCH-" + b[0] + " - " + b[1] + " (Remaining: " + rem + ", Exp: " + b[4] + ")");
            }
        }
        if (cbBatch.getItemCount() == 0) {
            JOptionPane.showMessageDialog(this, "No inventory batches available for stock-out!");
            return;
        }

        JTextField txtQty = new JTextField("10");
        JComboBox<String> cbReason = new JComboBox<>(new String[]{
            "Store Shelf Replenishment",
            "Store Transfer / B2B Wholesale Delivery",
            "Disposed / Expired Goods Write-off",
            "Online Order Bulk Fulfillment"
        });
        cbReason.setEditable(true);

        if (JOptionPane.showConfirmDialog(this, new Object[]{"Select Batch to Dispatch:", cbBatch, "Dispatch Quantity:", txtQty, "Dispatch Reason:", cbReason}, "Stock-Out Batch Dispatch (FIFO)", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                Object[] batch = findAvailableBatch(batches, cbBatch.getEditor().getItem());
                if (batch == null) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid available batch ID!");
                    return;
                }
                int batchId = (int) batch[0];
                int qty = Integer.parseInt(txtQty.getText().trim());
                Object reasonInput = cbReason.getEditor().getItem();
                String reason = reasonInput == null ? "" : reasonInput.toString().trim();
                if (reason.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the dispatch reason!");
                    return;
                }

                if (DatabaseHelper.dispatchStockOutBatch(batchId, qty, reason)) {
                    reloadAll();
                    JOptionPane.showMessageDialog(this, "Stock-out successful!\n• Batch: #" + batchId + "\n• Dispatched: " + qty + " units\n• Reason: " + reason);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed: Quantity exceeds batch remaining inventory!");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid quantity number format!");
            }
        }
    }

    private Object[] findProduct(List<Object[]> products, Object input) {
        String value = input == null ? "" : input.toString().trim();
        Object[] match = null;
        for (Object[] product : products) {
            String id = product[0].toString();
            String name = product[3].toString();
            if (value.equalsIgnoreCase(id) || value.equalsIgnoreCase(name) || value.equalsIgnoreCase(id + " - " + name)) {
                if (match != null) return null;
                match = product;
            }
        }
        return match;
    }

    private Object[] findAvailableBatch(List<Object[]> batches, Object input) {
        String value = input == null ? "" : input.toString().trim();
        Object[] match = null;
        for (Object[] batch : batches) {
            if ((int) batch[6] <= 0) continue;
            String id = batch[0].toString();
            String batchCode = "BATCH-" + id;
            String display = batchCode + " - " + batch[1] + " (Remaining: " + batch[6] + ", Exp: " + batch[4] + ")";
            if (value.equalsIgnoreCase(id) || value.equalsIgnoreCase(batchCode) || value.equalsIgnoreCase(display)) {
                if (match != null) return null;
                match = batch;
            }
        }
        return match;
    }

    private void showNCCDialog() {
        JTextField txtName = new JTextField(), txtPhone = new JTextField(), txtAddr = new JTextField();
        if (JOptionPane.showConfirmDialog(this, new Object[]{"Supplier Name:", txtName, "Phone:", txtPhone, "Address:", txtAddr}, "Add New Supplier", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String name = txtName.getText().trim();
            String phone = txtPhone.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter a supplier name!");
                return;
            }
            if (isSupplierDuplicate(name, phone, -1)) {
                JOptionPane.showMessageDialog(this, "This supplier already exists and cannot be added again!", "Duplicate Supplier", JOptionPane.WARNING_MESSAGE);
                return;
            }
            DatabaseHelper.addSupplier(name, phone, txtAddr.getText().trim());
            reloadAll();
        }
    }
}
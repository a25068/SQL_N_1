import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ModuleSalesRevenuePanel extends JPanel {
    private static final String STORE_HOTLINE = "1900 1908";

    private final DefaultTableModel billModel, returnModel, revModel;
    private final DefaultTableModel shiftModel;
    private final JComboBox<String> cbStaff;
    private final JComboBox<String> cbShift;
    private final JComboBox<String> cbRolePos;
    private final JTextField txtShiftDate;
    private final JTextField txtShiftNote;

    public ModuleSalesRevenuePanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(240, 244, 248));

        initShiftTableDB();

        JTabbedPane mainTabs = new JTabbedPane();
        mainTabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        // =====================================================================
        // TAB 1: SALES INVOICES, RETURNS & REVENUE BY SHIFT / STAFF
        // =====================================================================
        JPanel salesPanel = new JPanel(new BorderLayout(10, 10));
        salesPanel.setBackground(new Color(240, 244, 248));
        salesPanel.setBorder(new EmptyBorder(6, 8, 6, 8));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(240, 244, 248));
        JLabel lblTitle = new JLabel("SALES INVOICES, RETURNS & REVENUE BY SHIFT / STAFF");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(new Color(0, 114, 54));

        JPanel topBtnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topBtnGroup.setOpaque(false);

        JButton btnViewInvoice = new JButton("🧾 View Invoice Detail");
        btnViewInvoice.setBackground(new Color(0, 119, 182));
        btnViewInvoice.setForeground(Color.WHITE);
        btnViewInvoice.setFont(new Font("Segoe UI", Font.BOLD, 13));

        JButton btnReturn = new JButton("↩ Process Product Return / Exchange");
        btnReturn.setBackground(new Color(229, 25, 55));
        btnReturn.setForeground(Color.WHITE);
        btnReturn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnReturn.addActionListener(e -> showReturnDialog());

        topBtnGroup.add(btnViewInvoice);
        topBtnGroup.add(btnReturn);

        topBar.add(lblTitle, BorderLayout.WEST);
        topBar.add(topBtnGroup, BorderLayout.EAST);
        salesPanel.add(topBar, BorderLayout.NORTH);

        billModel = new DefaultTableModel(
            new String[]{"Invoice ID", "Customer", "Cashier / Packing Staff & Shift", "Date & Time", "Purchased Items", "Total Amount", "Support Hotline"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable billTable = new JTable(billModel);
        billTable.setRowHeight(28);
        billTable.getColumnModel().getColumn(4).setPreferredWidth(280);
        billTable.getColumnModel().getColumn(6).setPreferredWidth(100);

        btnViewInvoice.addActionListener(e -> showInvoiceDetailDialog(billTable));
        billTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showInvoiceDetailDialog(billTable);
                }
            }
        });

        JPanel centerBox = new JPanel(new BorderLayout(0, 6));
        centerBox.setBackground(Color.WHITE);
        centerBox.setBorder(new EmptyBorder(4, 8, 4, 8));
        JLabel lblBill = new JLabel("1. SALES INVOICES LOG (FIFO INVENTORY DISPATCH)  —  Hotline: " + STORE_HOTLINE + " (Double-click to view receipt)");
        lblBill.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblBill.setForeground(new Color(0, 136, 72));
        centerBox.add(lblBill, BorderLayout.NORTH);
        centerBox.add(new JScrollPane(billTable), BorderLayout.CENTER);
        salesPanel.add(centerBox, BorderLayout.CENTER);

        JPanel bottomGrid = new JPanel(new GridLayout(1, 2, 12, 0));
        bottomGrid.setPreferredSize(new Dimension(1000, 210));
        bottomGrid.setBackground(new Color(240, 244, 248));

        revModel = new DefaultTableModel(new String[]{"Work Shift", "Sales Staff", "Orders Count", "Shift Revenue"}, 0);
        bottomGrid.add(wrapBox("2. REVENUE STATISTICS BY WORK SHIFT & STAFF", revModel, new Color(0, 119, 182)));

        returnModel = new DefaultTableModel(new String[]{"Return ID", "Invoice ID", "Returned Product", "Qty", "Reason", "Date", "Type", "Result"}, 0);
        bottomGrid.add(wrapBox("3. PRODUCT RETURNS & EXCHANGES LOG (RESTOCKED)", returnModel, new Color(229, 25, 55)));

        salesPanel.add(bottomGrid, BorderLayout.SOUTH);

        // =====================================================================
        // TAB 2: STAFF SHIFT SCHEDULE & QUICK ADD STAFF
        // =====================================================================
        JPanel shiftPanel = new JPanel(new BorderLayout(10, 10));
        shiftPanel.setBackground(new Color(240, 244, 248));
        shiftPanel.setBorder(new EmptyBorder(8, 10, 8, 10));

        JPanel formCard = new JPanel(new BorderLayout(8, 8));
        formCard.setBackground(Color.WHITE);
        formCard.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(203, 213, 225), 1, true),
            new EmptyBorder(10, 14, 10, 14)
        ));

        JPanel shiftTopHeader = new JPanel(new BorderLayout());
        shiftTopHeader.setOpaque(false);
        JLabel lblShiftHeader = new JLabel("STAFF SHIFT ASSIGNMENT & ROSTER MANAGEMENT");
        lblShiftHeader.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblShiftHeader.setForeground(new Color(0, 114, 54));

        JButton btnQuickAddStaff = new JButton("+ Add New Staff");
        btnQuickAddStaff.setBackground(new Color(0, 119, 182));
        btnQuickAddStaff.setForeground(Color.WHITE);
        btnQuickAddStaff.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnQuickAddStaff.setFocusPainted(false);
        btnQuickAddStaff.addActionListener(e -> showQuickAddStaffDialog());

        shiftTopHeader.add(lblShiftHeader, BorderLayout.WEST);
        shiftTopHeader.add(btnQuickAddStaff, BorderLayout.EAST);
        formCard.add(shiftTopHeader, BorderLayout.NORTH);

        JPanel fieldsGrid = new JPanel(new GridLayout(2, 3, 12, 8));
        fieldsGrid.setBackground(Color.WHITE);

        cbStaff = new JComboBox<>();
        cbStaff.setEditable(true);
        loadStaffList();

        cbShift = new JComboBox<>(new String[]{
            "Morning Shift (6AM-2PM)",
            "Afternoon Shift (2PM-10PM)",
            "Full-time Day Shift (8AM-5PM)",
            "Weekend Peak Shift (7AM-3PM)"
        });

        cbRolePos = new JComboBox<>(new String[]{
            "POS Cashier - Counter 1",
            "POS Cashier - Counter 2",
            "Fresh Food & Shelf Stocker",
            "Online Order Packer & Delivery",
            "Customer Support & Store Floor"
        });

        txtShiftDate = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        txtShiftNote = new JTextField();

        fieldsGrid.add(wrapInput("Select / Type Staff:", cbStaff));
        fieldsGrid.add(wrapInput("Work Shift:", cbShift));
        fieldsGrid.add(wrapInput("Assigned Counter / Position:", cbRolePos));
        fieldsGrid.add(wrapInput("Work Date (YYYY-MM-DD):", txtShiftDate));
        fieldsGrid.add(wrapInput("Shift Note:", txtShiftNote));

        JPanel btnShiftBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 16));
        btnShiftBar.setBackground(Color.WHITE);

        JButton btnAssignShift = new JButton("+ Assign Shift");
        btnAssignShift.setBackground(new Color(0, 136, 72));
        btnAssignShift.setForeground(Color.WHITE);
        btnAssignShift.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnAssignShift.setFocusPainted(false);
        btnAssignShift.addActionListener(e -> assignShift());

        JButton btnDeleteShift = new JButton("Delete Selected");
        btnDeleteShift.setBackground(new Color(229, 25, 55));
        btnDeleteShift.setForeground(Color.WHITE);
        btnDeleteShift.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnDeleteShift.setFocusPainted(false);

        JButton btnReloadShift = new JButton("Refresh");
        btnReloadShift.addActionListener(e -> {
            loadStaffList();
            loadShiftTable();
        });

        btnShiftBar.add(btnAssignShift);
        btnShiftBar.add(btnDeleteShift);
        btnShiftBar.add(btnReloadShift);
        fieldsGrid.add(btnShiftBar);

        formCard.add(fieldsGrid, BorderLayout.CENTER);
        shiftPanel.add(formCard, BorderLayout.NORTH);

        shiftModel = new DefaultTableModel(
            new String[]{"ID", "Work Date", "Staff Member", "Assigned Shift", "Counter / Position", "Note", "Status"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable shiftTable = new JTable(shiftModel);
        shiftTable.setRowHeight(28);
        shiftTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        shiftTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        shiftTable.getTableHeader().setBackground(new Color(0, 114, 54));
        shiftTable.getTableHeader().setForeground(Color.WHITE);
        shiftTable.getColumnModel().getColumn(0).setMaxWidth(50);

        btnDeleteShift.addActionListener(e -> {
            int r = shiftTable.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Please select a shift row to delete!");
                return;
            }
            int id = Integer.parseInt(shiftModel.getValueAt(r, 0).toString());
            deleteShiftById(id);
        });

        JScrollPane shiftScroll = new JScrollPane(shiftTable);
        shiftScroll.setBorder(new LineBorder(new Color(203, 213, 225), 1, true));
        shiftPanel.add(shiftScroll, BorderLayout.CENTER);

        mainTabs.addTab("Sales Invoices & Shift Revenue", salesPanel);
        mainTabs.addTab("Staff Shift Assignment", shiftPanel);
        add(mainTabs, BorderLayout.CENTER);

        reloadAll();
    }

    private void showInvoiceDetailDialog(JTable billTable) {
        int r = billTable.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Please select an invoice row to view details!");
            return;
        }
        String invId = String.valueOf(billModel.getValueAt(r, 0));
        String customer = String.valueOf(billModel.getValueAt(r, 1));
        String staffShift = String.valueOf(billModel.getValueAt(r, 2));
        String dateTime = String.valueOf(billModel.getValueAt(r, 3));
        String items = String.valueOf(billModel.getValueAt(r, 4));
        String total = String.valueOf(billModel.getValueAt(r, 5));
        String hotline = String.valueOf(billModel.getValueAt(r, 6));

        JOptionPane.showMessageDialog(
            this,
            "=== BACH HOA XANH SALES INVOICE ===\n\n" +
            "Invoice No: " + invId + "\n" +
            "Date & Time: " + dateTime + "\n" +
            "Customer: " + customer + "\n" +
            "Cashier / Packing Staff: " + staffShift + "\n" +
            "Support / Return Hotline: " + hotline + "\n\n" +
            "----------------------------------------\n" +
            "Purchased Items:\n" + items + "\n" +
            "----------------------------------------\n" +
            "Total Amount: " + total,
            "Invoice Detail - " + invId,
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    private JPanel wrapBox(String title, DefaultTableModel model, Color c) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(4, 8, 4, 8));
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(c);
        p.add(lbl, BorderLayout.NORTH);
        JTable t = new JTable(model);
        t.setRowHeight(25);
        p.add(new JScrollPane(t), BorderLayout.CENTER);
        return p;
    }

    private JPanel wrapInput(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setBackground(Color.WHITE);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(51, 65, 85));
        p.add(lbl, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void initShiftTableDB() {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS staff_shifts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "work_date TEXT, " +
                "staff_name TEXT, " +
                "shift_name TEXT, " +
                "position_name TEXT, " +
                "note TEXT, " +
                "status TEXT DEFAULT 'ASSIGNED')");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void showQuickAddStaffDialog() {
        JTextField txtFullName = new JTextField();
        JComboBox<String> cbPosition = new JComboBox<>(new String[]{
            "Sales Staff (POS)",
            "Fresh Food Staff",
            "Warehouse Staff",
            "Customer Support"
        });
        JTextField txtPhone = new JTextField();
        JTextField txtSalary = new JTextField("8500000");

        Object[] fields = {
            "Staff Full Name:", txtFullName,
            "Role / Position:", cbPosition,
            "Phone Number:", txtPhone,
            "Monthly Salary (VND):", txtSalary
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Add New Staff Member", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String fullName = txtFullName.getText().trim();
            String pos = String.valueOf(cbPosition.getSelectedItem());
            String phone = txtPhone.getText().trim();
            if (fullName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter the staff member's full name!");
                return;
            }
            try {
                double sal = Double.parseDouble(txtSalary.getText().trim());
                DatabaseHelper.addEmployee(fullName, pos, "Morning Shift (6AM-2PM)", sal, phone);
                loadStaffList();
                cbStaff.setSelectedItem(fullName + " (" + pos + ")");
                JOptionPane.showMessageDialog(this, "Added staff member: " + fullName);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving staff: " + ex.getMessage());
            }
        }
    }

    private void loadStaffList() {
        if (cbStaff == null) return;
        cbStaff.removeAllItems();
        Set<String> items = new LinkedHashSet<>();

        try {
            for (Object[] emp : DatabaseHelper.getEmployees()) {
                items.add(emp[1] + " (" + emp[2] + ")");
            }
        } catch (Exception ignored) {}

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT username, full_name, role FROM users WHERE role != 'CUSTOMER' AND role != 'CUSTOMER_MGR'")) {
            while (rs.next()) {
                String u = rs.getString("username");
                String fn = rs.getString("full_name");
                String r = rs.getString("role");
                items.add((fn != null && !fn.isEmpty() ? fn : u) + " (" + u + " - " + r + ")");
            }
        } catch (Exception ignored) {}

        for (String item : items) {
            cbStaff.addItem(item);
        }
    }

    private void assignShift() {
        Object sel = cbStaff.getEditor().getItem();
        String staff = (sel != null) ? sel.toString().trim() : "";
        String shift = String.valueOf(cbShift.getSelectedItem());
        String pos = String.valueOf(cbRolePos.getSelectedItem());
        String date = txtShiftDate.getText().trim();
        String note = txtShiftNote.getText().trim();

        if (staff.isEmpty() || date.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select or enter a staff name and work date!");
            return;
        }

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
             PreparedStatement ps = conn.prepareStatement(
                 "INSERT INTO staff_shifts (work_date, staff_name, shift_name, position_name, note, status) VALUES (?, ?, ?, ?, ?, 'ASSIGNED')")) {
            ps.setString(1, date);
            ps.setString(2, staff);
            ps.setString(3, shift);
            ps.setString(4, pos);
            ps.setString(5, note);
            ps.executeUpdate();

            txtShiftNote.setText("");
            loadShiftTable();
            JOptionPane.showMessageDialog(this, "Shift assigned successfully for " + staff + "!");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Database Error: " + ex.getMessage());
        }
    }

    private void deleteShiftById(int id) {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
             PreparedStatement ps = conn.prepareStatement("DELETE FROM staff_shifts WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            loadShiftTable();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Delete Error: " + ex.getMessage());
        }
    }

    public void loadShiftTable() {
        if (shiftModel == null) return;
        shiftModel.setRowCount(0);
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, work_date, staff_name, shift_name, position_name, note, status FROM staff_shifts ORDER BY work_date DESC, id DESC")) {
            while (rs.next()) {
                shiftModel.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("work_date"),
                    rs.getString("staff_name"),
                    rs.getString("shift_name"),
                    rs.getString("position_name"),
                    rs.getString("note"),
                    rs.getString("status")
                });
            }
        } catch (Exception ignored) {}
    }

    public void reloadAll() {
        billModel.setRowCount(0);
        for (Object[] r : DatabaseHelper.getOrders("")) {
            billModel.addRow(new Object[]{r[0], r[1], r[2], r[3], r[4], r[5], STORE_HOTLINE});
        }
        revModel.setRowCount(0);
        for (Object[] r : DatabaseHelper.getRevenueByShiftReport()) revModel.addRow(r);
        returnModel.setRowCount(0);
        for (Object[] r : DatabaseHelper.getReturnHistory()) returnModel.addRow(r);
        loadStaffList();
        loadShiftTable();
    }

    private void showReturnDialog() {
        List<Object[]> prods = DatabaseHelper.getProducts("ALL", null, "", false);
        JComboBox<String> cbProd = new JComboBox<>();
        for (Object[] p : prods) cbProd.addItem(p[0] + " - " + p[3]);
        JTextField txtBill = new JTextField("INV-0001");
        JTextField txtQty = new JTextField("1");
        JTextField txtReason = new JTextField("Customer exchanged for another item");
        JComboBox<String> cbAction = new JComboBox<>(new String[]{"RETURN", "EXCHANGE"});
        JComboBox<String> cbExchange = new JComboBox<>();
        JTextField txtExchangeQty = new JTextField("1");
        for (Object[] p : prods) cbExchange.addItem(p[0] + " - " + p[3]);

        if (JOptionPane.showConfirmDialog(this, new Object[]{
                "Invoice ID:", txtBill,
                "Operation:", cbAction,
                "Product Returned:", cbProd,
                "Return Quantity:", txtQty,
                "Exchange Product:", cbExchange,
                "Exchange Quantity:", txtExchangeQty,
                "Reason:", txtReason
            }, "Process Product Return / Exchange", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String sel = (String) cbProd.getSelectedItem();
                int qty = Integer.parseInt(txtQty.getText().trim());
                if (qty <= 0) throw new NumberFormatException();
                boolean exchange = "EXCHANGE".equals(cbAction.getSelectedItem());
                int exchangeId = -1;
                String exchangeName = "";
                int exchangeQty = 0;
                if (exchange) {
                    String exchangeSel = (String) cbExchange.getSelectedItem();
                    exchangeId = Integer.parseInt(exchangeSel.split(" - ")[0]);
                    exchangeName = exchangeSel.split(" - ")[1];
                    exchangeQty = Integer.parseInt(txtExchangeQty.getText().trim());
                    if (exchangeQty <= 0) throw new NumberFormatException();
                }
                if (DatabaseHelper.processReturnExchange(
                        txtBill.getText().trim(),
                        Integer.parseInt(sel.split(" - ")[0]), sel.split(" - ")[1],
                        qty, txtReason.getText().trim(),
                        exchangeId, exchangeName, exchangeQty)) {
                    JOptionPane.showMessageDialog(this, exchange
                            ? "Exchange recorded: returned stock increased and replacement stock deducted."
                            : "Return recorded and stock quantity restored.");
                    reloadAll();
                } else {
                    JOptionPane.showMessageDialog(this, "Processing failed. Check invoice/quantity and replacement stock.", "Return / Exchange Error", JOptionPane.WARNING_MESSAGE);
                }
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Invalid quantity or product selection!"); }
        }
    }
}
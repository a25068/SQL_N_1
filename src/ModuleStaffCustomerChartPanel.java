import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.List;

public class ModuleStaffCustomerChartPanel extends JPanel {
    private DefaultTableModel staffModel, custModel, orderModel, kpiModel;
    private JTable staffTable, custTable;
    private final JPanel pieChartCanvas, barChartCanvas;

    public ModuleStaffCustomerChartPanel() {
        this.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                SwingUtilities.invokeLater(this::reloadAll);
            }
        });
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(240, 244, 248));
        setBorder(new EmptyBorder(10, 12, 10, 12));

        JTabbedPane subTabs = new JTabbedPane();
        subTabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        // =====================================================================
        // TAB 1: STAFF MANAGEMENT (ADD / EDIT / DELETE + HOURLY PAYROLL + ROLES)
        // =====================================================================
        JPanel staffTab = new JPanel(new BorderLayout(10, 10));
        staffTab.setBackground(new Color(240, 244, 248));
        staffTab.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel staffTopBar = new JPanel(new BorderLayout(0, 6));
        staffTopBar.setBackground(new Color(240, 244, 248));
        JLabel lblStaffHeader = new JLabel("<html><b style='font-size:15px; color:#007236;'>STAFF MANAGEMENT (WORK HOURS, HOURLY PAYROLL & ROLE PERMISSIONS)</b><br><span style='color:#555;'>Manage employee shifts, calculate worked hours & hourly salary, and grant system access roles.</span></html>");
        staffTopBar.add(lblStaffHeader, BorderLayout.NORTH);

        JPanel staffBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        staffBtns.setBackground(new Color(240, 244, 248));

        JButton btnAddStaff = new JButton("+ Add Staff");
        btnAddStaff.setBackground(new Color(0, 136, 72));
        btnAddStaff.setForeground(Color.WHITE);
        btnAddStaff.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnAddStaff.addActionListener(e -> showAddStaffDialog());

        JButton btnEditStaff = new JButton("Edit Staff & Role");
        btnEditStaff.setBackground(new Color(0, 119, 182));
        btnEditStaff.setForeground(Color.WHITE);
        btnEditStaff.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnEditStaff.addActionListener(e -> showEditStaffDialog());

        JButton btnLogHours = new JButton("⏱ Log / Calculate Hours");
        btnLogHours.setBackground(new Color(245, 158, 11));
        btnLogHours.setForeground(Color.WHITE);
        btnLogHours.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnLogHours.addActionListener(e -> showLogHoursDialog());

        JButton btnDelStaff = new JButton("Delete Staff");
        btnDelStaff.setBackground(new Color(229, 25, 55));
        btnDelStaff.setForeground(Color.WHITE);
        btnDelStaff.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnDelStaff.addActionListener(e -> {
            int r = staffTable.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Please select a staff member to delete!");
                return;
            }
            int id = (int) staffModel.getValueAt(r, 0);
            String name = String.valueOf(staffModel.getValueAt(r, 1));
            if (JOptionPane.showConfirmDialog(this, "Delete staff '" + name + "'?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                DatabaseHelper.deleteEmployee(id);
                reloadAll();
            }
        });

        staffBtns.add(btnAddStaff);
        staffBtns.add(btnEditStaff);
        staffBtns.add(btnLogHours);
        staffBtns.add(btnDelStaff);
        staffTopBar.add(staffBtns, BorderLayout.SOUTH);
        staffTab.add(staffTopBar, BorderLayout.NORTH);

        staffModel = new DefaultTableModel(
            new String[]{"ID", "Full Name", "System Role / Permission", "Work Shift", "Hours Worked", "Hourly Rate (VND)", "Total Salary (Auto)", "Phone Number"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        staffTable = new JTable(staffModel);
        staffTable.setRowHeight(28);
        staffTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        staffTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        staffTable.getTableHeader().setBackground(new Color(0, 114, 54));
        staffTable.getTableHeader().setForeground(Color.WHITE);
        staffTable.getColumnModel().getColumn(0).setMaxWidth(45);
        staffTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && staffTable.getSelectedRow() >= 0) {
                    showEditStaffDialog();
                }
            }
        });
        staffTab.add(new JScrollPane(staffTable), BorderLayout.CENTER);

        // =====================================================================
        // TAB: KPI REWARD RECOMMENDATIONS
        // =====================================================================
        JPanel kpiTab = new JPanel(new BorderLayout(8, 8));
        kpiTab.setBackground(new Color(240, 244, 248));
        kpiTab.setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel kpiTitle = new JLabel("<html><b style='font-size:15px; color:#007236;'>STAFF KPI - REWARD RECOMMENDATION CATALOG</b><br>" +
                "<span style='color:#555;'>Score = revenue score (50 pts) + customer acquisition score (30 pts) + attendance score (20 pts).<br>" +
                "Gold >= 85 | Recommendation >= 70 | Monitoring >= 50.</span></html>");
        kpiTab.add(kpiTitle, BorderLayout.NORTH);

        kpiModel = new DefaultTableModel(
            new String[]{"Rank", "Employee", "Revenue", "Customers Added", "Hours Worked", "KPI / 100", "Recommendation", "Position"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable kpiTable = new JTable(kpiModel);
        kpiTable.setRowHeight(28);
        kpiTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        kpiTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        kpiTable.getTableHeader().setBackground(new Color(0, 114, 54));
        kpiTable.getTableHeader().setForeground(Color.WHITE);
        kpiTab.add(new JScrollPane(kpiTable), BorderLayout.CENTER);

        // =====================================================================
        // TAB 2: CUSTOMERS, PURCHASE HISTORY & PIE / BAR CHARTS
        // =====================================================================
        JPanel custTab = new JPanel();
        custTab.setLayout(new BoxLayout(custTab, BoxLayout.Y_AXIS));
        custTab.setBackground(new Color(240, 244, 248));
        custTab.setBorder(new EmptyBorder(6, 6, 16, 6));

        JPanel custTop = new JPanel(new BorderLayout(0, 6));
        custTop.setBackground(new Color(240, 244, 248));
        custTop.setMaximumSize(new Dimension(2000, 210));
        custTop.setPreferredSize(new Dimension(1200, 210));

        JPanel custBar = new JPanel(new BorderLayout(0, 6));
        custBar.setBackground(new Color(240, 244, 248));
        JLabel lblC = new JLabel("CUSTOMER MANAGEMENT (IN-STORE ACCOUNT ISSUANCE, POINTS & PURCHASE LOG)");
        lblC.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblC.setForeground(new Color(0, 114, 54));

        JPanel cBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cBtns.setBackground(new Color(240, 244, 248));
        JButton btnNewCust = new JButton("+ Issue Customer Account");
        btnNewCust.setBackground(new Color(0, 136, 72));
        btnNewCust.setForeground(Color.WHITE);
        btnNewCust.addActionListener(e -> showCreateCustDialog());

        JButton btnAddInactive = new JButton("+ Add Inactive Customer");
        btnAddInactive.setBackground(new Color(100, 116, 139));
        btnAddInactive.setForeground(Color.WHITE);
        btnAddInactive.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAddInactive.addActionListener(e -> showAddInactiveCustDialog());

        JButton editCustBtn = new JButton("Edit Account");
        editCustBtn.setBackground(new Color(255, 193, 7));
        editCustBtn.setForeground(Color.BLACK);
        editCustBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        editCustBtn.addActionListener(e -> {
            int r = custTable.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(null, "Please select a customer on the table to edit!");
                return;
            }
            String oldPhone = String.valueOf(custTable.getValueAt(r, 2));
            String name = JOptionPane.showInputDialog("Customer Name:", custTable.getValueAt(r, 1));
            if (name == null) return;
            String phone = JOptionPane.showInputDialog("Phone Number:", custTable.getValueAt(r, 2));
            if (phone == null) return;
            String pass = JOptionPane.showInputDialog("Password:", custTable.getValueAt(r, 3));
            if (pass == null) return;

            if (name.trim().isEmpty() || phone.trim().isEmpty() || pass.trim().isEmpty()) {
                JOptionPane.showMessageDialog(null, "Customer Name, Phone Number, and Password cannot be empty!");
                return;
            }
            if (!phone.trim().equals(oldPhone) && DatabaseHelper.isCustomerPhoneExists(phone.trim(), oldPhone)) {
                JOptionPane.showMessageDialog(null, "This phone number is already registered!", "Duplicate Phone", JOptionPane.WARNING_MESSAGE);
                return;
            }

            custTable.setValueAt(name.trim(), r, 1);
            custTable.setValueAt(phone.trim(), r, 2);
            custTable.setValueAt(pass.trim(), r, 3);
            DatabaseHelper.updateCustomerInfo(oldPhone, name.trim(), phone.trim(), pass.trim());
            JOptionPane.showMessageDialog(null, "Customer account updated successfully!");
        });

        JButton btnDelCust = new JButton("Delete Account");
        btnDelCust.setBackground(new Color(229, 25, 55));
        btnDelCust.setForeground(Color.WHITE);
        btnDelCust.addActionListener(e -> {
            int r = custTable.getSelectedRow();
            if (r >= 0) {
                DatabaseHelper.deleteCustomerByPhone(String.valueOf(custTable.getValueAt(r, 2)));
                reloadAll();
            }
        });
        cBtns.add(btnNewCust);
        cBtns.add(btnAddInactive);
        cBtns.add(editCustBtn);
        cBtns.add(btnDelCust);
        custBar.add(lblC, BorderLayout.NORTH);
        custBar.add(cBtns, BorderLayout.SOUTH);
        custTop.add(custBar, BorderLayout.NORTH);

        custModel = new DefaultTableModel(new String[]{"Added By Staff (KPI)", "Customer Name", "Phone", "Password", "Reward Points", "Segment Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        custTable = new JTable(custModel);
        custTable.setRowHeight(25);
        custTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && custTable.getSelectedRow() >= 0) {
                String u = (String) custModel.getValueAt(custTable.getSelectedRow(), 0);
                reloadCustomerOrders("(" + u + ")");
            }
        });
        JScrollPane custTableScroll = new JScrollPane(custTable);
        custTop.add(custTableScroll, BorderLayout.CENTER);
        custTab.add(custTop);
        custTab.add(Box.createRigidArea(new Dimension(0, 10)));

        JPanel orderBox = new JPanel(new BorderLayout(0, 5));
        orderBox.setBackground(Color.WHITE);
        orderBox.setBorder(BorderFactory.createCompoundBorder(new LineBorder(new Color(215, 220, 225), 1), new EmptyBorder(6, 8, 6, 8)));
        orderBox.setMaximumSize(new Dimension(2000, 180));
        orderBox.setPreferredSize(new Dimension(1200, 180));

        JPanel oHeader = new JPanel(new BorderLayout(0, 4));
        oHeader.setBackground(Color.WHITE);
        oHeader.add(new JLabel("<html><b style='color:#007236;'>CUSTOMER PURCHASE HISTORY (Click a customer above to filter)</b></html>"), BorderLayout.NORTH);
        JPanel oBtnWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        oBtnWrap.setBackground(Color.WHITE);
        JButton btnAllOrd = new JButton("Show All Orders");
        btnAllOrd.addActionListener(e -> {
            custTable.clearSelection();
            reloadCustomerOrders("");
        });
        oBtnWrap.add(btnAllOrd);
        oHeader.add(oBtnWrap, BorderLayout.SOUTH);
        orderBox.add(oHeader, BorderLayout.NORTH);

        orderModel = new DefaultTableModel(new String[]{"Invoice ID", "Customer", "Staff & Shift", "Date", "Items Purchased", "Total"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable ordTable = new JTable(orderModel);
        ordTable.setRowHeight(24);
        JScrollPane ordTableScroll = new JScrollPane(ordTable);
        orderBox.add(ordTableScroll, BorderLayout.CENTER);
        custTab.add(orderBox);
        custTab.add(Box.createRigidArea(new Dimension(0, 12)));

        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 12, 0));
        chartsRow.setMaximumSize(new Dimension(2000, 290));
        chartsRow.setPreferredSize(new Dimension(1200, 290));
        chartsRow.setBackground(new Color(240, 244, 248));

        pieChartCanvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawPieChart((Graphics2D) g, getWidth(), getHeight());
            }
        };
        pieChartCanvas.setBackground(Color.WHITE);
        pieChartCanvas.setBorder(new LineBorder(new Color(215, 220, 225), 1));

        barChartCanvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawBarChart((Graphics2D) g, getWidth(), getHeight());
            }
        };
        barChartCanvas.setBackground(Color.WHITE);
        barChartCanvas.setBorder(new LineBorder(new Color(215, 220, 225), 1));

        chartsRow.add(pieChartCanvas);
        chartsRow.add(barChartCanvas);
        custTab.add(chartsRow);

        JScrollPane custScroll = new JScrollPane(custTab);
        custScroll.setBorder(null);
        custScroll.getVerticalScrollBar().setUnitIncrement(20);
        java.awt.event.MouseWheelListener forwardScroll = e -> custScroll.dispatchEvent(SwingUtilities.convertMouseEvent(e.getComponent(), e, custScroll));
        custTableScroll.addMouseWheelListener(forwardScroll);
        ordTableScroll.addMouseWheelListener(forwardScroll);

        subTabs.addTab("Staff & Hourly Payroll", staffTab);
        subTabs.addTab("KPI Reward Recommendations", kpiTab);
        subTabs.addTab("Customers & Charts", custScroll);
        add(subTabs, BorderLayout.CENTER);

        reloadAll();
    }

    private void showAddInactiveCustDialog() {
        JTextField txtStaff = new JTextField("Store Administrator");
        JTextField txtName = new JTextField();
        JTextField txtPhone = new JTextField();
        JTextField txtPass = new JTextField("123456");

        Object[] fields = {
            "Added By Staff:", txtStaff,
            "Customer Full Name:", txtName,
            "Phone Number:", txtPhone,
            "Password:", txtPass
        };
        if (JOptionPane.showConfirmDialog(this, fields, "Add Inactive Customer (0 Points)", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String name = txtName.getText().trim();
            String phone = txtPhone.getText().trim();
            String pass = txtPass.getText().trim();
            String staff = txtStaff.getText().trim();

            if (name.isEmpty() || phone.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter Customer Name, Phone Number, and Password!");
                return;
            }
            if (DatabaseHelper.isCustomerPhoneExists(phone, null)) {
                JOptionPane.showMessageDialog(this, "This phone number is already registered!", "Duplicate Phone", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
                 PreparedStatement ps = conn.prepareStatement("INSERT INTO users (username, password, role, full_name, phone, points, created_by) VALUES (?, ?, 'CUSTOMER', ?, ?, 0, ?)")) {
                String code = "KH" + (System.currentTimeMillis() % 1000000);
                ps.setString(1, code);
                ps.setString(2, pass);
                ps.setString(3, name);
                ps.setString(4, phone);
                ps.setString(5, staff);
                ps.executeUpdate();
                reloadAll();
                JOptionPane.showMessageDialog(this, "Added Inactive customer '" + name + "' (0 points)!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Database Error: " + ex.getMessage());
            }
        }
    }

    private void showAddStaffDialog() {
        JTextField txtName = new JTextField();
        JComboBox<String> cbRole = new JComboBox<>(new String[]{
            "STAFF - Sales & Checkout (POS)",
            "SALES - Categories, Products & Promo",
            "WAREHOUSE - Stock-in, Out & Suppliers",
            "ADMIN - Full System Management"
        });
        JComboBox<String> cbShift = new JComboBox<>(new String[]{
            "Morning Shift (6AM-2PM)",
            "Afternoon Shift (2PM-10PM)",
            "Office Shift (8AM-5PM)"
        });
        JTextField txtHours = new JTextField("160");
        JTextField txtRate = new JTextField("35000");
        JLabel lblCalcSalary = new JLabel("5,600,000 VND");
        lblCalcSalary.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblCalcSalary.setForeground(new Color(229, 25, 55));

        Runnable updateSalaryPreview = () -> {
            try {
                double h = Double.parseDouble(txtHours.getText().trim().replace(",", ".").replaceAll("[^0-9.]", ""));
                double r = Double.parseDouble(txtRate.getText().trim().replaceAll("[^0-9]", ""));
                lblCalcSalary.setText(String.format("%,.0f VND", h * r));
            } catch (Exception ex) {
                lblCalcSalary.setText("0 VND");
            }
        };
        txtHours.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
        });
        txtRate.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
        });

        JTextField txtPhone = new JTextField();

        Object[] fields = {
            "Staff Full Name:", txtName,
            "System Role & Permissions:", cbRole,
            "Work Shift:", cbShift,
            "Initial / Accumulated Hours Worked:", txtHours,
            "Hourly Rate (VND / hour):", txtRate,
            "Calculated Total Salary (Auto):", lblCalcSalary,
            "Phone Number:", txtPhone
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Add New Staff & Assign Role", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String name = txtName.getText().trim();
            String phone = txtPhone.getText().trim();

            if (name.isEmpty() || phone.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill in Staff Name and Phone Number!");
                return;
            }
            try {
                double hours = Double.parseDouble(txtHours.getText().trim().replace(",", ".").replaceAll("[^0-9.]", ""));
                double rate = Double.parseDouble(txtRate.getText().trim().replaceAll("[^0-9]", ""));
                String rawRole = String.valueOf(cbRole.getSelectedItem());
                String role = rawRole.contains("ADMIN") ? "ADMIN" : (rawRole.contains("WAREHOUSE") ? "WAREHOUSE" : (rawRole.contains("SALES") ? "SALES" : "STAFF"));
                String shift = String.valueOf(cbShift.getSelectedItem());

                if (DatabaseHelper.addEmployeeWithAccount(name, role, shift, hours, rate, phone, "", "")) {
                    reloadAll();
                    JOptionPane.showMessageDialog(this,
                        "Staff registered successfully!\n" +
                        "• Name: " + name + "\n" +
                        "• Role / Permission: " + role + "\n" +
                        "• Work Shift: " + shift + "\n" +
                        "• Hours Worked: " + hours + " h\n" +
                        "• Hourly Rate: " + String.format("%,.0f VND", rate) + "\n" +
                        "• Total Salary: " + String.format("%,.0f VND", hours * rate));
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid Hours or Hourly Rate number!");
            }
        }
    }

    private void showEditStaffDialog() {
        int r = staffTable.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Please select a staff row on the table to edit!");
            return;
        }

        int id = (int) staffModel.getValueAt(r, 0);
        String oldName = String.valueOf(staffModel.getValueAt(r, 1));
        String oldRole = String.valueOf(staffModel.getValueAt(r, 2));
        String oldShift = String.valueOf(staffModel.getValueAt(r, 3));
        String oldHoursRaw = String.valueOf(staffModel.getValueAt(r, 4)).replace("h", "").trim().replace(",", ".");
        String oldRateRaw = String.valueOf(staffModel.getValueAt(r, 5)).replaceAll("[^0-9]", "");
        String oldTotalRaw = String.valueOf(staffModel.getValueAt(r, 6)).replaceAll("[^0-9]", "");
        String oldPhone = String.valueOf(staffModel.getValueAt(r, 7));

        double initHours = 160;
        double initRate = 35000;
        try {
            double h = Double.parseDouble(oldHoursRaw);
            double rt = Double.parseDouble(oldRateRaw);
            double tot = Double.parseDouble(oldTotalRaw);
            if (h > 0) initHours = h;
            if (rt > 0) initRate = rt;
            else if (tot > 0 && initHours > 0) initRate = Math.round(tot / initHours);
        } catch (Exception ignored) {}

        JTextField txtName = new JTextField(oldName);
        JComboBox<String> cbRole = new JComboBox<>(new String[]{
            "STAFF - Sales & Checkout (POS)",
            "SALES - Categories, Products & Promo",
            "WAREHOUSE - Stock-in, Out & Suppliers",
            "ADMIN - Full System Management"
        });
        if (oldRole.contains("ADMIN")) cbRole.setSelectedIndex(3);
        else if (oldRole.contains("WAREHOUSE")) cbRole.setSelectedIndex(2);
        else if (oldRole.contains("SALES")) cbRole.setSelectedIndex(1);
        else cbRole.setSelectedIndex(0);

        JComboBox<String> cbShift = new JComboBox<>(new String[]{
            "Morning Shift (6AM-2PM)",
            "Afternoon Shift (2PM-10PM)",
            "Office Shift (8AM-5PM)"
        });
        cbShift.setSelectedItem(oldShift);

        JTextField txtHours = new JTextField(String.format("%.1f", initHours));
        JTextField txtRate = new JTextField(String.format("%.0f", initRate));
        JLabel lblCalcSalary = new JLabel(String.format("%,.0f VND", initHours * initRate));
        lblCalcSalary.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblCalcSalary.setForeground(new Color(229, 25, 55));

        Runnable updateSalaryPreview = () -> {
            try {
                double h = Double.parseDouble(txtHours.getText().trim().replace(",", ".").replaceAll("[^0-9.]", ""));
                double rt = Double.parseDouble(txtRate.getText().trim().replaceAll("[^0-9]", ""));
                lblCalcSalary.setText(String.format("%,.0f VND", h * rt));
            } catch (Exception ex) {
                lblCalcSalary.setText("0 VND");
            }
        };
        txtHours.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
        });
        txtRate.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updateSalaryPreview.run(); }
        });

        JTextField txtPhone = new JTextField(oldPhone);

        Object[] fields = {
            "Staff ID: #" + id,
            "Staff Full Name:", txtName,
            "System Role & Permissions:", cbRole,
            "Work Shift:", cbShift,
            "Total Hours Worked:", txtHours,
            "Hourly Rate (VND / hour):", txtRate,
            "Updated Total Salary:", lblCalcSalary,
            "Phone Number:", txtPhone
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Edit Staff, Work Hours & Role (#" + id + ")", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String name = txtName.getText().trim();
            String phone = txtPhone.getText().trim();

            if (name.isEmpty() || phone.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Staff Name and Phone Number cannot be empty!");
                return;
            }
            try {
                double hours = Double.parseDouble(txtHours.getText().trim().replace(",", ".").replaceAll("[^0-9.]", ""));
                double rate = Double.parseDouble(txtRate.getText().trim().replaceAll("[^0-9]", ""));
                String rawRole = String.valueOf(cbRole.getSelectedItem()).trim();
                String role = rawRole.contains("ADMIN") ? "ADMIN" : (rawRole.contains("WAREHOUSE") ? "WAREHOUSE" : (rawRole.contains("SALES") ? "SALES" : "STAFF"));
                String shift = String.valueOf(cbShift.getSelectedItem()).trim();

                if (DatabaseHelper.updateEmployeeWithAccount(id, name, role, shift, hours, rate, phone, "", "", "")) {
                    reloadAll();
                    JOptionPane.showMessageDialog(this, "Staff profile, work hours, and role updated successfully!");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid Hours or Hourly Rate number!");
            }
        }
    }

    private void showLogHoursDialog() {
        int r = staffTable.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Please select a staff member from the table to log/calculate work hours!");
            return;
        }

        int id = (int) staffModel.getValueAt(r, 0);
        String name = String.valueOf(staffModel.getValueAt(r, 1));
        String oldHoursRaw = String.valueOf(staffModel.getValueAt(r, 4)).replace("h", "").trim().replace(",", ".");
        String oldRateRaw = String.valueOf(staffModel.getValueAt(r, 5)).replaceAll("[^0-9]", "");

        double curHours = 0;
        double hourlyRate = 35000;
        try {
            curHours = Double.parseDouble(oldHoursRaw);
            double rt = Double.parseDouble(oldRateRaw);
            if (rt > 0) hourlyRate = rt;
        } catch (Exception ignored) {}

        JTextField txtAddHours = new JTextField("8");
        JTextField txtRate = new JTextField(String.format("%.0f", hourlyRate));
        JLabel lblTotalHoursPreview = new JLabel(String.format("%.1f hours", curHours + 8.0));
        JLabel lblTotalSalaryPreview = new JLabel(String.format("%,.0f VND", (curHours + 8.0) * hourlyRate));
        lblTotalSalaryPreview.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTotalSalaryPreview.setForeground(new Color(229, 25, 55));

        final double baseHours = curHours;
        Runnable recalc = () -> {
            try {
                double addH = Double.parseDouble(txtAddHours.getText().trim().replace(",", ".").replaceAll("[^0-9.]", ""));
                double rt = Double.parseDouble(txtRate.getText().trim().replaceAll("[^0-9]", ""));
                double totH = baseHours + addH;
                lblTotalHoursPreview.setText(String.format("%.1f hours", totH));
                lblTotalSalaryPreview.setText(String.format("%,.0f VND", totH * rt));
            } catch (Exception ex) {
                lblTotalHoursPreview.setText(String.format("%.1f hours", baseHours));
                lblTotalSalaryPreview.setText("0 VND");
            }
        };

        txtAddHours.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { recalc.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { recalc.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { recalc.run(); }
        });
        txtRate.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { recalc.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { recalc.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { recalc.run(); }
        });

        Object[] fields = {
            "Staff Member: " + name + " (ID: #" + id + ")",
            "Current Accumulated Hours: " + String.format("%.1f hours", curHours),
            "Add Worked Shift Hours (e.g. 8h):", txtAddHours,
            "Hourly Wage Rate (VND / hour):", txtRate,
            "New Total Hours Worked:", lblTotalHoursPreview,
            "Calculated Total Payout Salary:", lblTotalSalaryPreview
        };

        if (JOptionPane.showConfirmDialog(this, fields, "Log Work Hours & Calculate Payroll (" + name + ")", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                double addH = Double.parseDouble(txtAddHours.getText().trim().replace(",", ".").replaceAll("[^0-9.]", ""));
                double rt = Double.parseDouble(txtRate.getText().trim().replaceAll("[^0-9]", ""));
                double newTotHours = baseHours + addH;
                double newSalary = newTotHours * rt;

                try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
                     PreparedStatement ps = conn.prepareStatement("UPDATE NhanVien SET so_gio_lam=?, luong_gio=?, luong=? WHERE id=?")) {
                    ps.setDouble(1, newTotHours);
                    ps.setDouble(2, rt);
                    ps.setDouble(3, newSalary);
                    ps.setInt(4, id);
                    ps.executeUpdate();
                    reloadAll();
                    JOptionPane.showMessageDialog(this, "Logged " + addH + " hours for " + name + "!\nNew Total Hours: " + newTotHours + "h\nTotal Salary: " + String.format("%,.0f VND", newSalary));
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to log hours: " + ex.getMessage());
            }
        }
    }

    private void drawPieChart(Graphics2D g2, int w, int h) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.setColor(new Color(0, 114, 54));
        g2.drawString("PIE CHART: LOYAL/ACTIVE VS INACTIVE CUSTOMERS", 14, 24);

        List<Object[]> custs = DatabaseHelper.getCustomerAccounts();
        int active = 0, inactive = 0;
        for (Object[] c : custs) {
            if ("Active".equals(c[5])) active++;
            else inactive++;
        }
        int total = Math.max(1, active + inactive);
        int angleActive = (int) Math.round(360.0 * active / total);

        int size = Math.max(120, Math.min(w / 2 - 30, h - 85));
        int circleX = 35;
        int circleY = 44;

        g2.setColor(new Color(0, 136, 72));
        g2.fillArc(circleX, circleY, size, size, 0, angleActive);
        g2.setColor(new Color(229, 25, 55));
        g2.fillArc(circleX, circleY, size, size, angleActive, 360 - angleActive);

        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2));
        g2.drawOval(circleX, circleY, size, size);

        int lx = circleX + size + 30;
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.setColor(new Color(0, 136, 72));
        g2.fillRect(lx, circleY + 35, 16, 16);
        g2.setColor(Color.DARK_GRAY);
        g2.drawString("Active / Loyal: " + active + " (" + (active * 100 / total) + "%)", lx + 24, circleY + 48);

        g2.setColor(new Color(229, 25, 55));
        g2.fillRect(lx, circleY + 70, 16, 16);
        g2.setColor(Color.DARK_GRAY);
        g2.drawString("Inactive: " + inactive + " (" + (inactive * 100 / total) + "%)", lx + 24, circleY + 83);
    }

    private void drawBarChart(Graphics2D g2, int w, int h) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.setColor(new Color(0, 119, 182));
        g2.drawString("BAR CHART: CUSTOMER LOYALTY REWARD POINTS", 14, 24);

        List<Object[]> custs = DatabaseHelper.getCustomerAccounts();
        if (custs.isEmpty()) return;
        int maxPts = 100;
        for (Object[] c : custs) maxPts = Math.max(maxPts, (int) c[4]);

        int baseLine = h - 42;
        int maxBarH = h - 90;
        int barW = Math.min(60, (w - 80) / custs.size() - 20);
        int x = 45;

        g2.setColor(new Color(180, 190, 200));
        g2.drawLine(30, baseLine, w - 25, baseLine);

        for (Object[] c : custs) {
            int pts = (int) c[4];
            int barH = (int) ((double) pts / maxPts * maxBarH);
            g2.setColor(new Color(0, 136, 72));
            g2.fillRect(x, baseLine - barH, barW, barH);
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g2.drawString(pts + " pts", x + 4, baseLine - barH - 6);
            g2.drawString((String) c[0], x + 6, baseLine + 18);
            x += barW + 30;
        }
    }

    public void reloadAll() {
        if (staffModel != null) {
            staffModel.setRowCount(0);
            for (Object[] emp : DatabaseHelper.getEmployees()) staffModel.addRow(emp);
        }
        if (kpiModel != null) {
            kpiModel.setRowCount(0);
            int rank = 1;
            for (Object[] row : DatabaseHelper.getStaffKPIRecommendations()) {
                kpiModel.addRow(new Object[]{rank++, row[1], row[2], row[3], row[4], row[5], row[6], row[7]});
            }
        }
        custModel.setRowCount(0);
        for (Object[] r : DatabaseHelper.getCustomerAccounts()) custModel.addRow(r);
        reloadCustomerOrders("");
        pieChartCanvas.repaint();
        barChartCanvas.repaint();
    }

    private void reloadCustomerOrders(String filter) {
        orderModel.setRowCount(0);
        for (Object[] r : DatabaseHelper.getOrders(filter)) orderModel.addRow(r);
    }

    private void showCreateCustDialog() {
        JTextField txtName = new JTextField(), txtPhone = new JTextField(), txtUser = new JTextField(), txtPass = new JTextField();
        if (JOptionPane.showConfirmDialog(this, new Object[]{
                "Staff Name (KPI):", txtUser,
                "Customer Full Name:", txtName,
                "Phone Number:", txtPhone,
                "Assigned Password:", txtPass
            }, "Issue Customer Account In-Store", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String staff = txtUser.getText().trim();
            String name = txtName.getText().trim();
            String phone = txtPhone.getText().trim();
            String pass = txtPass.getText().trim();

            if (staff.isEmpty() || name.isEmpty() || phone.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill in all fields (Staff Name, Customer Name, Phone, Password)!");
                return;
            }
            if (DatabaseHelper.isCustomerPhoneExists(phone, null)) {
                JOptionPane.showMessageDialog(this, "This phone number is already registered!", "Duplicate Phone", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (DatabaseHelper.createCustomerAccountByStaff(staff, pass, name, phone)) {
                JOptionPane.showMessageDialog(this, "Customer account issued successfully (+50 welcome points)!");
                reloadAll();
            } else {
                JOptionPane.showMessageDialog(this, "Could not save customer! Please check database or phone number.");
            }
        }
    }
}
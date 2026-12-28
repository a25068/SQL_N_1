import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ShiftSchedulePanel extends JPanel {
    private final DefaultTableModel shiftModel;
    private final JTable shiftTable;
    private final JComboBox<String> cbStaff;
    private final JComboBox<String> cbShift;
    private final JComboBox<String> cbRolePos;
    private final JTextField txtDate;
    private final JTextField txtNote;

    public ShiftSchedulePanel(String currentUser) {
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(241, 245, 249));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        initShiftTableDB();

        // --- TOP FORM: PHÂN CA NHÂN VIÊN ---
        JPanel formCard = new JPanel(new BorderLayout(8, 8));
        formCard.setBackground(Color.WHITE);
        formCard.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(203, 213, 225), 1, true),
            new EmptyBorder(12, 14, 12, 14)
        ));

        JLabel lblTitle = new JLabel("STAFF WORK SHIFT SCHEDULER");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTitle.setForeground(new Color(0, 114, 54));
        formCard.add(lblTitle, BorderLayout.NORTH);

        JPanel fieldsGrid = new JPanel(new GridLayout(2, 3, 12, 8));
        fieldsGrid.setBackground(Color.WHITE);

        cbStaff = new JComboBox<>();
        loadStaffList(currentUser);

        cbShift = new JComboBox<>(new String[]{
            "Morning Shift (06:00 - 14:00)",
            "Afternoon Shift (14:00 - 22:00)",
            "Administrative Shift (08:00 - 17:00)",
            "Weekend Overtime Shift (07:00 - 15:00)"
        });

        cbRolePos = new JComboBox<>(new String[]{
            "Cashier (POS Counter 1)",
            "Cashier (POS Counter 2)",
            "Customer Consultant & Shelf Organizer",
            "Inventory Audit & Fresh Produce Receiving",
            "Online Order Packing & Delivery"
        });

        txtDate = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        txtNote = new JTextField();

        fieldsGrid.add(wrapField("Staff Member:", cbStaff));
        fieldsGrid.add(wrapField("Work Shift:", cbShift));
        fieldsGrid.add(wrapField("Assigned Position:", cbRolePos));
        fieldsGrid.add(wrapField("Work Date (YYYY-MM-DD):", txtDate));
        fieldsGrid.add(wrapField("Shift Note:", txtNote));

        JPanel actionBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 16));
        actionBox.setBackground(Color.WHITE);

        JButton btnAssign = new JButton("+ Assign Shift");
        btnAssign.setBackground(new Color(0, 136, 72));
        btnAssign.setForeground(Color.WHITE);
        btnAssign.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnAssign.setFocusPainted(false);
        btnAssign.addActionListener(e -> assignShift());

        JButton btnDelete = new JButton("Delete Shift");
        btnDelete.setBackground(new Color(229, 25, 55));
        btnDelete.setForeground(Color.WHITE);
        btnDelete.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnDelete.setFocusPainted(false);
        btnDelete.addActionListener(e -> deleteSelectedShift());

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> {
            loadStaffList(currentUser);
            loadShiftTable();
        });

        actionBox.add(btnAssign);
        actionBox.add(btnDelete);
        actionBox.add(btnRefresh);
        fieldsGrid.add(actionBox);

        formCard.add(fieldsGrid, BorderLayout.CENTER);
        add(formCard, BorderLayout.NORTH);

        // --- CENTER TABLE: DANH SÁCH LỊCH PHÂN CA ---
        shiftModel = new DefaultTableModel(
            new String[]{"ID", "Work Date", "Staff Member", "Shift", "Assigned Position", "Note", "Status"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        shiftTable = new JTable(shiftModel);
        shiftTable.setRowHeight(28);
        shiftTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        shiftTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        shiftTable.getTableHeader().setBackground(new Color(0, 114, 54));
        shiftTable.getTableHeader().setForeground(Color.WHITE);
        shiftTable.getColumnModel().getColumn(0).setMaxWidth(50);

        JScrollPane scroll = new JScrollPane(shiftTable);
        scroll.setBorder(new LineBorder(new Color(203, 213, 225), 1, true));
        add(scroll, BorderLayout.CENTER);

        loadShiftTable();
    }

    private JPanel wrapField(String label, JComponent comp) {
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

    private void loadStaffList(String currentUser) {
        cbStaff.removeAllItems();
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
             Statement st = conn.createStatement()) {
            ResultSet rs = st.executeQuery("SELECT username, full_name, role FROM users WHERE role != 'CUSTOMER'");
            while (rs.next()) {
                String u = rs.getString("username");
                String fn = rs.getString("full_name");
                String r = rs.getString("role");
                cbStaff.addItem((fn != null && !fn.isEmpty() ? fn : u) + " (" + u + " - " + r + ")");
            }
        } catch (Exception ignored) {}

        if (cbStaff.getItemCount() == 0) {
            if (currentUser != null && !currentUser.isEmpty()) cbStaff.addItem(currentUser);
            cbStaff.addItem("Nguyen Van An (nv_banhang1)");
            cbStaff.addItem("Tran Thi Binh (nv_banhang2)");
            cbStaff.addItem("Le Hoang Nam (nv_kho1)");
        }
    }

    private void assignShift() {
        String staff = String.valueOf(cbStaff.getSelectedItem());
        String shift = String.valueOf(cbShift.getSelectedItem());
        String pos = String.valueOf(cbRolePos.getSelectedItem());
        String date = txtDate.getText().trim();
        String note = txtNote.getText().trim();

        if (date.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter work date!");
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

            txtNote.setText("");
            loadShiftTable();
            JOptionPane.showMessageDialog(this, "Shift successfully assigned to: " + staff);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving shift: " + ex.getMessage());
        }
    }

    private void deleteSelectedShift() {
        int r = shiftTable.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Please select a shift row to delete!");
            return;
        }
        int id = Integer.parseInt(shiftModel.getValueAt(r, 0).toString());
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:bhx.db");
             PreparedStatement ps = conn.prepareStatement("DELETE FROM staff_shifts WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            loadShiftTable();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error deleting shift: " + ex.getMessage());
        }
    }

    public void loadShiftTable() {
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
}
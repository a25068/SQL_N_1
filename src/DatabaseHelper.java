import javax.swing.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DatabaseHelper {
    private static final String DB_URL = "jdbc:sqlite:bhx.db?foreign_keys=on";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    public static void initDatabase() {
        try { Class.forName("org.sqlite.JDBC"); } catch (Exception ignored) {}
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE TABLE IF NOT EXISTS TaiKhoan (" +
                         "username TEXT PRIMARY KEY, " +
                         "password TEXT NOT NULL, " +
                         "ho_ten TEXT NOT NULL, " +
                         "sdt TEXT DEFAULT '', " +
                         "vai_tro TEXT NOT NULL, " +
                         "diem_thuong INTEGER DEFAULT 0, " +
                         "trang_thai TEXT DEFAULT 'Active')");

            stmt.execute("CREATE TABLE IF NOT EXISTS NhanVien (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "ho_ten TEXT NOT NULL, " +
                         "chuc_vu TEXT NOT NULL, " +
                         "ca_lam TEXT NOT NULL, " +
                         "luong REAL NOT NULL, " +
                         "sdt TEXT NOT NULL, " +
                         "so_gio_lam REAL DEFAULT 0, " +
                         "luong_gio REAL DEFAULT 0, " +
                         "username TEXT DEFAULT '', " +
                         "password TEXT DEFAULT '')");

            try { stmt.execute("ALTER TABLE NhanVien ADD COLUMN so_gio_lam REAL DEFAULT 0"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE NhanVien ADD COLUMN luong_gio REAL DEFAULT 0"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE NhanVien ADD COLUMN username TEXT DEFAULT ''"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE NhanVien ADD COLUMN password TEXT DEFAULT ''"); } catch (Exception ignored) {}

            stmt.execute("CREATE TABLE IF NOT EXISTS NhaCungCap (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "ten_ncc TEXT NOT NULL, " +
                         "sdt TEXT NOT NULL, " +
                         "dia_chi TEXT NOT NULL)");
            try { stmt.execute("ALTER TABLE NhaCungCap ADD COLUMN trang_thai TEXT DEFAULT 'ACTIVE'"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE NhaCungCap ADD COLUMN ngay_ngung TEXT DEFAULT ''"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE NhaCungCap ADD COLUMN ghi_chu TEXT DEFAULT ''"); } catch (Exception ignored) {}

            stmt.execute("CREATE TABLE IF NOT EXISTS SanPham (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "danh_muc_lon TEXT NOT NULL, " +
                         "danh_muc_con TEXT NOT NULL, " +
                         "ten TEXT NOT NULL, " +
                         "gia REAL NOT NULL, " +
                         "ton_kho INTEGER NOT NULL, " +
                         "muc_bao_dong INTEGER DEFAULT 15, " +
                         "dot_khuyen_mai TEXT DEFAULT 'None', " +
                         "hien_thi INTEGER DEFAULT 1, " +
                         "hinh_anh TEXT DEFAULT '')");

            stmt.execute("CREATE TABLE IF NOT EXISTS LoNhapKho (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "san_pham_id INTEGER NOT NULL, " +
                         "ten_sp TEXT NOT NULL, " +
                         "ncc TEXT NOT NULL, " +
                         "ngay_nhap TEXT NOT NULL, " +
                         "han_su_dung TEXT NOT NULL, " +
                         "so_luong_nhap INTEGER NOT NULL, " +
                         "so_luong_con INTEGER NOT NULL, " +
                         "FOREIGN KEY (san_pham_id) REFERENCES SanPham(id) ON UPDATE CASCADE ON DELETE RESTRICT)");

            stmt.execute("CREATE TABLE IF NOT EXISTS HangHuBe (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "san_pham_id INTEGER NOT NULL, " +
                         "ten_sp TEXT NOT NULL, " +
                         "so_luong_hong INTEGER NOT NULL, " +
                         "nguyen_nhan TEXT NOT NULL, " +
                         "trang_thai_xu_ly TEXT NOT NULL, " +
                         "ngay_ghi_nhan TEXT NOT NULL, " +
                         "FOREIGN KEY (san_pham_id) REFERENCES SanPham(id) ON UPDATE CASCADE ON DELETE RESTRICT)");

            stmt.execute("CREATE TABLE IF NOT EXISTS HoaDon (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "khach_hang TEXT NOT NULL, " +
                         "nhan_vien_ban TEXT NOT NULL, " +
                         "ca_lam TEXT NOT NULL, " +
                         "ngay_tao TEXT NOT NULL, " +
                         "dot_khuyen_mai TEXT DEFAULT 'None', " +
                         "tong_tien REAL NOT NULL, " +
                         "chi_tiet TEXT NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS DoiTraHang (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "ma_hoa_don TEXT NOT NULL, " +
                         "ten_sp TEXT NOT NULL, " +
                         "so_luong_tra INTEGER NOT NULL, " +
                         "ly_do TEXT NOT NULL, " +
                         "ngay_tra TEXT NOT NULL)");
            try { stmt.execute("ALTER TABLE DoiTraHang ADD COLUMN loai TEXT DEFAULT 'RETURN'"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE DoiTraHang ADD COLUMN san_pham_thay_the TEXT DEFAULT ''"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE DoiTraHang ADD COLUMN so_luong_thay_the INTEGER DEFAULT 0"); } catch (Exception ignored) {}

            stmt.execute("CREATE TABLE IF NOT EXISTS Vouchers (" +
                         "code TEXT PRIMARY KEY, " +
                         "discount_type TEXT NOT NULL, " +
                         "discount_value REAL NOT NULL, " +
                         "min_order REAL DEFAULT 0, " +
                         "usage_limit INTEGER DEFAULT 100, " +
                         "description TEXT DEFAULT '')");

            stmt.execute("CREATE TABLE IF NOT EXISTS BaoCaoCuoiCa (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "ngay_bao_cao TEXT NOT NULL, " +
                         "ca_lam TEXT NOT NULL, " +
                         "nhan_vien TEXT NOT NULL, " +
                         "so_don INTEGER DEFAULT 0, " +
                         "doanh_thu_tien_mat REAL DEFAULT 0, " +
                         "doanh_thu_chuyen_khoan REAL DEFAULT 0, " +
                         "tong_doanh_thu REAL DEFAULT 0, " +
                         "tien_thuc_thu_ket REAL DEFAULT 0, " +
                         "chenh_lech REAL DEFAULT 0, " +
                         "ghi_chu TEXT DEFAULT '', " +
                         "thoi_gian_chot TEXT NOT NULL)");

            ensureUsersAndOrdersSchema(conn);
            mergeDuplicateCustomerPhones(conn);
            stmt.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_users_customer_phone_unique " +
                         "ON users(TRIM(phone)) WHERE UPPER(role) = 'CUSTOMER' AND TRIM(COALESCE(phone, '')) <> ''");
            ensureProductForeignKeys(conn);
            ensureOrdersForeignKey(conn);
            reconcileInventoryBatches(conn);

            ResultSet rsVoucher = stmt.executeQuery("SELECT COUNT(*) FROM Vouchers");
            if (rsVoucher.next() && rsVoucher.getInt(1) == 0) {
                stmt.execute("INSERT INTO Vouchers VALUES ('BHX10', 'PERCENT', 10, 50000, 100, '10% Off Orders from 50,000 VND')");
                stmt.execute("INSERT INTO Vouchers VALUES ('GIAM20K', 'FIXED', 20000, 100000, 50, '20,000 VND Off Orders from 100,000 VND')");
                stmt.execute("INSERT INTO Vouchers VALUES ('NEW50K', 'FIXED', 50000, 250000, 30, '50,000 VND Off Orders from 250,000 VND')");
            }

            ResultSet rsEmp = stmt.executeQuery("SELECT COUNT(*) FROM NhanVien");
            if (rsEmp.next() && rsEmp.getInt(1) == 0) {
                stmt.execute("INSERT INTO NhanVien (ho_ten, chuc_vu, ca_lam, so_gio_lam, luong_gio, luong, sdt, username, password) VALUES ('Thao Quyen', 'Store Manager (Admin)', 'Office Shift (8AM-5PM)', 200, 70000, 14000000, '0939213407', 'admin', '123456')");
                stmt.execute("INSERT INTO NhanVien (ho_ten, chuc_vu, ca_lam, so_gio_lam, luong_gio, luong, sdt, username, password) VALUES ('Minh Nhut', 'Sales & Stock Staff', 'Morning Shift (6AM-2PM)', 180, 45000, 8100000, '0900000003', 'sales', '345678')");
                stmt.execute("INSERT INTO NhanVien (ho_ten, chuc_vu, ca_lam, so_gio_lam, luong_gio, luong, sdt, username, password) VALUES ('Tan Sang', 'Warehouse Staff', 'Afternoon Shift (2PM-10PM)', 176, 45000, 7920000, '0900000002', 'warehouse', '234567')");
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "SQLite Database Error: " + e.getMessage());
        }
    }

    private static void ensureUsersAndOrdersSchema(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                         "username TEXT PRIMARY KEY, password TEXT, role TEXT, full_name TEXT, phone TEXT, " +
                         "created_by TEXT, points INTEGER DEFAULT 0, status TEXT DEFAULT 'Active', " +
                         "gmail TEXT, dob TEXT)");
            stmt.execute("CREATE TABLE IF NOT EXISTS orders (" +
                         "order_id TEXT PRIMARY KEY, customer_username TEXT, customer_name TEXT, " +
                         "order_date TEXT, items_summary TEXT, total_amount REAL, payment_method TEXT, " +
                         "status TEXT DEFAULT 'COMPLETED', return_reason TEXT, " +
                         "FOREIGN KEY (customer_username) REFERENCES users(username) ON UPDATE CASCADE ON DELETE SET NULL)");
        }
        ensureColumn(conn, "users", "role", "TEXT");
        ensureColumn(conn, "users", "phone", "TEXT");
        ensureColumn(conn, "users", "created_by", "TEXT");
        ensureColumn(conn, "users", "points", "INTEGER DEFAULT 0");
        ensureColumn(conn, "users", "status", "TEXT DEFAULT 'Active'");
        ensureColumn(conn, "users", "gmail", "TEXT");
        ensureColumn(conn, "users", "dob", "TEXT");
        ensureColumn(conn, "orders", "customer_username", "TEXT");
        ensureColumn(conn, "orders", "customer_name", "TEXT");
        ensureColumn(conn, "orders", "order_date", "TEXT");
        ensureColumn(conn, "orders", "items_summary", "TEXT");
        ensureColumn(conn, "orders", "total_amount", "REAL");
        ensureColumn(conn, "orders", "payment_method", "TEXT");
        ensureColumn(conn, "orders", "status", "TEXT DEFAULT 'COMPLETED'");
        ensureColumn(conn, "orders", "return_reason", "TEXT");
    }

    private static void ensureColumn(Connection conn, String table, String column, String definition) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) return;
            }
        }
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private static boolean hasForeignKey(Connection conn, String table, String fromColumn,
                                         String parentTable, String toColumn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA foreign_key_list(" + table + ")")) {
            while (rs.next()) {
                if (fromColumn.equalsIgnoreCase(rs.getString("from"))
                        && parentTable.equalsIgnoreCase(rs.getString("table"))
                        && toColumn.equalsIgnoreCase(rs.getString("to"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void ensureProductForeignKeys(Connection conn) throws SQLException {
        ensureForeignKey(conn, "LoNhapKho", "LoNhapKho_legacy_fk", "san_pham_id",
                "SanPham", "id",
                "CREATE TABLE LoNhapKho (id INTEGER PRIMARY KEY AUTOINCREMENT, san_pham_id INTEGER NOT NULL, " +
                "ten_sp TEXT NOT NULL, ncc TEXT NOT NULL, ngay_nhap TEXT NOT NULL, han_su_dung TEXT NOT NULL, " +
                "so_luong_nhap INTEGER NOT NULL, so_luong_con INTEGER NOT NULL, " +
                "FOREIGN KEY (san_pham_id) REFERENCES SanPham(id) ON UPDATE CASCADE ON DELETE RESTRICT)",
                "INSERT INTO LoNhapKho (id, san_pham_id, ten_sp, ncc, ngay_nhap, han_su_dung, so_luong_nhap, so_luong_con) " +
                "SELECT id, san_pham_id, ten_sp, ncc, ngay_nhap, han_su_dung, so_luong_nhap, so_luong_con FROM LoNhapKho_legacy_fk");
        ensureForeignKey(conn, "HangHuBe", "HangHuBe_legacy_fk", "san_pham_id",
                "SanPham", "id",
                "CREATE TABLE HangHuBe (id INTEGER PRIMARY KEY AUTOINCREMENT, san_pham_id INTEGER NOT NULL, " +
                "ten_sp TEXT NOT NULL, so_luong_hong INTEGER NOT NULL, nguyen_nhan TEXT NOT NULL, " +
                "trang_thai_xu_ly TEXT NOT NULL, ngay_ghi_nhan TEXT NOT NULL, " +
                "FOREIGN KEY (san_pham_id) REFERENCES SanPham(id) ON UPDATE CASCADE ON DELETE RESTRICT)",
                "INSERT INTO HangHuBe (id, san_pham_id, ten_sp, so_luong_hong, nguyen_nhan, trang_thai_xu_ly, ngay_ghi_nhan) " +
                "SELECT id, san_pham_id, ten_sp, so_luong_hong, nguyen_nhan, trang_thai_xu_ly, ngay_ghi_nhan FROM HangHuBe_legacy_fk");
    }

    private static void ensureOrdersForeignKey(Connection conn) throws SQLException {
        ensureForeignKey(conn, "orders", "orders_legacy_fk", "customer_username",
                "users", "username",
                "CREATE TABLE orders (order_id TEXT PRIMARY KEY, customer_username TEXT, customer_name TEXT, " +
                "order_date TEXT, items_summary TEXT, total_amount REAL, payment_method TEXT, " +
                "status TEXT DEFAULT 'COMPLETED', return_reason TEXT, " +
                "FOREIGN KEY (customer_username) REFERENCES users(username) ON UPDATE CASCADE ON DELETE SET NULL)",
                "INSERT INTO orders (order_id, customer_username, customer_name, order_date, items_summary, total_amount, payment_method, status, return_reason) " +
                "SELECT order_id, customer_username, customer_name, order_date, items_summary, total_amount, payment_method, status, return_reason FROM orders_legacy_fk");
    }

    private static void ensureForeignKey(Connection conn, String table, String legacyTable,
                                         String fromColumn, String parentTable, String toColumn,
                                         String createSql, String copySql) throws SQLException {
        if (hasForeignKey(conn, table, fromColumn, parentTable, toColumn)) return;
        String orphanSql = "SELECT COUNT(*) FROM " + table + " child LEFT JOIN " + parentTable +
                " parent ON child." + fromColumn + " = parent." + toColumn +
                " WHERE child." + fromColumn + " IS NOT NULL AND parent." + toColumn + " IS NULL";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(orphanSql)) {
            if (rs.next() && rs.getInt(1) > 0) {
                throw new SQLException("Cannot add foreign key to " + table + ": orphan records exist.");
            }
        }

        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE " + table + " RENAME TO " + legacyTable);
            stmt.execute(createSql);
            stmt.execute(copySql);
            stmt.execute("DROP TABLE " + legacyTable);
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(autoCommit);
        }
    }

    private static void mergeDuplicateCustomerPhones(Connection conn) throws SQLException {
        List<String> duplicatePhones = new ArrayList<>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT TRIM(phone) FROM users WHERE UPPER(role) = 'CUSTOMER' " +
                     "AND TRIM(COALESCE(phone, '')) <> '' GROUP BY TRIM(phone) HAVING COUNT(*) > 1")) {
            while (rs.next()) duplicatePhones.add(rs.getString(1));
        }
        if (duplicatePhones.isEmpty()) return;

        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            for (String phone : duplicatePhones) {
                List<CustomerAccount> accounts = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT username, COALESCE(points, 0), COALESCE(status, 'Active'), " +
                        "COALESCE(gmail, ''), COALESCE(dob, ''), COALESCE(created_by, '') " +
                        "FROM users WHERE UPPER(role) = 'CUSTOMER' AND TRIM(phone) = ?")) {
                    ps.setString(1, phone);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            accounts.add(new CustomerAccount(rs.getString(1), rs.getInt(2),
                                    rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)));
                        }
                    }
                }
                accounts.sort((a, b) -> {
                    int phoneUsername = Boolean.compare(!phone.equals(a.username), !phone.equals(b.username));
                    if (phoneUsername != 0) return phoneUsername;
                    int activeStatus = Boolean.compare(!"ACTIVE".equalsIgnoreCase(a.status), !"ACTIVE".equalsIgnoreCase(b.status));
                    return activeStatus != 0 ? activeStatus : a.username.compareToIgnoreCase(b.username);
                });

                CustomerAccount primary = accounts.get(0);
                int points = 0;
                boolean anyActive = false;
                String gmail = "";
                String dob = "";
                String createdBy = "";
                for (CustomerAccount account : accounts) {
                    points += account.points;
                    anyActive |= "ACTIVE".equalsIgnoreCase(account.status);
                    if (gmail.isEmpty()) gmail = account.gmail.trim();
                    if (dob.isEmpty()) dob = account.dob.trim();
                    if (createdBy.isEmpty()) createdBy = account.createdBy.trim();
                    if (!primary.username.equals(account.username)) {
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE orders SET customer_username = ? WHERE customer_username = ?")) {
                            ps.setString(1, primary.username);
                            ps.setString(2, account.username);
                            ps.executeUpdate();
                        }
                        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE username = ?")) {
                            ps.setString(1, account.username);
                            ps.executeUpdate();
                        }
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE users SET phone = ?, points = ?, status = ?, gmail = ?, dob = ?, created_by = ? WHERE username = ?")) {
                    ps.setString(1, phone);
                    ps.setInt(2, points);
                    ps.setString(3, anyActive ? "Active" : primary.status);
                    ps.setString(4, gmail);
                    ps.setString(5, dob);
                    ps.setString(6, createdBy);
                    ps.setString(7, primary.username);
                    ps.executeUpdate();
                }
            }
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(autoCommit);
        }
    }

    private static final class CustomerAccount {
        private final String username;
        private final int points;
        private final String status;
        private final String gmail;
        private final String dob;
        private final String createdBy;

        private CustomerAccount(String username, int points, String status, String gmail, String dob, String createdBy) {
            this.username = username;
            this.points = points;
            this.status = status;
            this.gmail = gmail;
            this.dob = dob;
            this.createdBy = createdBy;
        }
    }

    private static void reconcileInventoryBatches(Connection conn) throws SQLException {
        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id, ten, ton_kho FROM SanPham ORDER BY id")) {
            while (rs.next()) {
                reconcileProductBatches(conn, rs.getInt("id"), rs.getString("ten"), rs.getInt("ton_kho"));
            }
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(autoCommit);
        }
    }

    private static void reconcileProductBatches(Connection conn, int productId, String productName,
                                                int stock) throws SQLException {
        if (stock < 0) throw new SQLException("Product stock cannot be negative: " + productId);
        List<long[]> batches = new ArrayList<>();
        long batchStock = 0;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id, so_luong_con FROM LoNhapKho WHERE san_pham_id = ? ORDER BY id DESC")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int remaining = rs.getInt("so_luong_con");
                    if (remaining < 0) throw new SQLException("Negative batch stock: " + rs.getInt("id"));
                    batches.add(new long[]{rs.getInt("id"), remaining});
                    batchStock += remaining;
                }
            }
        }
        long difference = stock - batchStock;
        if (difference > 0) {
            String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO LoNhapKho (san_pham_id, ten_sp, ncc, ngay_nhap, han_su_dung, so_luong_nhap, so_luong_con) " +
                    "VALUES (?, ?, 'Opening balance reconciliation', ?, '', ?, ?)")) {
                ps.setInt(1, productId);
                ps.setString(2, productName);
                ps.setString(3, today);
                ps.setLong(4, difference);
                ps.setLong(5, difference);
                ps.executeUpdate();
            }
        } else if (difference < 0) {
            long surplus = -difference;
            for (long[] batch : batches) {
                long reduction = Math.min(surplus, batch[1]);
                if (reduction > 0) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE LoNhapKho SET so_luong_con = so_luong_con - ? WHERE id = ?")) {
                        ps.setLong(1, reduction);
                        ps.setLong(2, batch[0]);
                        ps.executeUpdate();
                    }
                    surplus -= reduction;
                }
                if (surplus == 0) break;
            }
            if (surplus != 0) throw new SQLException("Could not reconcile inventory batches for product " + productId);
        }
    }

    private static boolean deductInventoryBatches(Connection conn, int productId, int quantity) throws SQLException {
        if (quantity <= 0) return false;
        int remaining = quantity;
        try (PreparedStatement batches = conn.prepareStatement(
                "SELECT id, so_luong_con FROM LoNhapKho WHERE san_pham_id = ? AND so_luong_con > 0 ORDER BY ngay_nhap ASC, id ASC");
             PreparedStatement deduct = conn.prepareStatement(
                     "UPDATE LoNhapKho SET so_luong_con = so_luong_con - ? WHERE id = ? AND so_luong_con >= ?")) {
            batches.setInt(1, productId);
            try (ResultSet rs = batches.executeQuery()) {
                while (rs.next() && remaining > 0) {
                    int amount = Math.min(remaining, rs.getInt("so_luong_con"));
                    deduct.setInt(1, amount);
                    deduct.setInt(2, rs.getInt("id"));
                    deduct.setInt(3, amount);
                    if (deduct.executeUpdate() != 1) return false;
                    remaining -= amount;
                }
            }
        }
        return remaining == 0;
    }

    // --- DUPLICATE CHECK HELPERS ---
    public static boolean isCustomerPhoneExists(String phone, String excludePhone) {
        if (phone == null || phone.trim().isEmpty()) return false;
        String clean = phone.trim();
        String ex = (excludePhone == null) ? "" : excludePhone.trim();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM users WHERE TRIM(phone) = ? AND TRIM(phone) <> ?")) {
            ps.setString(1, clean);
            ps.setString(2, ex);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean isProductNameExists(String name, int excludeId) {
        if (name == null || name.trim().isEmpty()) return false;
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM SanPham WHERE LOWER(TRIM(ten)) = LOWER(TRIM(?)) AND id <> ?")) {
            ps.setString(1, name.trim());
            ps.setInt(2, excludeId);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean isSupplierExists(String name, String phone, int excludeId) {
        String n = (name == null) ? "" : name.trim();
        String p = (phone == null) ? "" : phone.trim();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM NhaCungCap WHERE (LOWER(TRIM(ten_ncc)) = LOWER(TRIM(?)) OR (TRIM(?) <> '' AND TRIM(sdt) = TRIM(?))) AND id <> ?")) {
            ps.setString(1, n);
            ps.setString(2, p);
            ps.setString(3, p);
            ps.setInt(4, excludeId);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    // --- END-OF-SHIFT REPORT METHODS ---
    public static double[] getTodayShiftMetrics() {
        double[] stats = new double[]{0, 0, 0, 0};
        String todayIso = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String todayVn = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            boolean readFromOrders = false;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*), " +
                    "COALESCE(SUM(CASE WHEN UPPER(payment_method) LIKE '%COD%' OR UPPER(payment_method) LIKE '%CASH%' THEN total_amount ELSE 0 END), 0), " +
                    "COALESCE(SUM(CASE WHEN UPPER(payment_method) NOT LIKE '%COD%' AND UPPER(payment_method) NOT LIKE '%CASH%' THEN total_amount ELSE 0 END), 0), " +
                    "COALESCE(SUM(total_amount), 0) " +
                    "FROM orders WHERE order_date LIKE ? AND COALESCE(status, 'COMPLETED') != 'RETURNED_REFUNDED'")) {
                ps.setString(1, todayIso + "%");
                ResultSet rs = ps.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    stats[0] = rs.getInt(1);
                    stats[1] = rs.getDouble(2);
                    stats[2] = rs.getDouble(3);
                    stats[3] = rs.getDouble(4);
                    readFromOrders = true;
                }
            } catch (Exception ignored) {}

            if (!readFromOrders) {
                try (PreparedStatement ps2 = conn.prepareStatement(
                        "SELECT COUNT(*), COALESCE(SUM(tong_tien), 0) FROM HoaDon WHERE ngay_tao LIKE ?")) {
                    ps2.setString(1, todayVn + "%");
                    ResultSet rs2 = ps2.executeQuery();
                    if (rs2.next()) {
                        stats[0] = rs2.getInt(1);
                        stats[1] = rs2.getDouble(2);
                        stats[2] = 0;
                        stats[3] = rs2.getDouble(2);
                    }
                } catch (Exception ignored) {}
            }
        } catch (Exception e) { e.printStackTrace(); }
        return stats;
    }

    public static boolean submitEndOfShiftReport(String shift, String staffName, int orderCount, double cashRev, double onlineRev, double actualCashInDrawer, String note) {
        double totalRev = cashRev + onlineRev;
        double diff = actualCashInDrawer - cashRev;
        String reportDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String closedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            try (Statement st = conn.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS BaoCaoCuoiCa (id INTEGER PRIMARY KEY AUTOINCREMENT, ngay_bao_cao TEXT NOT NULL, ca_lam TEXT NOT NULL, nhan_vien TEXT NOT NULL, so_don INTEGER DEFAULT 0, doanh_thu_tien_mat REAL DEFAULT 0, doanh_thu_chuyen_khoan REAL DEFAULT 0, tong_doanh_thu REAL DEFAULT 0, tien_thuc_thu_ket REAL DEFAULT 0, chenh_lech REAL DEFAULT 0, ghi_chu TEXT DEFAULT '', thoi_gian_chot TEXT NOT NULL)");
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO BaoCaoCuoiCa (ngay_bao_cao, ca_lam, nhan_vien, so_don, doanh_thu_tien_mat, doanh_thu_chuyen_khoan, tong_doanh_thu, tien_thuc_thu_ket, chenh_lech, ghi_chu, thoi_gian_chot) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, reportDate);
                ps.setString(2, shift);
                ps.setString(3, staffName);
                ps.setInt(4, orderCount);
                ps.setDouble(5, cashRev);
                ps.setDouble(6, onlineRev);
                ps.setDouble(7, totalRev);
                ps.setDouble(8, actualCashInDrawer);
                ps.setDouble(9, diff);
                ps.setString(10, note);
                ps.setString(11, closedAt);
                ps.executeUpdate();
                return true;
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error saving shift report: " + e.getMessage());
            return false;
        }
    }

    public static List<Object[]> getEndOfShiftReports() {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS BaoCaoCuoiCa (id INTEGER PRIMARY KEY AUTOINCREMENT, ngay_bao_cao TEXT NOT NULL, ca_lam TEXT NOT NULL, nhan_vien TEXT NOT NULL, so_don INTEGER DEFAULT 0, doanh_thu_tien_mat REAL DEFAULT 0, doanh_thu_chuyen_khoan REAL DEFAULT 0, tong_doanh_thu REAL DEFAULT 0, tien_thuc_thu_ket REAL DEFAULT 0, chenh_lech REAL DEFAULT 0, ghi_chu TEXT DEFAULT '', thoi_gian_chot TEXT NOT NULL)");
            ResultSet rs = st.executeQuery("SELECT id, ngay_bao_cao, ca_lam, nhan_vien, so_don, doanh_thu_tien_mat, doanh_thu_chuyen_khoan, tong_doanh_thu, tien_thuc_thu_ket, chenh_lech, ghi_chu, thoi_gian_chot FROM BaoCaoCuoiCa ORDER BY id DESC");
            while (rs.next()) {
                double diff = rs.getDouble("chenh_lech");
                String diffStr = (diff == 0) ? "0 VND (Balanced)" : String.format("%+,.0f VND", diff);
                list.add(new Object[]{
                    "SHIFT-" + String.format("%03d", rs.getInt("id")),
                    rs.getString("ngay_bao_cao"),
                    rs.getString("ca_lam"),
                    rs.getString("nhan_vien"),
                    rs.getInt("so_don"),
                    String.format("%,.0f VND", rs.getDouble("doanh_thu_tien_mat")),
                    String.format("%,.0f VND", rs.getDouble("doanh_thu_chuyen_khoan")),
                    String.format("%,.0f VND", rs.getDouble("tong_doanh_thu")),
                    String.format("%,.0f VND", rs.getDouble("tien_thuc_thu_ket")),
                    diffStr,
                    rs.getString("ghi_chu"),
                    rs.getString("thoi_gian_chot")
                });
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    // --- STAFF MANAGEMENT (HOURLY WAGE + PHONE + LOGIN ACCOUNT + EDIT) ---
    public static List<Object[]> getEmployees() {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS NhanVien (id INTEGER PRIMARY KEY AUTOINCREMENT, ho_ten TEXT NOT NULL, chuc_vu TEXT NOT NULL, ca_lam TEXT NOT NULL, luong REAL NOT NULL, sdt TEXT NOT NULL, so_gio_lam REAL DEFAULT 0, luong_gio REAL DEFAULT 0, username TEXT DEFAULT '', password TEXT DEFAULT '')");
            try { stmt.execute("ALTER TABLE NhanVien ADD COLUMN so_gio_lam REAL DEFAULT 0"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE NhanVien ADD COLUMN luong_gio REAL DEFAULT 0"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE NhanVien ADD COLUMN username TEXT DEFAULT ''"); } catch (Exception ignored) {}
            try { stmt.execute("ALTER TABLE NhanVien ADD COLUMN password TEXT DEFAULT ''"); } catch (Exception ignored) {}

            ResultSet rs = stmt.executeQuery("SELECT id, ho_ten, chuc_vu, ca_lam, COALESCE(so_gio_lam, 0), COALESCE(luong_gio, 0), luong, sdt FROM NhanVien ORDER BY id DESC");
            while (rs.next()) {
                double hrs = rs.getDouble(5);
                double rate = rs.getDouble(6);
                double totalSal = rs.getDouble(7);
                if (hrs > 0 && rate > 0) totalSal = hrs * rate;

                list.add(new Object[]{
                    rs.getInt(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getString(4),
                    String.format("%.1f h", hrs),
                    String.format("%,.0f", rate),
                    String.format("%,.0f VND", totalSal),
                    rs.getString(8)
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static List<Object[]> getStaffKPIRecommendations() {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            ensureKpiSchema(conn);
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT id, ho_ten, COALESCE(so_gio_lam, 0) AS so_gio_lam, " +
                         "COALESCE(luong_gio, 0) AS luong_gio, chuc_vu FROM NhanVien ORDER BY ho_ten")) {
                while (rs.next()) {
                    String name = rs.getString("ho_ten");
                    double hours = rs.getDouble("so_gio_lam");

                    double revenue = 0;
                    int customers = 0;
                    try (PreparedStatement psRevenue = conn.prepareStatement(
                            "SELECT COALESCE(SUM(tong_tien), 0) FROM HoaDon WHERE nhan_vien_ban LIKE ?")) {
                        psRevenue.setString(1, "%" + name + "%");
                        try (ResultSet rr = psRevenue.executeQuery()) {
                            if (rr.next()) revenue = rr.getDouble(1);
                        }
                    }
                    try (PreparedStatement psCustomers = conn.prepareStatement(
                            "SELECT COUNT(*) FROM users WHERE UPPER(role) = 'CUSTOMER' AND LOWER(COALESCE(created_by, '')) LIKE LOWER(?)")) {
                        psCustomers.setString(1, "%" + name + "%");
                        try (ResultSet rc = psCustomers.executeQuery()) {
                            if (rc.next()) customers = rc.getInt(1);
                        }
                    }
                    double revenueScore = Math.min(50, revenue / 1000000.0);
                    double customerScore = Math.min(30, customers * 5);
                    double attendanceScore = Math.min(20, hours / 176.0 * 20);
                    double kpi = revenueScore + customerScore + attendanceScore;
                    kpi = Math.round(kpi * 10.0) / 10.0;

                    String recommendation;
                    if (kpi >= 85) recommendation = "GOLD - DE XUAT KHEN THUONG";
                    else if (kpi >= 70) recommendation = "DE XUAT KHEN THUONG";
                    else if (kpi >= 50) recommendation = "TIEP TUC THEO DOI";
                    else recommendation = "CAN CO VAN / DAO TAO";

                    list.add(new Object[]{
                        rs.getInt("id"), name, String.format("%,.0f VND", revenue),
                        customers, String.format("%.1f h", hours), kpi,
                        recommendation, rs.getString("chuc_vu")
                    });
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        list.sort((a, b) -> Double.compare((double) b[5], (double) a[5]));
        return list;
    }

    private static void ensureKpiSchema(Connection conn) throws SQLException {
        ensureUsersAndOrdersSchema(conn);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS NhanVien (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "ho_ten TEXT NOT NULL, chuc_vu TEXT NOT NULL, ca_lam TEXT NOT NULL, luong REAL NOT NULL, " +
                         "sdt TEXT NOT NULL, so_gio_lam REAL DEFAULT 0, luong_gio REAL DEFAULT 0, " +
                         "username TEXT DEFAULT '', password TEXT DEFAULT '')");
            stmt.execute("CREATE TABLE IF NOT EXISTS HoaDon (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "khach_hang TEXT NOT NULL, nhan_vien_ban TEXT NOT NULL, ca_lam TEXT NOT NULL, " +
                         "ngay_tao TEXT NOT NULL, dot_khuyen_mai TEXT DEFAULT 'None', tong_tien REAL NOT NULL, " +
                         "chi_tiet TEXT NOT NULL)");
        }
        ensureColumn(conn, "NhanVien", "so_gio_lam", "REAL DEFAULT 0");
        ensureColumn(conn, "NhanVien", "luong_gio", "REAL DEFAULT 0");
    }

    public static boolean addEmployeeWithAccount(String name, String role, String shift, double hours, double hourlyRate, String phone, String username, String password) {
        double totalSalary = hours * hourlyRate;
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            try (Statement st = conn.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS NhanVien (id INTEGER PRIMARY KEY AUTOINCREMENT, ho_ten TEXT NOT NULL, chuc_vu TEXT NOT NULL, ca_lam TEXT NOT NULL, luong REAL NOT NULL, sdt TEXT NOT NULL, so_gio_lam REAL DEFAULT 0, luong_gio REAL DEFAULT 0, username TEXT DEFAULT '', password TEXT DEFAULT '')");
                try { st.execute("ALTER TABLE NhanVien ADD COLUMN so_gio_lam REAL DEFAULT 0"); } catch (Exception ignored) {}
                try { st.execute("ALTER TABLE NhanVien ADD COLUMN luong_gio REAL DEFAULT 0"); } catch (Exception ignored) {}
                try { st.execute("ALTER TABLE NhanVien ADD COLUMN username TEXT DEFAULT ''"); } catch (Exception ignored) {}
                try { st.execute("ALTER TABLE NhanVien ADD COLUMN password TEXT DEFAULT ''"); } catch (Exception ignored) {}
                st.execute("CREATE TABLE IF NOT EXISTS users (username TEXT PRIMARY KEY, password TEXT, role TEXT, full_name TEXT, phone TEXT)");
                try { st.execute("ALTER TABLE users ADD COLUMN phone TEXT"); } catch (Exception ignored) {}
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO NhanVien (ho_ten, chuc_vu, ca_lam, luong, sdt, so_gio_lam, luong_gio, username, password) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, name);
                ps.setString(2, role);
                ps.setString(3, shift);
                ps.setDouble(4, totalSalary);
                ps.setString(5, phone);
                ps.setDouble(6, hours);
                ps.setDouble(7, hourlyRate);
                ps.setString(8, username);
                ps.setString(9, password);
                ps.executeUpdate();
            }

            if (username != null && !username.trim().isEmpty() && password != null && !password.trim().isEmpty()) {
                String sysRole = "STAFF_MGR";
                if (role.toUpperCase().contains("ADMIN") || role.toUpperCase().contains("MANAGER")) sysRole = "ADMIN";
                else if (role.toUpperCase().contains("WAREHOUSE")) sysRole = "WAREHOUSE";

                try (PreparedStatement psUser = conn.prepareStatement(
                        "INSERT INTO users (username, password, role, full_name, phone) VALUES (?, ?, ?, ?, ?) " +
                        "ON CONFLICT(username) DO UPDATE SET password=excluded.password, role=excluded.role, " +
                        "full_name=excluded.full_name, phone=excluded.phone")) {
                    psUser.setString(1, username.trim());
                    psUser.setString(2, password.trim());
                    psUser.setString(3, sysRole);
                    psUser.setString(4, name.trim());
                    psUser.setString(5, phone.trim());
                    psUser.executeUpdate();
                }
            }
            return true;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error adding staff: " + e.getMessage());
            return false;
        }
    }

    public static boolean updateEmployeeWithAccount(int id, String name, String role, String shift, double hours, double hourlyRate, String phone, String oldUsername, String newUsername, String password) {
        double totalSalary = hours * hourlyRate;
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE NhanVien SET ho_ten=?, chuc_vu=?, ca_lam=?, so_gio_lam=?, luong_gio=?, luong=?, sdt=?, username=?, password=? WHERE id=?")) {
                ps.setString(1, name);
                ps.setString(2, role);
                ps.setString(3, shift);
                ps.setDouble(4, hours);
                ps.setDouble(5, hourlyRate);
                ps.setDouble(6, totalSalary);
                ps.setString(7, phone);
                ps.setString(8, newUsername);
                ps.setString(9, password);
                ps.setInt(10, id);
                ps.executeUpdate();
            }

            if (oldUsername != null && !oldUsername.trim().isEmpty()
                    && !oldUsername.trim().equalsIgnoreCase(newUsername.trim())
                    && !"admin".equalsIgnoreCase(oldUsername)
                    && !"sales".equalsIgnoreCase(oldUsername)
                    && !"warehouse".equalsIgnoreCase(oldUsername)) {
                try (PreparedStatement psDel = conn.prepareStatement("DELETE FROM users WHERE username=?")) {
                    psDel.setString(1, oldUsername.trim());
                    psDel.executeUpdate();
                }
            }

            if (newUsername != null && !newUsername.trim().isEmpty() && password != null && !password.trim().isEmpty()) {
                String sysRole = "STAFF_MGR";
                if (role.toUpperCase().contains("ADMIN") || role.toUpperCase().contains("MANAGER")) sysRole = "ADMIN";
                else if (role.toUpperCase().contains("WAREHOUSE")) sysRole = "WAREHOUSE";

                try (PreparedStatement psUser = conn.prepareStatement(
                        "INSERT INTO users (username, password, role, full_name, phone) VALUES (?, ?, ?, ?, ?) " +
                        "ON CONFLICT(username) DO UPDATE SET password=excluded.password, role=excluded.role, " +
                        "full_name=excluded.full_name, phone=excluded.phone")) {
                    psUser.setString(1, newUsername.trim());
                    psUser.setString(2, password.trim());
                    psUser.setString(3, sysRole);
                    psUser.setString(4, name.trim());
                    psUser.setString(5, phone.trim());
                    psUser.executeUpdate();
                }
            }
            return true;
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error updating staff: " + e.getMessage());
            return false;
        }
    }

    public static void addEmployee(String name, String role, String shift, double salary, String phone) {
        addEmployeeWithAccount(name, role, shift, 1, salary, phone, "", "");
    }

    public static void deleteEmployee(int id) {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            String uName = null;
            try (PreparedStatement psFind = conn.prepareStatement("SELECT username FROM NhanVien WHERE id = ?")) {
                psFind.setInt(1, id);
                ResultSet rs = psFind.executeQuery();
                if (rs.next()) uName = rs.getString(1);
            }
            try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM NhanVien WHERE id = ?")) {
                pstmt.setInt(1, id);
                pstmt.executeUpdate();
            }
            if (uName != null && !uName.trim().isEmpty()
                    && !"admin".equalsIgnoreCase(uName)
                    && !"sales".equalsIgnoreCase(uName)
                    && !"warehouse".equalsIgnoreCase(uName)) {
                try (PreparedStatement psDelUser = conn.prepareStatement("DELETE FROM users WHERE username = ?")) {
                    psDelUser.setString(1, uName.trim());
                    psDelUser.executeUpdate();
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // --- VOUCHER / PROMO CODE METHODS ---
    public static List<Object[]> getAllVouchers() {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS Vouchers (code TEXT PRIMARY KEY, discount_type TEXT NOT NULL, discount_value REAL NOT NULL, min_order REAL DEFAULT 0, usage_limit INTEGER DEFAULT 100, description TEXT DEFAULT '')");
            ResultSet rs = st.executeQuery("SELECT code, discount_type, discount_value, min_order, usage_limit, description FROM Vouchers ORDER BY code ASC");
            while (rs.next()) {
                String type = rs.getString("discount_type");
                double val = rs.getDouble("discount_value");
                String valDisplay = "PERCENT".equalsIgnoreCase(type) ? String.format("%.0f%%", val) : String.format("%,.0f VND", val);
                list.add(new Object[]{
                    rs.getString("code"),
                    "PERCENT".equalsIgnoreCase(type) ? "Percentage (%)" : "Fixed Amount (VND)",
                    valDisplay,
                    String.format("%,.0f VND", rs.getDouble("min_order")),
                    rs.getInt("usage_limit"),
                    rs.getString("description")
                });
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public static boolean addOrUpdateVoucher(String code, String type, double value, double minOrder, int limit, String desc) {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            try (Statement st = conn.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS Vouchers (code TEXT PRIMARY KEY, discount_type TEXT NOT NULL, discount_value REAL NOT NULL, min_order REAL DEFAULT 0, usage_limit INTEGER DEFAULT 100, description TEXT DEFAULT '')");
            }
            try (PreparedStatement ps = conn.prepareStatement("INSERT OR REPLACE INTO Vouchers (code, discount_type, discount_value, min_order, usage_limit, description) VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, code.trim().toUpperCase());
                ps.setString(2, type);
                ps.setDouble(3, value);
                ps.setDouble(4, minOrder);
                ps.setInt(5, limit);
                ps.setString(6, desc);
                ps.executeUpdate();
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static void deleteVoucher(String code) {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Vouchers WHERE UPPER(code) = ?")) {
            ps.setString(1, code.trim().toUpperCase());
            ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static double calculateVoucherDiscount(String code, double orderSubtotal, String[] outMessage) {
        if (code == null || code.trim().isEmpty()) {
            outMessage[0] = "Please enter a promo code!";
            return -1;
        }
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            try (Statement st = conn.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS Vouchers (code TEXT PRIMARY KEY, discount_type TEXT NOT NULL, discount_value REAL NOT NULL, min_order REAL DEFAULT 0, usage_limit INTEGER DEFAULT 100, description TEXT DEFAULT '')");
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT discount_type, discount_value, min_order, usage_limit, description FROM Vouchers WHERE UPPER(code) = ?")) {
                ps.setString(1, code.trim().toUpperCase());
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) {
                    outMessage[0] = "Invalid promo code!";
                    return -1;
                }
                int limit = rs.getInt("usage_limit");
                if (limit <= 0) {
                    outMessage[0] = "This promo code has expired / out of uses!";
                    return -1;
                }
                double minOrder = rs.getDouble("min_order");
                if (orderSubtotal < minOrder) {
                    outMessage[0] = String.format("Minimum order of %,.0f VND required!", minOrder);
                    return -1;
                }
                String type = rs.getString("discount_type");
                double val = rs.getDouble("discount_value");
                double discount = "PERCENT".equalsIgnoreCase(type) ? (orderSubtotal * val / 100.0) : val;
                if (discount > orderSubtotal) discount = orderSubtotal;
                outMessage[0] = String.format("Applied %s (-%,.0f VND)", code.trim().toUpperCase(), discount);
                return discount;
            }
        } catch (Exception e) {
            outMessage[0] = "Error checking promo code!";
            return -1;
        }
    }

    public static void consumeVoucherUsage(String code) {
        if (code == null || code.trim().isEmpty()) return;
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement("UPDATE Vouchers SET usage_limit = MAX(0, usage_limit - 1) WHERE UPPER(code) = ?")) {
            ps.setString(1, code.trim().toUpperCase());
            ps.executeUpdate();
        } catch (Exception ignored) {}
    }

    public static String[] login(String username, String password) {
        String sql = "SELECT username, ho_ten, vai_tro FROM TaiKhoan WHERE username = ? AND password = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return new String[]{rs.getString("username"), rs.getString("ho_ten"), rs.getString("vai_tro")};
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public static List<Object[]> getProducts(String mainCat, String subCat, String keyword, boolean onlyVisible) {
        List<Object[]> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM SanPham WHERE 1=1 ");
        if (onlyVisible) sql.append("AND hien_thi = 1 ");
        if ("FLASH PROMOTIONS".equals(mainCat)) {
            sql.append("AND dot_khuyen_mai != 'None' ");
        } else if (subCat != null && !subCat.isEmpty()) {
            sql.append("AND danh_muc_con = ? ");
        } else if (mainCat != null && !"ALL".equals(mainCat)) {
            sql.append("AND danh_muc_lon = ? ");
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND ten LIKE ? ");
        }

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (!"FLASH PROMOTIONS".equals(mainCat) && subCat != null && !subCat.isEmpty()) {
                pstmt.setString(idx++, subCat);
            } else if (!"FLASH PROMOTIONS".equals(mainCat) && mainCat != null && !"ALL".equals(mainCat)) {
                pstmt.setString(idx++, mainCat);
            }
            if (keyword != null && !keyword.trim().isEmpty()) {
                pstmt.setString(idx++, "%" + keyword.trim() + "%");
            }
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                    rs.getInt("id"), rs.getString("danh_muc_lon"), rs.getString("danh_muc_con"),
                    rs.getString("ten"), rs.getDouble("gia"), rs.getInt("ton_kho"),
                    rs.getInt("muc_bao_dong"), rs.getString("dot_khuyen_mai"),
                    rs.getInt("hien_thi") == 1 ? "Visible" : "Hidden",
                    rs.getString("hinh_anh")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static void addProduct(String mainCat, String subCat, String name, double price, int stock, int alertLevel, String promo, boolean visible, String img) {
        if (isProductNameExists(name, -1)) {
            JOptionPane.showMessageDialog(null, "Product \"" + name + "\" already exists and cannot be added again!", "Duplicate Product", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String sql = "INSERT INTO SanPham (danh_muc_lon, danh_muc_con, ten, gia, ton_kho, muc_bao_dong, dot_khuyen_mai, hien_thi, hinh_anh) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            pstmt.setString(1, mainCat); pstmt.setString(2, subCat); pstmt.setString(3, name);
            pstmt.setDouble(4, price); pstmt.setInt(5, stock); pstmt.setInt(6, alertLevel);
            pstmt.setString(7, promo); pstmt.setInt(8, visible ? 1 : 0); pstmt.setString(9, img);
            pstmt.executeUpdate();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                if (rs.next()) reconcileProductBatches(conn, rs.getInt(1), name, stock);
            }
            conn.commit();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static void updateProduct(int id, String name, double price, int stock, int alertLevel, String promo, boolean visible, String img) {
        if (isProductNameExists(name, id)) {
            JOptionPane.showMessageDialog(null, "Product \"" + name + "\" already exists!", "Duplicate Product", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String sql = "UPDATE SanPham SET ten = ?, gia = ?, ton_kho = ?, muc_bao_dong = ?, dot_khuyen_mai = ?, hien_thi = ?, hinh_anh = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            pstmt.setString(1, name); pstmt.setDouble(2, price); pstmt.setInt(3, stock);
            pstmt.setInt(4, alertLevel); pstmt.setString(5, promo); pstmt.setInt(6, visible ? 1 : 0);
            pstmt.setString(7, img); pstmt.setInt(8, id);
            pstmt.executeUpdate();
            reconcileProductBatches(conn, id, name, stock);
            conn.commit();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static boolean updateProductStock(int id, int stock, int alertLevel) {
        if (stock < 0 || alertLevel < 0) return false;
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.setAutoCommit(false);
            String name;
            try (PreparedStatement ps = conn.prepareStatement("SELECT ten FROM SanPham WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    name = rs.getString(1);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE SanPham SET ton_kho = ?, muc_bao_dong = ? WHERE id = ?")) {
                ps.setInt(1, stock);
                ps.setInt(2, alertLevel);
                ps.setInt(3, id);
                ps.executeUpdate();
            }
            reconcileProductBatches(conn, id, name, stock);
            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean updateBatchRemaining(int batchId, int newRemaining, String supplier, String expiryDate) {
        if (newRemaining < 0) return false;
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.setAutoCommit(false);
            int productId;
            int oldRemaining;
            int imported;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT san_pham_id, so_luong_con, so_luong_nhap FROM LoNhapKho WHERE id = ?")) {
                ps.setInt(1, batchId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    productId = rs.getInt(1);
                    oldRemaining = rs.getInt(2);
                    imported = rs.getInt(3);
                }
            }
            if (newRemaining > imported) {
                conn.rollback();
                return false;
            }
            int difference = newRemaining - oldRemaining;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE SanPham SET ton_kho = ton_kho + ? WHERE id = ? AND ton_kho + ? >= 0")) {
                ps.setInt(1, difference);
                ps.setInt(2, productId);
                ps.setInt(3, difference);
                if (ps.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE LoNhapKho SET so_luong_con = ?, ncc = ?, han_su_dung = ? WHERE id = ?")) {
                ps.setInt(1, newRemaining);
                ps.setString(2, supplier);
                ps.setString(3, expiryDate);
                ps.setInt(4, batchId);
                ps.executeUpdate();
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static void deleteProduct(int id) {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement("DELETE FROM SanPham WHERE id = ?")) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null,
                    "Cannot delete this product while inventory batches or damage records reference it.\n" + e.getMessage(),
                    "Product Is In Use", JOptionPane.WARNING_MESSAGE);
        }
    }

    public static List<Object[]> getPromoReport() {
        return getPromoReport(null);
    }

    public static List<Object[]> getPromoReport(String year) {
        List<Object[]> list = new ArrayList<>();
        String yearCondition = "";
        if (year != null && !year.trim().isEmpty() && !"ALL".equalsIgnoreCase(year.trim())) {
            yearCondition = "WHERE (CASE WHEN ngay_tao LIKE '__/__/____%' THEN substr(ngay_tao, 7, 4) " +
                            "WHEN ngay_tao LIKE '____-__-__%' THEN substr(ngay_tao, 1, 4) " +
                            "ELSE '2026' END) = '" + year.trim() + "' ";
        }
        String sql = "SELECT dot_khuyen_mai, COUNT(*) AS order_cnt, SUM(tong_tien) AS rev FROM HoaDon " +
                     yearCondition +
                     "GROUP BY dot_khuyen_mai ORDER BY order_cnt DESC";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Object[]{rs.getString("dot_khuyen_mai"), rs.getInt("order_cnt"), String.format("%,.0f VND", rs.getDouble("rev"))});
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static List<String> getAvailableYearsForPromoReport() {
        List<String> years = new ArrayList<>();
        String sql = "SELECT DISTINCT " +
                     "CASE WHEN ngay_tao LIKE '__/__/____%' THEN substr(ngay_tao, 7, 4) " +
                     "WHEN ngay_tao LIKE '____-__-__%' THEN substr(ngay_tao, 1, 4) " +
                     "ELSE '2026' END AS nam " +
                     "FROM HoaDon ORDER BY nam DESC";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String y = rs.getString("nam");
                if (y != null && !y.trim().isEmpty() && !years.contains(y.trim())) {
                    years.add(y.trim());
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        if (years.isEmpty()) years.add("2026");
        return years;
    }

    public static List<Object[]> getSuppliers() {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM NhaCungCap")) {
            while (rs.next()) list.add(new Object[]{rs.getInt("id"), rs.getString("ten_ncc"), rs.getString("sdt"), rs.getString("dia_chi")});
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static void addSupplier(String name, String phone, String address) {
        if (isSupplierExists(name, phone, -1)) {
            JOptionPane.showMessageDialog(null, "This supplier already exists and cannot be added again!", "Duplicate Supplier", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement("INSERT INTO NhaCungCap (ten_ncc, sdt, dia_chi) VALUES (?, ?, ?)")) {
            pstmt.setString(1, name); pstmt.setString(2, phone); pstmt.setString(3, address);
            pstmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static boolean dispatchStockOutBatch(int batchId, int qtyToDispatch, String reason) {
        if (qtyToDispatch <= 0) return false;
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.setAutoCommit(false);
            int prodId = -1;
            int curRemaining = 0;

            try (PreparedStatement ps = conn.prepareStatement("SELECT san_pham_id, ten_sp, so_luong_con FROM LoNhapKho WHERE id = ?")) {
                ps.setInt(1, batchId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        prodId = rs.getInt("san_pham_id");
                        curRemaining = rs.getInt("so_luong_con");
                    }
                }
            }

            if (prodId == -1 || curRemaining < qtyToDispatch) {
                conn.rollback();
                return false;
            }

            try (PreparedStatement psUpdB = conn.prepareStatement("UPDATE LoNhapKho SET so_luong_con = so_luong_con - ? WHERE id = ?")) {
                psUpdB.setInt(1, qtyToDispatch);
                psUpdB.setInt(2, batchId);
                psUpdB.executeUpdate();
            }

            try (PreparedStatement psUpdP = conn.prepareStatement(
                    "UPDATE SanPham SET ton_kho = ton_kho - ? WHERE id = ? AND ton_kho >= ?")) {
                psUpdP.setInt(1, qtyToDispatch);
                psUpdP.setInt(2, prodId);
                psUpdP.setInt(3, qtyToDispatch);
                if (psUpdP.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static List<Object[]> getBatchesFIFO() {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM LoNhapKho ORDER BY id ASC")) {
            while (rs.next()) {
                list.add(new Object[]{rs.getInt("id"), rs.getString("ten_sp"), rs.getString("ncc"), rs.getString("ngay_nhap"), rs.getString("han_su_dung"), rs.getInt("so_luong_nhap"), rs.getInt("so_luong_con")});
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static void importBatch(int prodId, String prodName, String ncc, String hsd, int qty) {
        if (qty <= 0) return;
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.setAutoCommit(false);
            try (PreparedStatement p1 = conn.prepareStatement("INSERT INTO LoNhapKho (san_pham_id, ten_sp, ncc, ngay_nhap, han_su_dung, so_luong_nhap, so_luong_con) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                p1.setInt(1, prodId); p1.setString(2, prodName); p1.setString(3, ncc);
                p1.setString(4, now); p1.setString(5, hsd); p1.setInt(6, qty); p1.setInt(7, qty);
                p1.executeUpdate();
            }
            try (PreparedStatement p2 = conn.prepareStatement("UPDATE SanPham SET ton_kho = ton_kho + ? WHERE id = ?")) {
                p2.setInt(1, qty); p2.setInt(2, prodId);
                p2.executeUpdate();
            }
            conn.commit();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static boolean recordDamagedGoods(int prodId, String prodName, int qty, String reason) {
        if (qty <= 0) return false;
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.setAutoCommit(false);
            int stock = 0;
            try (PreparedStatement psStock = conn.prepareStatement("SELECT ton_kho FROM SanPham WHERE id = ?")) {
                psStock.setInt(1, prodId);
                try (ResultSet rs = psStock.executeQuery()) {
                    if (rs.next()) stock = rs.getInt(1);
                }
            }
            if (qty > stock) {
                conn.rollback();
                return false;
            }
            if (!deductInventoryBatches(conn, prodId, qty)) {
                conn.rollback();
                return false;
            }
            try (PreparedStatement p1 = conn.prepareStatement("INSERT INTO HangHuBe (san_pham_id, ten_sp, so_luong_hong, nguyen_nhan, trang_thai_xu_ly, ngay_ghi_nhan) VALUES (?, ?, ?, ?, 'Confirmed & Stock Deducted', ?)")) {
                p1.setInt(1, prodId); p1.setString(2, prodName); p1.setInt(3, qty); p1.setString(4, reason); p1.setString(5, now);
                p1.executeUpdate();
            }
            try (PreparedStatement p2 = conn.prepareStatement(
                    "UPDATE SanPham SET ton_kho = ton_kho - ? WHERE id = ? AND ton_kho >= ?")) {
                p2.setInt(1, qty); p2.setInt(2, prodId); p2.setInt(3, qty);
                if (p2.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
            }
            conn.commit();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static List<Object[]> getDamagedReportTop20() {
        return getDamagedReportTop20("YEAR", "2026", "11", "Q4");
    }

    public static List<Object[]> getDamagedReportTop20(String periodType, String year, String month, String quarter) {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT ten_sp, ngay_ghi_nhan, so_luong_hong, nguyen_nhan, trang_thai_xu_ly FROM HangHuBe";
        Map<String, Integer> sumMap = new LinkedHashMap<>();
        Map<String, String> reasonMap = new HashMap<>();
        Map<String, String> statusMap = new HashMap<>();

        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String name = rs.getString("ten_sp");
                String dateStr = rs.getString("ngay_ghi_nhan");
                int qty = rs.getInt("so_luong_hong");
                String reason = rs.getString("nguyen_nhan");
                String status = rs.getString("trang_thai_xu_ly");

                if (dateStr == null) continue;
                String[] parts = dateStr.split("/");
                if (parts.length != 3) continue;

                String rMonth = String.format("%02d", Integer.parseInt(parts[1].trim()));
                String rYear = parts[2].trim();
                int mInt = Integer.parseInt(rMonth);
                String rQuarter = (mInt <= 3) ? "Q1" : (mInt <= 6) ? "Q2" : (mInt <= 9) ? "Q3" : "Q4";

                boolean match = false;
                if ("YEAR".equalsIgnoreCase(periodType)) {
                    if (rYear.equals(year)) match = true;
                } else if ("MONTH".equalsIgnoreCase(periodType)) {
                    if (rYear.equals(year) && rMonth.equals(String.format("%02d", Integer.parseInt(month.trim())))) match = true;
                } else if ("QUARTER".equalsIgnoreCase(periodType)) {
                    if (rYear.equals(year) && rQuarter.equalsIgnoreCase(quarter.trim())) match = true;
                } else {
                    match = true;
                }

                if (match) {
                    sumMap.put(name, sumMap.getOrDefault(name, 0) + qty);
                    reasonMap.put(name, reason);
                    statusMap.put(name, status);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }

        var sorted = new ArrayList<>(sumMap.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        int rank = 1;
        for (Map.Entry<String, Integer> entry : sorted) {
            if (rank > 20) break;
            String pName = entry.getKey();
            list.add(new Object[]{"Rank #" + (rank++), pName, entry.getValue(), reasonMap.get(pName), statusMap.get(pName)});
        }
        return list;
    }

    public static boolean checkoutOrderFIFO(String customerDisplay, String username, String staffName, String shift, List<Object[]> cartItems, double totalAmount) {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            try (Statement st = conn.createStatement()) {
                st.execute("PRAGMA busy_timeout = 5000");
            }
            conn.setAutoCommit(false);
            StringBuilder detail = new StringBuilder();
            String appliedPromo = "None";

            for (Object[] item : cartItems) {
                int prodId = (int) item[0];
                String name = (String) item[1];
                int qtyToBuy = (int) item[2];
                detail.append(name).append(" (x").append(qtyToBuy).append("), ");

                try (PreparedStatement psPromo = conn.prepareStatement("SELECT dot_khuyen_mai FROM SanPham WHERE id = ?")) {
                    psPromo.setInt(1, prodId);
                    ResultSet rsP = psPromo.executeQuery();
                    if (rsP.next() && !"None".equals(rsP.getString(1))) appliedPromo = rsP.getString(1);
                }

                if (!deductInventoryBatches(conn, prodId, qtyToBuy)) {
                    conn.rollback();
                    JOptionPane.showMessageDialog(null, "Insufficient batch stock for '" + name + "'!");
                    return false;
                }
                try (PreparedStatement updateStock = conn.prepareStatement(
                        "UPDATE SanPham SET ton_kho = ton_kho - ? WHERE id = ? AND ton_kho >= ?")) {
                    updateStock.setInt(1, qtyToBuy); updateStock.setInt(2, prodId); updateStock.setInt(3, qtyToBuy);
                    if (updateStock.executeUpdate() == 0) {
                        conn.rollback();
                        JOptionPane.showMessageDialog(null, "Insufficient stock for '" + name + "'!");
                        return false;
                    }
                }
            }

            String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
            try (PreparedStatement insertBill = conn.prepareStatement("INSERT INTO HoaDon (khach_hang, nhan_vien_ban, ca_lam, ngay_tao, dot_khuyen_mai, tong_tien, chi_tiet) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                insertBill.setString(1, customerDisplay); insertBill.setString(2, staffName);
                insertBill.setString(3, shift); insertBill.setString(4, now);
                insertBill.setString(5, appliedPromo); insertBill.setDouble(6, totalAmount);
                insertBill.setString(7, detail.toString().replaceAll(", $", ""));
                insertBill.executeUpdate();
            }

            if (username != null && !username.trim().isEmpty()) {
                int points = Math.max(5, (int) (totalAmount / 10000));
                String cleanUser = username.trim();

                try (PreparedStatement updPts = conn.prepareStatement("UPDATE TaiKhoan SET diem_thuong = COALESCE(diem_thuong, 0) + ?, trang_thai = 'Active' WHERE username = ? OR sdt = ?")) {
                    updPts.setInt(1, points);
                    updPts.setString(2, cleanUser);
                    updPts.setString(3, cleanUser);
                    updPts.executeUpdate();
                } catch (Exception ignored) {}

                try {
                    Set<String> cols = new HashSet<>();
                    try (ResultSet rs = conn.getMetaData().getColumns(null, null, "users", null)) {
                        while (rs.next()) cols.add(rs.getString("COLUMN_NAME").toLowerCase());
                    }
                    if (!cols.isEmpty()) {
                        if (!cols.contains("points")) {
                            try (Statement stAdd = conn.createStatement()) {
                                stAdd.execute("ALTER TABLE users ADD COLUMN points INTEGER DEFAULT 0");
                                cols.add("points");
                            } catch (Exception ignored) {}
                        }
                        String ptsCol = cols.contains("points") ? "points" : (cols.contains("reward_points") ? "reward_points" : null);
                        if (ptsCol != null) {
                            String whereClause = cols.contains("phone") ? "WHERE username = ? OR phone = ?" : "WHERE username = ?";
                            try (PreparedStatement updUsers = conn.prepareStatement("UPDATE users SET " + ptsCol + " = COALESCE(" + ptsCol + ", 0) + ? " + whereClause)) {
                                updUsers.setInt(1, points);
                                updUsers.setString(2, cleanUser);
                                if (cols.contains("phone")) updUsers.setString(3, cleanUser);
                                updUsers.executeUpdate();
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }
            conn.commit();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static boolean processReturnExchange(String billCode, int prodId, String prodName, int qtyReturn,
                                                String reason, int exchangeProdId, String exchangeProdName,
                                                int exchangeQty) {
        if (billCode == null || billCode.trim().isEmpty() || qtyReturn <= 0) return false;
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.setAutoCommit(false);
            boolean invoiceExists = false;
            try (PreparedStatement psHoaDon = conn.prepareStatement("SELECT 1 FROM HoaDon WHERE id = ? LIMIT 1")) {
                String digits = billCode.replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    psHoaDon.setInt(1, Integer.parseInt(digits));
                    try (ResultSet rs = psHoaDon.executeQuery()) {
                        invoiceExists = rs.next();
                    }
                }
            }
            if (!invoiceExists) {
                try (PreparedStatement psOrder = conn.prepareStatement("SELECT 1 FROM orders WHERE order_id = ? LIMIT 1")) {
                    psOrder.setString(1, billCode);
                    try (ResultSet rs = psOrder.executeQuery()) {
                        invoiceExists = rs.next();
                    }
                } catch (SQLException ignored) {}
            }
            if (!invoiceExists) {
                conn.rollback();
                return false;
            }
            boolean isExchange = exchangeProdId > 0 && exchangeQty > 0;
            if (isExchange) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT ton_kho FROM SanPham WHERE id = ?")) {
                    ps.setInt(1, exchangeProdId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || rs.getInt(1) < exchangeQty) {
                            conn.rollback();
                            return false;
                        }
                    }
                }
            }

            try (PreparedStatement p1 = conn.prepareStatement(
                    "INSERT INTO DoiTraHang (ma_hoa_don, ten_sp, so_luong_tra, ly_do, ngay_tra, loai, san_pham_thay_the, so_luong_thay_the) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                p1.setString(1, billCode); p1.setString(2, prodName); p1.setInt(3, qtyReturn);
                p1.setString(4, reason); p1.setString(5, now);
                p1.setString(6, isExchange ? "EXCHANGE" : "RETURN");
                p1.setString(7, isExchange ? exchangeProdName : "");
                p1.setInt(8, isExchange ? exchangeQty : 0);
                p1.executeUpdate();
            }
            try (PreparedStatement p2 = conn.prepareStatement("UPDATE SanPham SET ton_kho = ton_kho + ? WHERE id = ?")) {
                p2.setInt(1, qtyReturn); p2.setInt(2, prodId);
                if (p2.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
            }
            try (PreparedStatement pReturnBatch = conn.prepareStatement(
                    "INSERT INTO LoNhapKho (san_pham_id, ten_sp, ncc, ngay_nhap, han_su_dung, so_luong_nhap, so_luong_con) " +
                    "VALUES (?, ?, 'Customer return', ?, '', ?, ?)")) {
                pReturnBatch.setInt(1, prodId);
                pReturnBatch.setString(2, prodName);
                pReturnBatch.setString(3, LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                pReturnBatch.setInt(4, qtyReturn);
                pReturnBatch.setInt(5, qtyReturn);
                pReturnBatch.executeUpdate();
            }
            if (isExchange) {
                if (!deductInventoryBatches(conn, exchangeProdId, exchangeQty)) {
                    conn.rollback();
                    return false;
                }
                try (PreparedStatement p3 = conn.prepareStatement(
                        "UPDATE SanPham SET ton_kho = ton_kho - ? WHERE id = ? AND ton_kho >= ?")) {
                    p3.setInt(1, exchangeQty); p3.setInt(2, exchangeProdId); p3.setInt(3, exchangeQty);
                    if (p3.executeUpdate() == 0) {
                        conn.rollback();
                        return false;
                    }
                }
            }
            conn.commit();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static void processReturnItem(String billCode, int prodId, String prodName, int qtyReturn, String reason) {
        processReturnExchange(billCode, prodId, prodName, qtyReturn, reason, -1, "", 0);
    }

    public static List<Object[]> getReturnHistory() {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM DoiTraHang ORDER BY id DESC")) {
            while (rs.next()) {
                String type = rs.getString("loai");
                if (type == null || type.trim().isEmpty()) type = "RETURN";
                String detail = "RETURN".equalsIgnoreCase(type)
                        ? "Refund / Restock"
                        : "Exchange -> " + rs.getString("san_pham_thay_the") + " (x" + rs.getInt("so_luong_thay_the") + ")";
                list.add(new Object[]{"RET-" + rs.getInt("id"), rs.getString("ma_hoa_don"),
                        rs.getString("ten_sp"), rs.getInt("so_luong_tra"), rs.getString("ly_do"),
                        rs.getString("ngay_tra"), type, detail});
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static List<Object[]> getOrders(String filterCustomer) {
        List<Object[]> list = new ArrayList<>();
        String sql = (filterCustomer == null || filterCustomer.isEmpty())
                ? "SELECT * FROM HoaDon ORDER BY id DESC"
                : "SELECT * FROM HoaDon WHERE khach_hang LIKE ? ORDER BY id DESC";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (filterCustomer != null && !filterCustomer.isEmpty()) pstmt.setString(1, "%" + filterCustomer + "%");
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                    "INV-" + String.format("%04d", rs.getInt("id")),
                    rs.getString("khach_hang"),
                    rs.getString("nhan_vien_ban") + " (" + rs.getString("ca_lam") + ")",
                    rs.getString("ngay_tao"),
                    rs.getString("chi_tiet"),
                    String.format("%,.0f VND", rs.getDouble("tong_tien"))
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static List<Object[]> getRevenueByShiftReport() {
        return getRevenueByShiftReport(null);
    }

    public static List<Object[]> getRevenueByShiftReport(String filterDate) {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT ca_lam, nhan_vien_ban, COUNT(*) AS order_cnt, SUM(tong_tien) AS rev FROM HoaDon ";
        if (filterDate != null && !filterDate.trim().isEmpty() && !"ALL".equalsIgnoreCase(filterDate)) {
            sql += "WHERE ngay_tao LIKE ? ";
        }
        sql += "GROUP BY ca_lam, nhan_vien_ban ORDER BY rev DESC";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filterDate != null && !filterDate.trim().isEmpty() && !"ALL".equalsIgnoreCase(filterDate)) {
                ps.setString(1, "%" + filterDate + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Object[]{
                        rs.getString("ca_lam"),
                        rs.getString("nhan_vien_ban"),
                        rs.getInt("order_cnt"),
                        String.format("%,.0f VND", rs.getDouble("rev")),
                        rs.getDouble("rev")
                    });
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static Map<String, Double> getRevenueByPeriodChart(String periodMode, String year, String month, String quarter) {
        Map<String, Double> resultMap = new LinkedHashMap<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT ngay_tao, tong_tien FROM HoaDon")) {

            while (rs.next()) {
                String dateStr = rs.getString("ngay_tao");
                double amt = rs.getDouble("tong_tien");
                if (dateStr == null || dateStr.trim().isEmpty()) continue;

                String cleanDate = dateStr.trim().split(" ")[0];
                String dYear = "", dMonth = "", dDay = "";

                if (cleanDate.contains("/")) {
                    String[] parts = cleanDate.split("/");
                    if (parts.length >= 3) {
                        dDay = String.format("%02d", Integer.parseInt(parts[0].trim()));
                        dMonth = String.format("%02d", Integer.parseInt(parts[1].trim()));
                        dYear = parts[2].trim();
                    }
                } else if (cleanDate.contains("-")) {
                    String[] parts = cleanDate.split("-");
                    if (parts.length >= 3) {
                        dYear = parts[0].trim();
                        dMonth = String.format("%02d", Integer.parseInt(parts[1].trim()));
                        dDay = String.format("%02d", Integer.parseInt(parts[2].trim()));
                    }
                }

                if (dYear.isEmpty() || !dYear.equals(year)) continue;

                int mInt = Integer.parseInt(dMonth);
                String dQuarter = (mInt <= 3) ? "Q1" : (mInt <= 6) ? "Q2" : (mInt <= 9) ? "Q3" : "Q4";

                if ("DAY".equalsIgnoreCase(periodMode)) {
                    String targetM = String.format("%02d", Integer.parseInt(month.trim()));
                    if (dMonth.equals(targetM)) {
                        String dayKey = "Day " + dDay;
                        resultMap.put(dayKey, resultMap.getOrDefault(dayKey, 0.0) + amt);
                    }
                } else if ("MONTH".equalsIgnoreCase(periodMode)) {
                    String monthKey = "Month " + dMonth;
                    resultMap.put(monthKey, resultMap.getOrDefault(monthKey, 0.0) + amt);
                } else if ("QUARTER".equalsIgnoreCase(periodMode)) {
                    String qKey = dQuarter + " (" + year + ")";
                    resultMap.put(qKey, resultMap.getOrDefault(qKey, 0.0) + amt);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }

        if ("MONTH".equalsIgnoreCase(periodMode)) {
            Map<String, Double> ordered = new LinkedHashMap<>();
            for (int m = 1; m <= 12; m++) {
                String k = String.format("Month %02d", m);
                ordered.put(k, resultMap.getOrDefault(k, 0.0));
            }
            return ordered;
        } else if ("QUARTER".equalsIgnoreCase(periodMode)) {
            Map<String, Double> ordered = new LinkedHashMap<>();
            for (int q = 1; q <= 4; q++) {
                String k = "Q" + q + " (" + year + ")";
                ordered.put(k, resultMap.getOrDefault(k, 0.0));
            }
            return ordered;
        } else if ("DAY".equalsIgnoreCase(periodMode)) {
            Map<String, Double> ordered = new LinkedHashMap<>();
            for (int d = 1; d <= 31; d++) {
                String k = String.format("Day %02d", d);
                if (resultMap.containsKey(k)) {
                    ordered.put(k, resultMap.get(k));
                }
            }
            if (ordered.isEmpty()) {
                for (int d = 1; d <= 15; d++) {
                    ordered.put(String.format("Day %02d", d), 0.0);
                }
            }
            return ordered;
        }
        return resultMap;
    }

    public static boolean createCustomerAccountByStaff(String username, String password, String fullName, String phone) {
        if (isCustomerPhoneExists(phone, null)) {
            JOptionPane.showMessageDialog(null, "Phone number " + phone + " is already registered!", "Duplicate Phone", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            java.util.Set<String> cols = new java.util.HashSet<>();
            try (ResultSet rs = conn.getMetaData().getColumns(null, null, "users", null)) {
                while (rs.next()) cols.add(rs.getString("COLUMN_NAME").toLowerCase());
            }
            try (Statement st = conn.createStatement()) {
                if (!cols.contains("created_by")) {
                    st.execute("ALTER TABLE users ADD COLUMN created_by TEXT");
                    cols.add("created_by");
                }
                if (!cols.contains("phone")) {
                    st.execute("ALTER TABLE users ADD COLUMN phone TEXT");
                    cols.add("phone");
                }
                if (!cols.contains("points")) {
                    st.execute("ALTER TABLE users ADD COLUMN points INTEGER DEFAULT 0");
                    cols.add("points");
                }
                if (!cols.contains("status")) {
                    st.execute("ALTER TABLE users ADD COLUMN status TEXT DEFAULT 'Active'");
                    cols.add("status");
                }
                if (!cols.contains("inactive_since")) {
                    st.execute("ALTER TABLE users ADD COLUMN inactive_since TEXT DEFAULT ''");
                    cols.add("inactive_since");
                }
            } catch (Exception ignored) {}

            String nameCol = cols.contains("full_name") ? "full_name" : (cols.contains("fullname") ? "fullname" : "name");
            String ptsCol  = cols.contains("points") ? "points" : (cols.contains("reward_points") ? "reward_points" : null);

            String sql = (ptsCol != null)
                ? "INSERT INTO users(username, password, role, " + nameCol + ", phone, " + ptsCol + ", created_by, status) VALUES(?, ?, 'CUSTOMER', ?, ?, 50, ?, 'Active')"
                : "INSERT INTO users(username, password, role, " + nameCol + ", phone, created_by, status) VALUES(?, ?, 'CUSTOMER', ?, ?, ?, 'Active')";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                String autoCode = "KH" + (System.currentTimeMillis() % 1000000);
                ps.setString(1, autoCode);
                ps.setString(2, password);
                ps.setString(3, fullName);
                ps.setString(4, phone);
                ps.setString(5, username);
                ps.executeUpdate();
                return true;
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Database Error: " + ex.getMessage());
            return false;
        }
    }

    public static List<Object[]> getCustomerAccounts() {
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            java.util.Set<String> cols = new java.util.HashSet<>();
            try (ResultSet rs = conn.getMetaData().getColumns(null, null, "users", null)) {
                while (rs.next()) cols.add(rs.getString("COLUMN_NAME").toLowerCase());
            }
            if (!cols.contains("points") && !cols.contains("reward_points")) {
                try (Statement stAdd = conn.createStatement()) {
                    stAdd.execute("ALTER TABLE users ADD COLUMN points INTEGER DEFAULT 0");
                    cols.add("points");
                } catch (Exception ignored) {}
            }
            if (!cols.contains("status")) {
                try (Statement stAdd = conn.createStatement()) {
                    stAdd.execute("ALTER TABLE users ADD COLUMN status TEXT DEFAULT 'Active'");
                    cols.add("status");
                } catch (Exception ignored) {}
            }
            String nameCol = cols.contains("full_name") ? "full_name" : (cols.contains("fullname") ? "fullname" : "name");
            String ptsCol = cols.contains("points") ? "points" : (cols.contains("reward_points") ? "reward_points" : "0");

            String sql = "SELECT CASE WHEN created_by IS NOT NULL AND TRIM(created_by) <> '' THEN created_by ELSE username END, "
                       + nameCol + ", phone, password, COALESCE(" + ptsCol + ", 0), username, COALESCE(status, 'Active') FROM users WHERE UPPER(role) = 'CUSTOMER'";

            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    String displayStaffOrUser = rs.getString(1);
                    String fullName = rs.getString(2);
                    String phone = rs.getString(3);
                    String pass = rs.getString(4);
                    int pts = rs.getInt(5);
                    String uName = rs.getString(6);
                    String dbStatus = rs.getString(7);

                    int orderEarnedPts = 0;
                    try (PreparedStatement psOrd = conn.prepareStatement("SELECT COALESCE(SUM(tong_tien), 0) FROM HoaDon WHERE khach_hang LIKE ? OR khach_hang LIKE ?")) {
                        psOrd.setString(1, "%" + uName + "%");
                        psOrd.setString(2, "%" + (fullName != null ? fullName : uName) + "%");
                        ResultSet rsOrd = psOrd.executeQuery();
                        if (rsOrd.next()) {
                            orderEarnedPts = (int) (rsOrd.getDouble(1) / 10000);
                        }
                    } catch (Exception ignored) {}

                    int finalPts = Math.max(pts, orderEarnedPts);
                    String status = "Inactive".equalsIgnoreCase(dbStatus) ? "Inactive" : (finalPts > 0 ? "Active" : "Inactive");
                    list.add(new Object[]{displayStaffOrUser, fullName, phone, pass, finalPts, status});
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Error loading customer list: " + ex.getMessage());
        }
        return list;
    }

    public static void deleteCustomerAccount(String username) {
        String today = LocalDate.now().toString();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement("UPDATE TaiKhoan SET trang_thai = 'Inactive' WHERE username = ? AND vai_tro = 'CUSTOMER'")) {
            pstmt.setString(1, username);
            pstmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement st = conn.createStatement()) {
            try { st.execute("ALTER TABLE users ADD COLUMN status TEXT DEFAULT 'Active'"); } catch (Exception ignored) {}
            try { st.execute("ALTER TABLE users ADD COLUMN inactive_since TEXT DEFAULT ''"); } catch (Exception ignored) {}
            try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET status = 'Inactive', inactive_since = ? WHERE username = ? AND UPPER(role) = 'CUSTOMER'")) {
                ps.setString(1, today);
                ps.setString(2, username);
                ps.executeUpdate();
            }
        } catch (Exception ignored) {}
    }

    public static boolean deleteCustomerByPhone(String phone) {
        String today = LocalDate.now().toString();
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            try (Statement st = conn.createStatement()) {
                try { st.execute("ALTER TABLE users ADD COLUMN status TEXT DEFAULT 'Active'"); } catch (Exception ignored) {}
                try { st.execute("ALTER TABLE users ADD COLUMN inactive_since TEXT DEFAULT ''"); } catch (Exception ignored) {}
            }
            try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET status = 'Inactive', inactive_since = ? WHERE phone = ?")) {
                ps.setString(1, today);
                ps.setString(2, phone);
                int rows = ps.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(null, "Customer marked as INACTIVE since " + today + " (Soft Delete).");
                    return true;
                } else {
                    JOptionPane.showMessageDialog(null, "Error: Phone number " + phone + " not found in database.");
                    return false;
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Database Error: " + ex.getMessage());
            return false;
        }
    }

    public static void updateCustomerInfo(String oldPhone, String name, String newPhone, String password) {
        if (!oldPhone.equals(newPhone) && isCustomerPhoneExists(newPhone, oldPhone)) {
            JOptionPane.showMessageDialog(null, "Phone number " + newPhone + " is already registered!", "Duplicate Phone", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            java.util.Set<String> cols = new java.util.HashSet<>();
            try (ResultSet rs = conn.getMetaData().getColumns(null, null, "users", null)) {
                while (rs.next()) cols.add(rs.getString("COLUMN_NAME").toLowerCase());
            }
            String nameCol = cols.contains("full_name") ? "full_name" : (cols.contains("fullname") ? "fullname" : "name");

            String sql = "UPDATE users SET " + nameCol + " = ?, phone = ?, password = ? WHERE phone = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, newPhone);
                ps.setString(3, password);
                ps.setString(4, oldPhone);
                ps.executeUpdate();
            }
        } catch (Exception ex) {
            System.out.println("Error updating customer: " + ex.getMessage());
        }
    }

    public static javax.swing.ImageIcon loadSmartIcon(String path) {
        if (path == null || path.trim().isEmpty()) return new javax.swing.ImageIcon();
        try {
            java.awt.Image img = null;
            if (path.toLowerCase().startsWith("http://") || path.toLowerCase().startsWith("https://")) {
                int i = path.indexOf("https://", 8);
                if (i != -1) path = path.substring(i);
                java.net.URL url = new java.net.URI(path).toURL();
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                img = javax.imageio.ImageIO.read(conn.getInputStream());
            } else {
                img = new javax.swing.ImageIcon(path).getImage();
            }
            if (img == null || img.getWidth(null) <= 0) return new javax.swing.ImageIcon();
            java.awt.Image scaled = img.getScaledInstance(95, 95, java.awt.Image.SCALE_SMOOTH);
            return new javax.swing.ImageIcon(scaled);
        } catch (Exception e) {
            return new javax.swing.ImageIcon();
        }
    }
}
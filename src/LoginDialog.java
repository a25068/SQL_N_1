import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

public class LoginDialog extends JDialog {
    private String[] authenticatedUser = null;

    public LoginDialog(Frame parent) {
        super(parent, "Sign In to Claim Deals - Bach Hoa Xanh", true);
        setSize(450, 450);
        setLocationRelativeTo(parent);
        setUndecorated(true);
        setLayout(new BorderLayout());

        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(217, 4, 41), 0, getHeight(), new Color(180, 0, 28));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.setColor(new Color(255, 212, 0));
                g2.setStroke(new BasicStroke(3));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 24, 24);
            }
        };
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(14, 24, 20, 24));

        // Top Banner + Nút X đóng hộp thoại
        JPanel topBanner = new JPanel(new BorderLayout());
        topBanner.setOpaque(false);

        JButton btnClose = new JButton("X");
        btnClose.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnClose.setForeground(new Color(217, 4, 41));
        btnClose.setBackground(Color.WHITE);
        btnClose.setFocusPainted(false);
        btnClose.setMargin(new Insets(0, 0, 0, 0));
        btnClose.setPreferredSize(new Dimension(28, 28));
        btnClose.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClose.addActionListener(e -> dispose());

        JPanel closeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        closeWrap.setOpaque(false);
        closeWrap.add(btnClose);
        topBanner.add(closeWrap, BorderLayout.NORTH);

        JLabel lblBanner = new JLabel("<html><center>" +
                "<span style='color:#FFFFFF; font-size:14px; font-weight:bold;'>WELCOME!</span><br>" +
                "<span style='color:#FFD400; font-size:23px; font-weight:bold;'>SIGN IN</span><br>" +
                "<span style='color:#FFFFFF; font-size:14px; font-weight:bold;'>TO CLAIM EXCLUSIVE DEALS</span>" +
                "</center></html>", SwingConstants.CENTER);
        topBanner.add(lblBanner, BorderLayout.CENTER);
        root.add(topBanner, BorderLayout.NORTH);

        // Form nhập liệu cố định chiều cao ô nhập 36px để chữ không bao giờ bị cắt nửa
        JPanel formCard = new JPanel();
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBackground(Color.WHITE);
        formCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(255, 212, 0), 2, true),
                new EmptyBorder(16, 18, 18, 18)));

        JLabel lblU = new JLabel("Username / Phone Account:");
        lblU.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblU.setForeground(new Color(0, 114, 54));
        lblU.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtUser = new JTextField(18);
        txtUser.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        txtUser.setPreferredSize(new Dimension(360, 36));
        txtUser.setMaximumSize(new Dimension(2000, 36));
        txtUser.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtUser.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(180, 190, 200), 1, true),
                new EmptyBorder(4, 10, 4, 10)));

        JLabel lblP = new JLabel("Password:");
        lblP.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblP.setForeground(new Color(0, 114, 54));
        lblP.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField txtPass = new JPasswordField();
        txtPass.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        txtPass.setPreferredSize(new Dimension(360, 36));
        txtPass.setMaximumSize(new Dimension(2000, 36));
        txtPass.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtPass.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(180, 190, 200), 1, true),
                new EmptyBorder(4, 10, 4, 10)));

        formCard.add(lblU);
        formCard.add(Box.createRigidArea(new Dimension(0, 5)));
        formCard.add(txtUser);
        formCard.add(Box.createRigidArea(new Dimension(0, 14)));
        formCard.add(lblP);
        formCard.add(Box.createRigidArea(new Dimension(0, 5)));
        formCard.add(txtPass);

        JPanel centerWrap = new JPanel(new BorderLayout());
        centerWrap.setOpaque(false);
        centerWrap.setBorder(new EmptyBorder(14, 0, 14, 0));
        centerWrap.add(formCard, BorderLayout.CENTER);
        root.add(centerWrap, BorderLayout.CENTER);

        // Nút vàng SIGN IN & CLAIM DEALS
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);

        JButton btnLogin = new JButton("SIGN IN & CLAIM DEALS");
        btnLogin.setBackground(new Color(255, 193, 7));
        btnLogin.setForeground(new Color(80, 40, 0));
        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btnLogin.setFocusPainted(false);
        btnLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogin.setPreferredSize(new Dimension(390, 44));

        JLabel lblNote = new JLabel("<html><center><span style='color:#FFF3CD; font-size:11px;'>* Self-registration is disabled. Please contact <b>in-store staff</b> to receive your customer account.</span></center></html>", SwingConstants.CENTER);

        Runnable doLogin = () -> {
            String u = txtUser.getText().trim();
            String p = new String(txtPass.getPassword()).trim();
            if (u.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter both Username and Password!");
                return;
            }
            String[] res = DatabaseHelper.login(u, p);
            if (res != null) {
                authenticatedUser = res;
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid username or password!");
            }
        };

        btnLogin.addActionListener(e -> doLogin.run());
        txtPass.addActionListener(e -> doLogin.run());

        footer.add(btnLogin, BorderLayout.NORTH);
        footer.add(lblNote, BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    public String[] getAuthenticatedUser() { return authenticatedUser; }
}
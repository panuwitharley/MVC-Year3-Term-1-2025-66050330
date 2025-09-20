package app.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import app.model.User;
import app.repo.CsvDataStore;
import app.service.AuthService;


// Dialog บังคับให้เลือกวิธีล็อกอินตอนเปิดแอป
// - มี 3 แท็บ: Guest / Existing / New Account
// - เลือก Guest: เข้าแบบ guest (ห้าม pledge)
// - เลือก Existing: เลือกผู้ใช้จากรายการแล้วกด Login
// - เลือก New Account: กรอกชื่อ/รหัส → สร้างผู้ใช้ใหม่และล็อกอินทันที

public class LoginGateDialog extends JDialog {
    // เข้าถึงสถานะการล็อกอินกลางของแอป
    private final AuthService auth = AuthService.get();

    // สร้าง dialog และประกอบแท็บทั้งสาม
    public LoginGateDialog(Window owner){
        super(owner, "Login Required", ModalityType.APPLICATION_MODAL);
        setSize(420, 240);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        var tabs = new JTabbedPane();
        tabs.addTab("Guest", guestPanel());       // แท็บ Guest
        tabs.addTab("Existing", existingPanel()); // แท็บ Existing (เลือกรายชื่อ)
        tabs.addTab("New Account", newPanel());   // แท็บ New (สมัครใหม่)

        setContentPane(tabs);
    }

    // สร้างหน้า Guest: ปุ่มเดียว "Continue as Guest"
    private JPanel guestPanel(){
        JPanel p = new JPanel(new BorderLayout(8,8));
        p.add(new JLabel("Continue as guest (cannot pledge)"), BorderLayout.CENTER);

        JButton btn = new JButton("Continue as Guest");
        btn.addActionListener(e -> {
            // เซ็ตสถานะเป็น guest แล้วปิด dialog
            auth.loginGuest();
            dispose();
        });

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(btn);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    // สร้างหน้า Existing: เลือกผู้ใช้จาก ComboBox แล้วกด Login
    private JPanel existingPanel(){
        JPanel p = new JPanel(new BorderLayout(8,8));

        // ดึงรายชื่อผู้ใช้จาก CSV (ผ่าน DataStore)
        List<User> users = CsvDataStore.get().users();

        // ถ้ายังไม่มีผู้ใช้เลย ให้บอกให้ไปสมัครใหม่
        if (users.isEmpty()){
            p.add(new JLabel("No users found. Please create a new account."), BorderLayout.CENTER);
            JButton gotoNew = new JButton("Go to New Account");
            gotoNew.addActionListener(e -> SwingUtilities.getWindowAncestor(p).dispose());
            JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            south.add(gotoNew);
            p.add(south, BorderLayout.SOUTH);
            return p;
        }

        // สร้าง ComboBox รายชื่อผู้ใช้ (เลือกอัตโนมัติ index 0)
        JComboBox<User> existingUsers = new JComboBox<>(users.toArray(User[]::new));
        existingUsers.setSelectedIndex(0);
        existingUsers.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel l = new JLabel();
            // แสดงรูปแบบ: #id - name (email)
            if (value != null) l.setText("#"+value.id+" - "+value.name+" ("+value.email+")");
            if (isSelected){ l.setOpaque(true); }
            return l;
        });

        // ฟอร์มง่าย ๆ: ป้าย + ComboBox
        JPanel form = new JPanel(new GridLayout(0,2,6,6));
        form.add(new JLabel("User:"));
        form.add(existingUsers);

        // ปุ่ม Login (ตั้งเป็น default button ของ dialog)
        JButton login = new JButton("Login");
        getRootPane().setDefaultButton(login);

        login.addActionListener(e -> {
            // ถ้าไม่ได้เลือกใคร ให้เตือน
            User sel = (User) existingUsers.getSelectedItem();
            if (sel == null) {
                JOptionPane.showMessageDialog(this, "Please select a user");
                return;
            }
            try {
                // ล็อกอินด้วย userId โดยไม่ใช้รหัสผ่าน
                auth.loginByUserId(sel.id);
                dispose(); // ปิด dialog เข้าหน้าหลัก
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Login failed: " + ex.getMessage());
            }
        });

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(login);

        p.add(form, BorderLayout.CENTER);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    // สร้างหน้า New Account: กรอก Username/Password → สร้างและล็อกอิน
    private JPanel newPanel(){
        JTextField newUsername = new JTextField(16);
        JPasswordField newPassword = new JPasswordField(16);

        JPanel form = new JPanel(new GridLayout(0,2,6,6));
        form.add(new JLabel("Username:"));  form.add(newUsername);
        form.add(new JLabel("Password:"));  form.add(newPassword);

        JButton create = new JButton("Create & Login");
        create.addActionListener(e -> {
            // อ่านค่าอินพุต
            String u = newUsername.getText().trim();
            String pw = new String(newPassword.getPassword());
            // ตรวจว่าง
            if (u.isEmpty() || pw.isEmpty()){
                JOptionPane.showMessageDialog(this, "Please enter username/password");
                return;
            }
            try {
                // สมัครผู้ใช้ใหม่ + เซฟลง users.csv + ล็อกอินทันที
                var created = AuthService.get().signupAndLogin(u, pw);
                JOptionPane.showMessageDialog(this, "Created #" + created.id + " (" + created.email + ")");
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to create user: " + ex.getMessage());
            }
        });

        JPanel p = new JPanel(new BorderLayout(8,8));
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(create);
        p.add(form, BorderLayout.CENTER);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }
}
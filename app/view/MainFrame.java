package app.view;

import java.awt.BorderLayout;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import app.service.AuthService;


// หน้าต่างหลักของแอป (MainFrame)
// - เปิดมาจะบังคับให้เลือกวิธีล็อกอินผ่าน LoginGateDialog ก่อน
// - มี 2 แท็บ: Projects / Stats
// - แถบสถานะล่างซ้ายแสดงผู้ใช้ปัจจุบัน (Guest หรือ User)
// - เมนู Account แสดงเฉพาะปุ่มที่เหมาะกับสถานะ (guest=Login, user=Logout)

public class MainFrame extends JFrame {
    // บริการสถานะการล็อกอินกลางของแอป
    private final AuthService auth = AuthService.get();
    // แถบสถานะข้อความด้านล่าง
    private final JLabel status = new JLabel("Guest (not logged in)");

    // เมนูสลับแสดง/ซ่อนตามสถานะ
    private JMenuItem miLogin;
    private JMenuItem miLogout;

    // เก็บหน้า Projects เพื่ออัปเดตข้อความสะท้อนสถานะ
    private ProjectListView list;

    public MainFrame() {
        super("Crowdfund MVC - GUI (ข้อ 1, CSV)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 640);
        setLocationRelativeTo(null);

        // บังคับเลือกวิธีล็อกอินก่อนเข้าสู่หน้าหลัก (Guest / Existing / New)
        new LoginGateDialog(this).setVisible(true);

        // สร้างเมนู Account
        setJMenuBar(buildMenuBar());

        // แท็บหลัก: Projects + Stats
        var tabs = new JTabbedPane();
        // ส่ง supplier ของ status.getText() เข้าไป เพื่อให้หน้า Projects แสดงข้อความเดียวกัน
        list = new ProjectListView(this::getStatusText);
        tabs.addTab("Projects", list);
        tabs.addTab("Stats", new StatsView());

        // แถบสถานะด้านล่าง
        JPanel south = new JPanel(new BorderLayout());
        south.add(status, BorderLayout.WEST);

        // จัดวางทั้งหมด
        setLayout(new BorderLayout());
        add(tabs, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        // ซิงก์สถานะครั้งแรก (จะซ่อน/โชว์เมนูตามสถานะ)
        refreshStatus();
    }

    // สร้างเมนู Account และผูก action
    private JMenuBar buildMenuBar(){
        JMenuBar mb = new JMenuBar();
        JMenu account = new JMenu("Account");
        miLogin = new JMenuItem("Login...");
        miLogout = new JMenuItem("Logout");

        // กด Login... → เปิด LoginGateDialog ใหม่ แล้วรีเฟรชสถานะ + สะท้อนที่หน้า Projects
        miLogin.addActionListener(e -> {
            new LoginGateDialog(this).setVisible(true);
            refreshStatus();
            list.updateStatusMirror();
        });

        // กด Logout → กลับเป็น guest แล้วรีเฟรชสถานะ + สะท้อนที่หน้า Projects
        miLogout.addActionListener(e -> {
            auth.logout();
            refreshStatus();
            list.updateStatusMirror();
        });

        account.add(miLogin);
        account.add(miLogout);
        mb.add(account);
        return mb;
    }

    // รีเฟรชแถบสถานะ และสลับการมองเห็นของเมนูตามสถานะผู้ใช้
    private void refreshStatus(){
        status.setText(auth.displayStatus());
        miLogin.setVisible(auth.isGuest());     // guest เห็น Login
        miLogout.setVisible(auth.isLoggedIn()); // user เห็น Logout
    }

    // ใช้เป็น supplier ให้ ProjectListView ดึงข้อความสถานะไปแสดงขวาบน
    public String getStatusText() { return status.getText(); }
}
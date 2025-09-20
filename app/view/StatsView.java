package app.view;

import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import app.controller.PledgeController;


// หน้าสรุปสถิติ (StatsView)
// - แสดงจำนวน Pledge ที่ SUCCESS และ DENY
// - มีปุ่ม Refresh เพื่อดึงตัวเลขล่าสุดจาก DataStore

public class StatsView extends JPanel {
    // Controller สำหรับอ่านจำนวน SUCCESS/DENY
    private final PledgeController ctl = new PledgeController();

    // ป้ายแสดงผลตัวเลข
    private final JLabel success = new JLabel();
    private final JLabel deny = new JLabel();

    // สร้างหน้า: วางเลย์เอาต์, ใส่หัวข้อ, ป้ายผลลัพธ์ และปุ่ม Refresh
    public StatsView(){
        setLayout(new GridLayout(0,1,8,8));
        add(title("Statistics Summary")); // หัวข้อใหญ่
        add(success);                     // บรรทัด SUCCESS
        add(deny);                        // บรรทัด DENY

        JButton btn = new JButton("Refresh");
        btn.addActionListener(e -> refresh()); // กดเพื่ออัปเดตตัวเลขใหม่
        add(btn);

        refresh(); // โหลดค่าครั้งแรก
    }

    // ดึงข้อมูลสถิติล่าสุดจาก controller แล้วอัปเดตป้าย
    private void refresh(){
        success.setText("SUCCESS pledges: " + ctl.successCount());
        deny.setText("DENY pledges: " + ctl.denyCount());
    }

    // สร้างหัวข้อ (ตัวหนา ขนาดใหญ่ขึ้นเล็กน้อย)
    private JComponent title(String t){
        var lab = new JLabel(t);
        lab.setFont(lab.getFont().deriveFont(Font.BOLD, 18f));
        return lab;
    }
}
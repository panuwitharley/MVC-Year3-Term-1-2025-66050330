package app.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.function.Consumer;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import app.controller.PledgeController;
import app.controller.ProjectController;
import app.model.Pledge;
import app.model.Project;
import app.model.RewardTier;
import app.service.AuthService;


// หน้าต่างรายละเอียดโครงการ (Dialog)
// - แสดงข้อมูลโครงการ + Progress
// - เลือก Tier และ Amount (Amount จะตั้งเท่ากับ min ของ Tier ที่เลือกเสมอ)
// - ถ้าเป็น guest ปิดปุ่ม Pledge และเตือนให้ล็อกอินก่อน

public class ProjectDetailDialog extends JDialog {
    // Controller สำหรับอ่านโครงการและยื่นคำขอ pledge
    private final ProjectController projectCtl = new ProjectController();
    private final PledgeController pledgeCtl = new PledgeController();

    // ค่าคงที่ของ dialog
    private final String projectId;
    private final Consumer<Void> onCloseRefresh; // callback ให้หน้าหลักรีเฟรชเมื่อปิด dialog

    // สถานะโครงการปัจจุบันใน dialog
    private Project project;

    // บริการสถานะการล็อกอิน
    private final AuthService auth = AuthService.get();

    // สร้าง dialog พร้อมโหลดโครงการ และประกอบ UI
    public ProjectDetailDialog(Window owner, String projectId, Consumer<Void> onCloseRefresh){
        super(owner, "Project Detail", ModalityType.APPLICATION_MODAL);
        this.projectId = projectId; this.onCloseRefresh = onCloseRefresh;
        setSize(600, 440); setLocationRelativeTo(owner);
        project = projectCtl.findById(projectId);
        buildUI();
    }

    // คืนค่า minAmount ต่ำสุดของโครงการ (ถ้าไม่มี tier เลยให้ 1)
    private long lowestTierMin(Project p){
        return p.tiers.isEmpty() ? 1L : p.tiers.stream().mapToLong(t -> t.minAmount).min().orElse(1L);
    }

    // ตั้ง Amount = min ของ tier ที่เลือกทุกครั้ง (และอัปเดต minimum ของสปินเนอร์)
    private void setAmountToTierMin(JSpinner amountSpinner, JComboBox<RewardTier> tierBox){
        RewardTier sel = (RewardTier) tierBox.getSelectedItem();
        long min = (sel != null) ? sel.minAmount : lowestTierMin(project);
        SpinnerNumberModel m = (SpinnerNumberModel) amountSpinner.getModel();

        int minInt = (int) Math.max(1, Math.min(Integer.MAX_VALUE, min));
        m.setMinimum(minInt);
        m.setValue(minInt); // บังคับตั้งค่าเท่ากับ min ทุกครั้ง
    }

    // ประกอบหน้าตาและผูกอีเวนต์
    private void buildUI(){
        JPanel root = new JPanel(new BorderLayout(8,8));

        // ส่วนข้อมูลโครงการด้านบน
        JPanel info = new JPanel(new GridLayout(0,2,6,6));
        info.add(new JLabel("ID:"));       info.add(new JLabel(project.id));
        info.add(new JLabel("Name:"));     info.add(new JLabel(project.getName()));
        info.add(new JLabel("Category:")); info.add(new JLabel(project.getCategory()));
        info.add(new JLabel("Goal:"));     info.add(new JLabel(""+project.getGoal()));
        JLabel currentLab = new JLabel(""+project.getCurrent());
        info.add(new JLabel("Current:"));  info.add(currentLab);
        info.add(new JLabel("Deadline:")); info.add(new JLabel(""+project.getDeadline()));

        // แถบความคืบหน้า
        JProgressBar pb = new JProgressBar(0,100);
        pb.setValue((int) Math.round(project.progress()*100));
        pb.setStringPainted(true);

        // กล่องเลือก Tier
        JComboBox<RewardTier> tierBox =
                new JComboBox<>(project.tiers.toArray(RewardTier[]::new));

        // ช่อง Amount: ตั้งต้นและเด้งตาม min ของ tier ที่เลือกเสมอ
        JSpinner amount = new JSpinner(new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 50));
        setAmountToTierMin(amount, tierBox);
        tierBox.addActionListener(e -> setAmountToTierMin(amount, tierBox));

        // ป้ายผู้ใช้ปัจจุบัน (guest / user)
        JLabel userLabel = new JLabel();
        if (auth.isLoggedIn()){
            var u = auth.getCurrentUser();
            userLabel.setText("#"+u.id+" - "+u.name+" ("+u.email+")");
        } else {
            userLabel.setText("guest (not logged in)");
        }

        // ปุ่ม Pledge (guest จะถูกปิดการใช้งาน)
        JButton pledgeBtn = new JButton("Pledge");
        pledgeBtn.addActionListener(e -> {
            // ต้องล็อกอินก่อน
            if (!auth.isLoggedIn()){
                JOptionPane.showMessageDialog(this, "Please login first (Account → Login...)");
                return;
            }

            // อ่านค่า tier/amount แล้วส่งยื่นคำขอ
            RewardTier tier = (RewardTier) tierBox.getSelectedItem();
            Long amt = ((Number)amount.getValue()).longValue();
            int uid = auth.getCurrentUser().id;

            Pledge res = pledgeCtl.submit(uid, project, amt, tier);
            String msg = (res.status == Pledge.Status.SUCCESS) ? "SUCCESS!" : "DENY: " + res.denyReason;
            JOptionPane.showMessageDialog(this, msg);

            // รีเฟรชสถานะใน dialog (ยอด current / progress / รายการ tier)
            project = projectCtl.findById(projectId);
            currentLab.setText(""+project.getCurrent());
            pb.setValue((int) Math.round(project.progress()*100));
            tierBox.setModel(new DefaultComboBoxModel<>(project.tiers.toArray(RewardTier[]::new)));
            setAmountToTierMin(amount, tierBox);
        });

        // ถ้าเป็น guest ให้ปิดปุ่มไว้ (กันคลิกเผลอ)
        if (!auth.isLoggedIn()) {
            pledgeBtn.setEnabled(false);
        }

        // ฟอร์มกึ่งกลาง (User / Tier / Amount / Progress)
        JPanel form = new JPanel(new GridLayout(0,2,6,6));
        form.add(new JLabel("User:"));     form.add(userLabel);
        form.add(new JLabel("Tier:"));     form.add(tierBox);
        form.add(new JLabel("Amount:"));   form.add(amount);
        form.add(new JLabel("Progress:")); form.add(pb);

        root.add(info, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);

        // ปุ่มด้านล่างขวา: Pledge / Close
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton close = new JButton("Close");
        close.addActionListener(e -> {
            // ปิด dialog และเรียกให้หน้าหลักรีเฟรช (ถ้ามี callback)
            dispose();
            if (onCloseRefresh != null) onCloseRefresh.accept(null);
        });
        south.add(pledgeBtn); south.add(close);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
    }
}
package app.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ItemEvent;
import java.util.List;
import java.util.function.Supplier;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import app.controller.ProjectController;
import app.model.Project;


// หน้ารวมโครงการ (Projects)
// - แสดงตารางโครงการ + ค้นหา + กรองหมวดหมู่
// - คลิกหัวคอลัมน์เพื่อ sort ได้ทันที (ใช้ TableRowSorter)
// - ดับเบิลคลิกแถวเพื่อเปิดหน้ารายละเอียด (ProjectDetailDialog)
// - มีกล่องสถานะขวาบนสะท้อนข้อความจาก MainFrame

public class ProjectListView extends JPanel {
    private final ProjectController controller = new ProjectController();

    // โมเดลตาราง + ชนิดคอลัมน์ (ช่วยให้ sort ถูกประเภท)
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID","Name","Category","Goal","Current","Deadline","Progress"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Class<?> getColumnClass(int col) {
            // Goal/Current เป็น Long, Progress เป็น Integer (0–100) เพื่อ sort ตัวเลขได้
            return switch (col) {
                case 3, 4 -> Long.class;
                case 6    -> Integer.class;
                default   -> String.class;
            };
        }
    };

    // คอมโพเนนต์หลักของหน้า
    private final JTable table = new JTable(model);
    private final JTextField q = new JTextField(16);     // ค้นหาตามชื่อ
    private final JComboBox<String> cat = new JComboBox<>(); // กรองตามหมวดหมู่

    // สถานะผู้ใช้ (ดึงข้อความจาก MainFrame)
    private final Supplier<String> statusTextSupplier;
    private final JLabel statusMirror = new JLabel();

    // ใช้งานจริง: รับ supplier จาก MainFrame
    public ProjectListView(Supplier<String> statusTextSupplier) {
        this.statusTextSupplier = statusTextSupplier;
        buildUI();
    }
    // เผื่อเรียกแบบไม่ส่ง supplier
    public ProjectListView() { this(() -> ""); }

    // สร้าง UI ทั้งหน้า + ผูกอีเวนต์
    private void buildUI(){
        setLayout(new BorderLayout(8, 8));

        // แถบด้านบน: Search + Category (ซ้าย) / สถานะผู้ใช้ (ขวา)
        JPanel top = new JPanel(new BorderLayout());
        JPanel filters = new JPanel();
        filters.add(new JLabel("Search:"));
        filters.add(q);
        filters.add(new JLabel("Category:"));
        cat.setPrototypeDisplayValue("XXXXXXXXXXXX");
        for (String c : controller.categories()) cat.addItem(c); // เติม "All" + หมวดต่าง ๆ
        cat.setSelectedIndex(0);
        filters.add(cat);

        statusMirror.setText(statusTextSupplier.get());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.add(statusMirror);

        top.add(filters, BorderLayout.WEST);
        top.add(right,   BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // ตารางโครงการ + เปิด sort ด้วย TableRowSorter (คลิกหัวคอลัมน์เพื่อเรียง)
        table.setRowHeight(24);
        var sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // เรนเดอร์คอลัมน์ Progress ให้แสดงเป็น "xx%"
        table.getColumnModel().getColumn(6)
        .setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override protected void setValue(Object value) {
                if (value instanceof Number) {
                    setText(((Number) value).intValue() + "%");
                } else {
                    setText(String.valueOf(value));
                }
                setHorizontalAlignment(RIGHT);
            }
        });

        // ค้นหา: Enter หรือหยุดพิมพ์สักครู่จะ refresh อัตโนมัติ
        q.addActionListener(e -> refreshTable());
        q.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private javax.swing.Timer t = new javax.swing.Timer(250, e -> refreshTable());
            { t.setRepeats(false); }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { t.restart(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { t.restart(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { t.restart(); }
        });

        // เปลี่ยนหมวด → refresh ทันที
        cat.addItemListener(e -> { if (e.getStateChange() == ItemEvent.SELECTED) refreshTable(); });

        // ดับเบิลคลิกแถว → เปิดหน้ารายละเอียดโครงการ
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row != -1) {
                        table.setRowSelectionInterval(row, row);
                        openDetailDialog();
                    }
                }
            }
        });

        // โหลดข้อมูลเริ่มต้น
        refreshTable();
    }

    // เติมข้อมูลลงตารางตามเงื่อนไขค้นหา/กรองที่เลือก
    public void refreshTable() {
        String category = (String) cat.getSelectedItem();
        List<Project> items = controller.search(q.getText(), category, /* sortKey not used */ null);
        model.setRowCount(0);
        for (Project p : items) {
            // คำนวณ progress เป็นตัวเลข 0–100 (เก็บเป็น Integer เพื่อ sort)
            int progressPercent = (int)Math.round(p.progress() * 100.0);
            model.addRow(new Object[]{
                p.id, p.getName(), p.getCategory(),
                p.getGoal(), p.getCurrent(),
                p.getDeadline().toString(),
                progressPercent
            });
        }
    }

    // อัปเดตข้อความสถานะมุมขวาบน (เรียกหลัง login/logout)
    public void updateStatusMirror() { statusMirror.setText(statusTextSupplier.get()); }

    // เปิด dialog รายละเอียดโปรเจกต์ตามแถวที่เลือก
    private void openDetailDialog() {
        int r = table.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Select a project");
            return;
        }
        String id = String.valueOf(model.getValueAt(r, 0));
        new ProjectDetailDialog(
            SwingUtilities.getWindowAncestor(this),
            id,
            v -> refreshTable() // ปิดแล้วรีเฟรชตาราง
        ).setVisible(true);
    }
}
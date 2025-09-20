package app.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// โมเดลข้อมูล "โครงการ" (Project)
// - เก็บข้อมูลหลักของโครงการสำหรับแสดงผล/คำนวณ/บันทึก CSV
// - มีรายการระดับรางวัล (tiers) ติดอยู่ในแต่ละโครงการ

public class Project {
    public final String id;           // รหัสโครงการ (อ่านอย่างเดียว)
    private String name;              // ชื่อโครงการ
    private String category;          // หมวดหมู่
    private long goal;                // เป้าหมายยอดระดมทุน
    private long current;             // ยอดที่ระดมได้ปัจจุบัน
    private LocalDate deadline;       // วันสิ้นสุดการระดมทุน
    public final List<RewardTier> tiers = new ArrayList<>(); // ระดับรางวัลของโครงการ

    // สร้างอ็อบเจ็กต์โครงการหนึ่งรายการ
    // param id        รหัสโครงการ
    // param name      ชื่อโครงการ
    // param category  หมวดหมู่
    // param goal      เป้าหมายยอดระดม
    // param current   ยอดปัจจุบัน (อาจถูก recompute จาก pledges)
    // param deadline  วันสิ้นสุดการระดมทุน
    public Project(String id, String name, String category, long goal, long current, LocalDate deadline) {
        this.id = id; this.name = name; this.category = category;
        this.goal = goal; this.current = current; this.deadline = deadline;
    }

    // getter สำหรับอ่านข้อมูลหลักของโครงการ
    public String getName() { return name; }
    public String getCategory() { return category; }
    public long getGoal() { return goal; }
    public long getCurrent() { return current; }
    public LocalDate getDeadline() { return deadline; }

    // setter เฉพาะ current (อัปเดตเมื่อมี SUCCESS pledge หรือรีคอมพิวท์จากไฟล์)
    public void setCurrent(long current) { this.current = current; }

    // คำนวณความคืบหน้าเป็นสัดส่วน 0.0–1.0 (ป้องกันหารศูนย์และไม่เกิน 1.0)
    public double progress() { return Math.min(1.0, goal == 0 ? 0 : (double) current / goal); }

    // โครงการหมดอายุหรือยัง (deadline ก่อนวันที่ปัจจุบัน = หมดอายุ)
    public boolean isExpired() { return deadline.isBefore(LocalDate.now()); }
}
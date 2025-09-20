package app.model;

import java.time.LocalDateTime;

// โมเดลข้อมูล "การสนับสนุน" (Pledge)
// - แทนธุรกรรมการสนับสนุนโครงการหนึ่งครั้งโดยผู้ใช้หนึ่งคน
// - ใช้บันทึกใน CSV และคำนวณสถิติ/ยอดรวมของโครงการ

public class Pledge {

    // สถานะผลลัพธ์ของการยื่นสนับสนุน
    // SUCCESS = ผ่านกติกาและถูกนับรวมยอด
    // DENY    = ไม่ผ่านกติกา (มีเหตุผลกำกับ)
    public enum Status { SUCCESS, DENY }

    // ข้อมูลหลักของรายการสนับสนุน (immutable/อ่านอย่างเดียว)
    public final int userId;                // ไอดีผู้ใช้ที่สนับสนุน
    public final String projectId;          // ไอดีโครงการที่ถูกสนับสนุน
    public final LocalDateTime ts;          // เวลาในการยื่น (timestamp)
    public final Long amount;               // จำนวนเงินที่สนับสนุน
    public final String rewardTitleOrEmpty; // ชื่อระดับรางวัลที่เลือก หรือ "" ถ้าไม่เลือก
    public final Status status;             // ผลลัพธ์ SUCCESS/DENY
    public final String denyReason;         // เหตุผลเมื่อ DENY (ว่างได้ถ้า SUCCESS)

    // สร้างอ็อบเจ็กต์ Pledge หนึ่งรายการ
    // param userId               ผู้ใช้ที่สนับสนุน
    // param projectId            โครงการที่ถูกสนับสนุน
    // param ts                   เวลาในการยื่น
    // param amount               จำนวนเงิน
    // param rewardTitleOrEmpty   ชื่อ tier ที่เลือก (หรือ "" ถ้าไม่เลือก)
    // param status               ผลลัพธ์ของการยื่น
    // param denyReason           เหตุผลเมื่อถูกปฏิเสธ (เว้นว่างได้เมื่อ SUCCESS)
    public Pledge(int userId, String projectId, LocalDateTime ts, Long amount,
                  String rewardTitleOrEmpty, Status status, String denyReason) {
        this.userId = userId; this.projectId = projectId; this.ts = ts;
        this.amount = amount; this.rewardTitleOrEmpty = rewardTitleOrEmpty;
        this.status = status; this.denyReason = denyReason;
    }
}
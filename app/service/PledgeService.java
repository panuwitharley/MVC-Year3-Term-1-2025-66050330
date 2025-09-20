package app.service;

import java.time.LocalDateTime;

import app.model.Pledge;
import app.model.Project;
import app.model.RewardTier;
import app.repo.CsvDataStore;
import app.repo.DataStore;


// Service จัดการ business logic ของการ "pledge"
// - ตรวจเงื่อนไขต่าง ๆ (deadline, amount, quota)
// - สร้างผลลัพธ์ SUCCESS/DENY แล้วส่งให้ DataStore บันทึก

public class PledgeService {
    // อ้างถึง DataStore กลาง (CSV)
    private final DataStore db = CsvDataStore.get();

    // ยื่นขอสนับสนุนโครงการ
    //
    // param userId     ผู้ใช้ที่ยื่นสนับสนุน
    // param project    โครงการ (ต้องไม่หมดอายุ)
    // param amount     จำนวนเงิน (ต้อง > 0)
    // param tierOrNull ระดับรางวัล (อาจเป็น null = ไม่เลือกระดับ)
    // return           Pledge ที่มีผลลัพธ์ SUCCESS หรือ DENY (มีเหตุผลประกอบเมื่อ DENY)
    public Pledge submit(int userId, Project project, Long amount, RewardTier tierOrNull) {
        // 1) หมดอายุแล้วห้ามสนับสนุน
        if (project.isExpired()) return deny(userId, project, amount, tierOrNull, "Deadline passed");

        // 2) จำนวนเงินต้องถูกต้อง
        if (amount == null || amount <= 0) return deny(userId, project, amount, tierOrNull, "Amount invalid");

        // 3) ถ้าเลือก tier ต้องตรวจขั้นต่ำและโควตา
        if (tierOrNull != null) {
            if (amount < tierOrNull.minAmount) return deny(userId, project, amount, tierOrNull, "Amount < min for tier");
            if (tierOrNull.quota <= 0)       return deny(userId, project, amount, tierOrNull, "Tier quota exhausted");
        }

        // ผ่านทุกเงื่อนไข → SUCCESS
        String title = (tierOrNull == null) ? "" : tierOrNull.title;
        var ok = new Pledge(userId, project.id, LocalDateTime.now(), amount, title, Pledge.Status.SUCCESS, "");
        db.addPledge(ok); // บันทึก + อัปเดต current/quota
        return ok;
    }

    // สร้างรายการ DENY พร้อมเหตุผล และบันทึกลง DataStore
    private Pledge deny(int userId, Project p, Long amount, RewardTier t, String reason){
        String title = (t == null) ? "" : t.title;
        long amt = (amount == null) ? 0 : amount;
        var d = new Pledge(userId, p.id, LocalDateTime.now(), amt, title, Pledge.Status.DENY, reason);
        db.addPledge(d);
        return d;
    }

    // จำนวนรายการ SUCCESS ทั้งหมด (ใช้หน้า Stats)
    public long countSuccess(){ return db.countSuccess(); }

    // จำนวนรายการ DENY ทั้งหมด (ใช้หน้า Stats)
    public long countDeny(){ return db.countDeny(); }
}
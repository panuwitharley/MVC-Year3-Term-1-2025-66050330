package app.controller;

import app.model.Pledge;
import app.model.Project;
import app.model.RewardTier;
import app.service.PledgeService;


// Controller สำหรับจัดการ flow ของ การ pledge
// - เป็นตัวกลางระหว่าง View กับ Service
// - ไม่เก็บ business logic เอง (ให้ {@link PledgeService})

public class PledgeController {

    // Service business logic เช่น ตรวจ deadline, min amount, quota, บันทึก csv
    private final PledgeService service = new PledgeService();


    // ยื่นคำขอสนับสนุนโครงการหนึ่งครั้ง

    // param userId      ไอดีผู้ใช้ที่ยื่นสนับสนุน
    // param p           โครงการที่ต้องการสนับสนุน (ต้องไม่เป็น null)
    // param amount      จำนวนเงินที่สนับสนุน
    // param tierOrNull  ระดับรางวัลที่เลือก (null ได้ = ไม่เลือกระดับรางวัล)
    // return            ผลลัพธ์ของการยื่น (SUCCESS หรือ DENY พร้อมเหตุผล)
    
    // โค้ดนี้ส่งต่อไปยัง Service ตรง ๆ เพื่อให้ controller บางและ test ได้ง่าย
    
    public Pledge submit(int userId, Project p, Long amount, RewardTier tierOrNull) {
        return service.submit(userId, p, amount, tierOrNull);
    }


    // นับจำนวนการสนับสนุนที่สำเร็จทั้งหมด (อ่านจาก data store)

    public long successCount() {
        return service.countSuccess();
    }


    // นับจำนวนการสนับสนุนที่ถูกปฏิเสธทั้งหมด (อ่านจาก data store)

    public long denyCount() {
        return service.countDeny();
    }
}
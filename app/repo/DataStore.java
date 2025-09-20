package app.repo;

import java.util.List;
import java.util.Map;

import app.model.Pledge;
import app.model.Project;
import app.model.RewardTier;
import app.model.User;


// สัญญา (Interface) สำหรับแหล่งเก็บข้อมูล (DataStore)
// - กำหนดเมธอดที่ต้องมีทั้งสำหรับอ่าน/เขียนข้อมูลหลัก
// - ใช้ให้ Controller/Service ทำงานโดยไม่ผูกกับวิธีเก็บจริง (CSV/DB/ฯลฯ)

public interface DataStore {

    // เข้าถึงชุดข้อมูลหลักที่อยู่ในหน่วยความจำ
    Map<String, Project> projects(); // โครงการทั้งหมด (key = projectId)
    List<User> users();              // ผู้ใช้ทั้งหมด
    List<Pledge> pledges();          // รายการสนับสนุนทั้งหมด

    // เพิ่มรายการ Pledge ใหม่และอัปเดตสถานะที่เกี่ยวข้อง (เช่น quota/yield)
    void addPledge(Pledge pledge);

    // ค้นหา/อ้างอิงข้อมูลเฉพาะ
    Project findProject(String id);  // หาโครงการตาม id (ไม่พบอาจคืน null)

    // หา Tier ตาม projectId + title (title อาจว่าง/ null ได้ → ให้คืน null)
    RewardTier findTierByProjectAndTitle(String projectId, String titleOrNull);

    // สถิติจำนวนรายการตามสถานะ (ใช้หน้า Stats)
    long countSuccess(); // จำนวนที่ SUCCESS
    long countDeny();    // จำนวนที่ DENY
}
package app.model;

// โมเดล "ระดับรางวัล" (RewardTier) สำหรับโครงการหนึ่ง ๆ
// - ผูกกับโครงการผ่าน projectId
// - กำหนดจำนวนเงินขั้นต่ำ (minAmount) และโควตา (quota)

public class RewardTier {
    public final String projectId; // ไอดีโครงการที่ tier นี้สังกัด
    public String title;           // ชื่อ tier (เช่น "Bottle 1500")
    public long minAmount;         // จำนวนเงินขั้นต่ำที่ต้องสนับสนุนเพื่อรับ tier นี้
    public int quota;              // จำนวนสิทธิ์คงเหลือของ tier นี้

    // สร้างออบเจ็กต์ tier หนึ่งรายการ
    // param projectId  ไอดีโครงการ
    // param title      ชื่อ tier
    // param minAmount  จำนวนเงินขั้นต่ำ
    // param quota      โควตาที่เหลือ
    public RewardTier(String projectId, String title, long minAmount, int quota) {
        this.projectId = projectId; this.title = title; this.minAmount = minAmount; this.quota = quota;
    }

    // แสดงผลแบบสั้น ๆ ใน Combobox/List
    @Override public String toString(){ return title + " (min " + minAmount + ", q=" + quota + ")"; }
}
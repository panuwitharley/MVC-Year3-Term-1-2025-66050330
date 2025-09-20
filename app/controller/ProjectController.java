package app.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

import app.model.Project;
import app.repo.CsvDataStore;


// Controller สำหรับจัดการข้อมูลโครงการ (Project)
// - เป็นตัวกลางระหว่าง View กับ DataStore (CSV)
// - รวมฟังก์ชันค้นหา/กรอง/เรียงลำดับ และดึงรายการหมวดหมู่

public class ProjectController {
    // แหล่งข้อมูล (อ่าน/เขียน CSV ผ่าน CsvDataStore เดียวกันทั้งแอป)
    private final CsvDataStore db = CsvDataStore.get();


    // ค้นหาโครงการตามข้อความ, หมวดหมู่ และรูปแบบการเรียง
    
    // param q          คำค้นหา (ค้นในชื่อโครงการ; เว้นว่างได้)
    // param category   หมวดหมู่ (ถ้า "All" หรือว่าง = ไม่กรอง)
    // param sortKey    คีย์เรียงลำดับ: "newest" | "ending_soon" | "top_funded"
    // return           รายการ Project หลังกรองและเรียงแล้ว
    public List<Project> search(String q, String category, String sortKey){
        Comparator<Project> cmp = comparatorFor(sortKey);
        return db.projects().values().stream()
            // กรองชื่อ: ว่างหรือ null = ผ่านทุกตัว
            .filter(p -> q == null || q.isBlank() || p.getName().toLowerCase().contains(q.toLowerCase()))
            // กรองหมวดหมู่: "All"/ว่าง/null = ผ่านทุกหมวด
            .filter(p -> category == null || category.isBlank()
                        || "All".equalsIgnoreCase(category)
                        || p.getCategory().equalsIgnoreCase(category))
            // เรียงตาม comparator ที่เลือก
            .sorted(cmp)
            .collect(Collectors.toList());
    }


    // ดึงรายการหมวดหมู่ทั้งหมด (ตัวพิมพ์เล็ก-ใหญ่ถือว่าเท่ากัน) โดยเติม "All" ไว้หัวรายการ
    public List<String> categories() {
        final TreeSet<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Project p : db.projects().values()) set.add(p.getCategory());
        final List<String> out = new ArrayList<>();
        out.add("All");
        out.addAll(set);
        return out;
    }


    // ค้นหาโครงการตาม id (คืน null ถ้าไม่พบ)
    public Project findById(String id){ return db.projects().get(id); }


    // เลือกตัวเปรียบเทียบ (Comparator) สำหรับการเรียง
    
    // param sortKey  "newest"      = deadline ไกลสุดก่อน (ตีความเป็นโครงการใหม่สุด)
    //                "ending_soon" = deadline ใกล้สุดก่อน
    //                "top_funded"  = ยอดระดม (current) มากสุดก่อน
    // default        = เรียงตาม deadline จากใกล้ไปไกล
    private Comparator<Project> comparatorFor(String sortKey) {
        String k = (sortKey == null) ? "" : sortKey;
        switch (k) {
            case "newest":
                return Comparator.comparing(Project::getDeadline).reversed();
            case "ending_soon":
                return Comparator.comparing(Project::getDeadline);
            case "top_funded":
                return Comparator.comparingLong(Project::getCurrent).reversed();
            default:
                return Comparator.comparing(Project::getDeadline);
        }
    }
}
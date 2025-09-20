package app.repo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import app.model.Pledge;
import app.model.Project;
import app.model.RewardTier;
import app.model.User;


// DataStore ที่อ่าน/เขียนข้อมูลจากไฟล์ CSV
// - เก็บทุกอย่างไว้ในหน่วยความจำ (maps/lists) แล้วค่อย save กลับลงไฟล์
// - ใช้ singleton เพื่อให้ทั้งแอปอ้างอิงแหล่งข้อมูลเดียวกัน

public class CsvDataStore implements DataStore {
    private static final CsvDataStore INSTANCE = new CsvDataStore();
    public static CsvDataStore get() { return INSTANCE; }

    // โครงการทั้งหมด เก็บเป็น Map<projectId, Project>
    private final Map<String, Project> projects = new LinkedHashMap<>();
    // ผู้ใช้ทั้งหมด
    private final List<User> users = new ArrayList<>();
    // ธุรกรรมสนับสนุนทั้งหมด
    private final List<Pledge> pledges = new ArrayList<>();

    // ตำแหน่งไฟล์ CSV ต่าง ๆ (ภายใต้โฟลเดอร์ data/)
    private final Path base = Paths.get("data");
    private final Path fUsers = base.resolve("users.csv");
    private final Path fProjects = base.resolve("projects.csv");
    private final Path fTiers = base.resolve("reward_tiers.csv");
    private final Path fPledges = base.resolve("pledges.csv");

    // สร้างครั้งแรกให้โหลดข้อมูลทั้งหมดเข้าหน่วยความจำ
    private CsvDataStore() { loadAll(); }

    // getter โครงสร้างข้อมูลหลัก
    @Override public Map<String, Project> projects() { return projects; }
    @Override public List<User> users() { return users; }
    @Override public List<Pledge> pledges() { return pledges; }

    // เพิ่มรายการ pledge ใหม่
    // - อัปเดตยอด current ของโปรเจ็กต์ (เฉพาะ SUCCESS)
    // - ลด quota ของ tier ที่เลือก (ถ้ามี)
    // - บันทึกกลับ CSV (pledges, projects, tiers)
    @Override
    public void addPledge(Pledge pledge) {
        pledges.add(pledge);

        var p = projects.get(pledge.projectId);
        if (p != null && pledge.status == Pledge.Status.SUCCESS) {
            p.setCurrent(p.getCurrent() + pledge.amount);
            if (pledge.rewardTitleOrEmpty != null && !pledge.rewardTitleOrEmpty.isBlank()) {
                var t = findTierByProjectAndTitle(p.id, pledge.rewardTitleOrEmpty);
                if (t != null) t.quota = Math.max(0, t.quota - 1);
            }
        }

        savePledges();
        saveProjects();
        saveTiers();
    }

    // หาโปรเจ็กต์ตาม id (ไม่มีคืนค่า null)
    @Override public Project findProject(String id){ return projects.get(id); }

    // หา tier ตาม projectId + title (title เป็นคีย์ในการอ้างอิง)
    @Override
    public RewardTier findTierByProjectAndTitle(String projectId, String titleOrNull) {
        if (titleOrNull == null || titleOrNull.isBlank()) return null;
        var p = projects.get(projectId);
        if (p == null) return null;
        for (var t : p.tiers) if (t.title.equals(titleOrNull)) return t;
        return null;
    }

    // นับผลลัพธ์ SUCCESS/DENY ทั้งหมด (ใช้หน้า Stats)
    @Override public long countSuccess(){ return pledges.stream().filter(x -> x.status == Pledge.Status.SUCCESS).count(); }
    @Override public long countDeny(){ return pledges.stream().filter(x -> x.status == Pledge.Status.DENY).count(); }

    // โหลดข้อมูลทุกตารางจาก CSV + รีคอมพิวท์ยอด current/โควตาจาก pledges
    private void loadAll() {
        try {
            loadUsers();
            loadProjects();
            loadTiers();
            loadPledges();
            recomputeProjectCurrentFromPledges();
        } catch (IOException e) {
            throw new RuntimeException("Load CSV failed: " + e.getMessage(), e);
        }
    }

    // อ่านไฟล์ CSV (ข้าม header บรรทัดแรก) คืนรายการ String[] ต่อแถว
    private List<String[]> readCsv(Path path) throws IOException {
        var lines = Files.readAllLines(path);
        List<String[]> out = new ArrayList<>();
        for (int i=1;i<lines.size();i++){
            String ln = lines.get(i);
            out.add(ln.split(",", -1));
        }
        return out;
    }

    // โหลด users.csv (รองรับทั้งไฟล์เก่า/ใหม่ที่มี password)
    private void loadUsers() throws IOException {
        users.clear();
        for (var t : readCsv(fUsers)) {
            int id = Integer.parseInt(t[0].trim());
            String name = t.length > 1 ? t[1].trim() : "";
            String email = t.length > 2 ? t[2].trim() : "";
            String password = t.length > 3 ? t[3].trim() : "";
            users.add(new User(id, name, email, password));
        }
    }

    // โหลด projects.csv
    private void loadProjects() throws IOException {
        projects.clear();
        for (var t : readCsv(fProjects)) {
            String id = t[0].trim();
            String name = t[1].trim();
            String category = t[2].trim();
            long goal = Long.parseLong(t[3].trim());
            long current = Long.parseLong(t[4].trim());
            LocalDate ddl = LocalDate.parse(t[5].trim());
            projects.put(id, new Project(id, name, category, goal, current, ddl));
        }
    }

    // โหลด reward_tiers.csv แล้วผูกเข้า project.tiers
    private void loadTiers() throws IOException {
        for (var p : projects.values()) p.tiers.clear();
        for (var t : readCsv(fTiers)) {
            String pid = t[0].trim();
            String title = t[1].trim();
            long min = Long.parseLong(t[2].trim());
            int q = Integer.parseInt(t[3].trim());
            var p = projects.get(pid);
            if (p != null) p.tiers.add(new RewardTier(pid, title, min, q));
        }
    }

    // โหลด pledges.csv
    private void loadPledges() throws IOException {
        pledges.clear();
        for (var t : readCsv(fPledges)) {
            int userId = Integer.parseInt(t[0].trim());
            String pid = t[1].trim();
            LocalDateTime ts = LocalDateTime.parse(t[2].trim());
            long amount = Long.parseLong(t[3].trim());
            String rewardTitle = t[4].trim();
            var status = Pledge.Status.valueOf(t[5].trim());
            String denyReason = t.length > 6 ? t[6].trim() : "";
            pledges.add(new Pledge(userId, pid, ts, amount, rewardTitle, status, denyReason));
        }
    }

    // รีคอมพิวท์: ยอด current และ quota จาก pledges (SUCCESS เท่านั้นมีผล)
    private void recomputeProjectCurrentFromPledges() {
        for (var p : projects.values()) p.setCurrent(0);
        for (var pl : pledges) {
            if (pl.status == Pledge.Status.SUCCESS) {
                var p = projects.get(pl.projectId);
                if (p != null) p.setCurrent(p.getCurrent() + pl.amount);
                if (pl.rewardTitleOrEmpty != null && !pl.rewardTitleOrEmpty.isBlank()){
                    var t = findTierByProjectAndTitle(pl.projectId, pl.rewardTitleOrEmpty);
                    if (t != null) t.quota = Math.max(0, t.quota - 1);
                }
            }
        }
    }

    // บันทึก pledges.csv (เขียน header + ทุกแถวใหม่)
    private void savePledges() {
        try (var w = Files.newBufferedWriter(fPledges)) {
            w.write("user_id,project_id,ts,amount,reward_title_or_empty,status,deny_reason\n");
            for (var x : pledges) {
                w.write(String.join(",",
                    String.valueOf(x.userId),
                    x.projectId,
                    x.ts.toString(),
                    String.valueOf(x.amount),
                    safe(x.rewardTitleOrEmpty),
                    x.status.name(),
                    safe(x.denyReason)
                ));
                w.write("\n");
            }
        } catch (IOException e) { throw new RuntimeException(e); }
    }

    // บันทึก projects.csv (อัปเดตยอด current/deadline ตามหน่วยความจำ)
    private void saveProjects() {
        try (var w = Files.newBufferedWriter(fProjects)) {
            w.write("id,name,category,goal,current,deadline\n");
            for (var p : projects.values()) {
                w.write(String.join(",",
                    p.id,
                    safe(p.getName()),
                    safe(p.getCategory()),
                    String.valueOf(p.getGoal()),
                    String.valueOf(p.getCurrent()),
                    p.getDeadline().toString()
                ));
                w.write("\n");
            }
        } catch (IOException e) { throw new RuntimeException(e); }
    }

    // บันทึก reward_tiers.csv (quota/minAmount ล่าสุด)
    private void saveTiers() {
        try (var w = Files.newBufferedWriter(fTiers)) {
            w.write("project_id,title,min_amount,quota\n");
            for (var p : projects.values()) {
                for (var t : p.tiers) {
                    w.write(String.join(",",
                        p.id,
                        safe(t.title),
                        String.valueOf(t.minAmount),
                        String.valueOf(t.quota)
                    ));
                    w.write("\n");
                }
            }
        } catch (IOException e) { throw new RuntimeException(e); }
    }

    // บันทึก users.csv (เวอร์ชันใหม่ที่มี password)
    public void saveUsers() {
        try (var w = java.nio.file.Files.newBufferedWriter(fUsers)) {
            w.write("id,name,email,password\n");
            for (var u : users) {
                w.write(String.join(",",
                    String.valueOf(u.id),
                    safe(u.name),
                    safe(u.email),
                    safe(u.password)
                ));
                w.write("\n");
            }
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    // ป้องกันเครื่องหมายคอมมาในข้อมูล (แทนด้วยช่องว่างแบบง่าย ๆ)
    private String safe(String s){ return (s == null) ? "" : s.replace(",", " "); }
}
package app.service;

import java.util.stream.Collectors;

import app.model.User;
import app.repo.CsvDataStore;

// Service สำหรับจัดการการยืนยันตัวตน (Authentication)
// - ดูแลสถานะผู้ใช้ที่ล็อกอิน/guest
// - ให้เมธอด login แบบ guest, เลือกผู้ใช้เดิม, และสมัครผู้ใช้ใหม่ (พร้อมบันทึก CSV)
// - เก็บ current user ไว้ในหน่วยความจำของแอป (singleton)

public class AuthService {
    private static final AuthService INSTANCE = new AuthService();
    public static AuthService get() { return INSTANCE; }

    // แหล่งข้อมูลหลัก (อ่าน/เขียน users.csv)
    private final CsvDataStore db = CsvDataStore.get();

    // สถานะปัจจุบันของผู้ใช้
    private User currentUser;  // null = ยังไม่ได้ล็อกอินเป็น user (อาจเป็น guest)
    private boolean guest = true; // true = โหมด guest

    // ตัวช่วยเช็คสถานะ
    public boolean isGuest() { return guest; }
    public boolean isLoggedIn() { return !guest && currentUser != null; }
    public User getCurrentUser() { return currentUser; }

    // ล็อกอินแบบ guest (ใช้ระบบได้บางส่วน เช่น เปิดดู แต่ห้าม pledge)
    public void loginGuest() { currentUser = null; guest = true; }

    // ล็อกอินโดยเลือกผู้ใช้จากรายการที่มีอยู่ (ไม่ใช้รหัสผ่าน)
    // param userId ไอดีผู้ใช้ใน users.csv
    public void loginByUserId(int userId) {
        var u = db.users().stream().filter(x -> x.id == userId).findFirst().orElse(null);
        if (u == null) throw new IllegalArgumentException("User not found: " + userId);
        currentUser = u; guest = false;
    }

    // ล็อกอินแบบตรวจรหัสผ่าน (ถ้าใช้งานโหมดต้องใช้รหัส)
    // param userId  ไอดีผู้ใช้
    // param password รหัสผ่าน (เก็บ plain text ตามสเปคเดโม)
    // return true ถ้าถูกต้อง
    public boolean loginWithPassword(int userId, String password) {
        var u = db.users().stream().filter(x -> x.id == userId).findFirst().orElse(null);
        if (u == null) return false;
        if (u.password == null) u.password = "";
        if (!u.password.equals(password)) return false;
        currentUser = u; guest = false; return true;
    }

    // สมัครผู้ใช้ใหม่ แล้วล็อกอินทันที (และบันทึก users.csv)
    // param username ชื่อผู้ใช้
    // param password รหัสผ่าน (เดโม)
    // return ผู้ใช้ที่ถูกสร้าง
    public User signupAndLogin(String username, String password) {
        // สร้าง id ถัดไปจากค่ามากสุด
        int nextId = db.users().stream().mapToInt(x -> x.id).max().orElse(0) + 1;

        // สร้างอีเมลแบบง่าย ๆ ให้ไม่ซ้ำ (base@EXAMPLE)
        String base = (username == null ? "" : username.trim().toLowerCase().replaceAll("\\s+",""));
        if (base.isEmpty()) base = "user";
        String email = base + "@example.com";
        var existing = db.users().stream().map(u -> u.email.toLowerCase()).collect(Collectors.toSet());
        int suffix = 1;
        while (existing.contains(email.toLowerCase())) {
            email = base + suffix + "@example.com"; suffix++;
        }

        // เพิ่มผู้ใช้ใหม่เข้าหน่วยความจำ + บันทึกลง CSV
        User u = new User(nextId, username, email, password);
        db.users().add(u);
        db.saveUsers();

        // ตั้งสถานะเป็นล็อกอิน
        currentUser = u; guest = false;
        return u;
    }

    // ออกจากระบบ → กลับสู่สถานะ guest
    public void logout() { currentUser = null; guest = true; }

    // ข้อความสถานะสั้น ๆ สำหรับโชว์ใน UI (status bar)
    public String displayStatus() {
        return isLoggedIn()
            ? "Logged in as: #" + currentUser.id + " " + currentUser.name + " (" + currentUser.email + ")"
            : "Guest (not logged in)";
    }
}
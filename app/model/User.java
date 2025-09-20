package app.model;

// โมเดล "ผู้ใช้" (User)
// - เก็บข้อมูลผู้ใช้งานพื้นฐานสำหรับระบบล็อกอิน/ทำธุรกรรม
// - password เก็บแบบ plain text ตามสเปคงาน (เดโม) — เวอร์ชันจริงควร hash

public class User {
    public final int id;      // ไอดีผู้ใช้ (อ่านอย่างเดียว)
    public String name;       // ชื่อผู้ใช้
    public String email;      // อีเมล
    public String password;   // รหัสผ่าน (เดโม)

    // สร้างผู้ใช้ โดยตั้ง password ว่าง (ใช้กับไฟล์ users.csv เก่า)
    public User(int id, String name, String email) {
        this(id, name, email, "");
    }

    // สร้างผู้ใช้ กำหนดทุกฟิลด์รวมถึง password
    public User(int id, String name, String email, String password) {
        this.id = id; this.name = name; this.email = email; this.password = password;
    }

    // ใช้แสดงชื่อในคอมโบ/ลิสต์
    @Override public String toString() { return name; }
}
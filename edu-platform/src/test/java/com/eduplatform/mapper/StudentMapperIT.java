package com.eduplatform.mapper;

import com.eduplatform.entity.AdminClass;
import com.eduplatform.entity.Student;
import com.eduplatform.entity.User;
import com.eduplatform.vo.StudentVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Ring B：学生学籍 Mapper + student 表约束/触发器集成测试。
 *
 * <p>覆盖 user_id / student_no 唯一、账号删除级联、列表稳定排序、ALWAYS 清空、
 * updated_at 触发器与 total_credits 全量重算幂等。断言全部按自建业务键或
 * 「class_id IS NULL」这类结构条件定位，不裸数总数。
 */
class StudentMapperIT extends AbstractMapperIT {

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AdminClassMapper adminClassMapper;

    @Test
    void userIdUniqueRejectsSecondStudentForSameAccount() {
        User account = insertUser("student");
        Student first = newStudent("甲同学", null, account.getId());
        assertThat(studentMapper.insert(first)).isEqualTo(1);

        Student second = newStudent("乙同学", null, account.getId());
        assertThatThrownBy(() -> studentMapper.insert(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingUserCascadesToStudent() {
        User account = insertUser("student");
        Student student = newStudent("级联同学", null, account.getId());
        assertThat(studentMapper.insert(student)).isEqualTo(1);

        assertThat(userMapper.deleteById(account.getId())).isEqualTo(1);

        assertThat(studentMapper.selectById(student.getId())).isNull();
        assertThat(queryLong("SELECT COUNT(*) FROM student WHERE id = ?", student.getId())).isZero();
    }

    @Test
    void studentNoUniqueRejectsDuplicate() {
        Student first = newStudent("学号甲", null, null);
        assertThat(studentMapper.insert(first)).isEqualTo(1);

        Student duplicate = newStudent("学号乙", null, null);
        duplicate.setStudentNo(first.getStudentNo());
        assertThatThrownBy(() -> studentMapper.insert(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void listOrdersByIdAndKeepsUnassignedRowsStable() {
        AdminClass adminClass = insertClass("IT 班级 列表");
        Student assigned = newStudent("有班同学", adminClass.getId(), null);
        Student unassigned = newStudent("未分班同学", null, null);
        assertThat(studentMapper.insert(assigned)).isEqualTo(1);
        assertThat(studentMapper.insert(unassigned)).isEqualTo(1);

        List<StudentVO> firstPage = studentMapper.selectStudents(null, null, null, 100, 0);
        List<StudentVO> secondPage = studentMapper.selectStudents(null, null, null, 100, 0);

        assertThat(firstPage).extracting(StudentVO::id).isSorted();
        assertThat(firstPage).extracting(StudentVO::id)
                .contains(assigned.getId(), unassigned.getId());
        assertThat(secondPage).extracting(StudentVO::id)
                .containsExactlyElementsOf(firstPage.stream().map(StudentVO::id).toList());

        StudentVO unassignedVo = firstPage.stream()
                .filter(vo -> vo.id().equals(unassigned.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(unassignedVo.classId()).isNull();
        assertThat(unassignedVo.className()).isNull();
    }

    @Test
    void countByStudentNoExcludesSelf() {
        Student student = newStudent("判重同学", null, null);
        assertThat(studentMapper.insert(student)).isEqualTo(1);

        assertThat(studentMapper.countByStudentNo(student.getStudentNo(), null)).isEqualTo(1);
        assertThat(studentMapper.countByStudentNo(student.getStudentNo(), student.getId())).isZero();
        assertThat(studentMapper.countByStudentNo("IT-NO-SUCH-NO", null)).isZero();
    }

    @Test
    void updateByIdCanClearClassIdAndPhone() {
        AdminClass adminClass = insertClass("IT 班级 清空");
        Student student = newStudent("清空同学", adminClass.getId(), null);
        student.setPhone("138" + "00001111");
        assertThat(studentMapper.insert(student)).isEqualTo(1);

        // 只带 id 的 patch：classId / phone 为 null，ALWAYS 策略必须把它们写回 NULL
        Student patch = new Student();
        patch.setId(student.getId());
        assertThat(studentMapper.updateById(patch)).isEqualTo(1);

        Student reloaded = studentMapper.selectById(student.getId());
        assertThat(reloaded.getClassId()).isNull();
        assertThat(reloaded.getPhone()).isNull();
        assertThat(reloaded.getStudentNo()).isEqualTo(student.getStudentNo());
        assertThat(reloaded.getName()).isEqualTo("清空同学");
    }

    @Test
    void updateBumpsUpdatedAtViaTrigger() throws InterruptedException {
        Student student = newStudent("触发器同学", null, null);
        assertThat(studentMapper.insert(student)).isEqualTo(1);
        Student before = studentMapper.selectById(student.getId());

        Thread.sleep(50);
        Student patch = new Student();
        patch.setId(student.getId());
        patch.setName("触发器同学 改名");
        assertThat(studentMapper.updateById(patch)).isEqualTo(1);

        Student after = studentMapper.selectById(student.getId());
        assertThat(after.getUpdatedAt()).isAfter(before.getUpdatedAt());
    }

    @Test
    void deleteByIdReturnsZeroWhenMissing() {
        assertThat(studentMapper.deleteById(233_103L)).isZero();
    }

    @Test
    void recomputeTotalCreditsIsIdempotent() {
        long studentId = queryLong(
                "SELECT s.id FROM student s JOIN users u ON u.id = s.user_id WHERE u.username = ?",
                "student01");
        BigDecimal passScore = new BigDecimal("60");

        assertThat(studentMapper.recomputeTotalCredits(studentId, passScore)).isEqualTo(1);
        BigDecimal first = queryBigDecimal("SELECT total_credits FROM student WHERE id = ?", studentId);
        assertThat(first).isEqualByComparingTo("7.0");

        assertThat(studentMapper.recomputeTotalCredits(studentId, passScore)).isEqualTo(1);
        BigDecimal second = queryBigDecimal("SELECT total_credits FROM student WHERE id = ?", studentId);
        assertThat(second).isEqualByComparingTo(first);
    }

    private User insertUser(String role) {
        String username = "it_student_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User user = new User();
        user.setUsername(username);
        user.setPassword(new BCryptPasswordEncoder().encode("123456"));
        user.setEmail(username + "@example.com");
        user.setRole(role);
        assertThat(userMapper.insertUser(user)).isEqualTo(1);
        return user;
    }

    private Student newStudent(String name, Long classId, Long userId) {
        Student student = new Student();
        student.setStudentNo("IT" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        student.setName(name);
        student.setGender("男");
        student.setClassId(classId);
        student.setEnrollmentYear(2024);
        student.setUserId(userId);
        return student;
    }

    private AdminClass insertClass(String name) {
        AdminClass adminClass = new AdminClass();
        adminClass.setName(name);
        adminClass.setGradeYear(2024);
        adminClass.setMajor("软件工程");
        assertThat(adminClassMapper.insert(adminClass)).isEqualTo(1);
        return adminClass;
    }
}

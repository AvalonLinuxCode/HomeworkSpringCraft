package com.eduplatform.mapper;

import com.eduplatform.entity.AdminClass;
import com.eduplatform.entity.Instructor;
import com.eduplatform.entity.Student;
import com.eduplatform.vo.AdminClassVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Ring B：行政班级 Mapper + admin_class 表约束/触发器集成测试。
 *
 * <p>覆盖 name 唯一、班主任外键 SET NULL、学生数聚合、ALWAYS 清空语义与 updated_at 触发器。
 * 全部按自建业务键定位，不依赖种子班级的行数或 id。
 */
class AdminClassMapperIT extends AbstractMapperIT {

    @Autowired
    private AdminClassMapper adminClassMapper;

    @Autowired
    private InstructorMapper instructorMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Test
    void nameUniqueConstraintRejectsDuplicate() {
        AdminClass first = newClass("IT 班级 唯一", 2024, "软件工程", null);
        assertThat(adminClassMapper.insert(first)).isEqualTo(1);

        assertThat(adminClassMapper.countByName("IT 班级 唯一", null)).isEqualTo(1);
        assertThat(adminClassMapper.countByName("IT 班级 唯一", first.getId())).isZero();

        AdminClass duplicate = newClass("IT 班级 唯一", 2025, "计算机", null);
        assertThatThrownBy(() -> adminClassMapper.insert(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingHeadTeacherSetsClassReferenceNull() {
        Instructor teacher = newInstructor("IT 班主任 删除");
        instructorMapper.insert(teacher);

        AdminClass adminClass = newClass("IT 班级 删班主任", 2024, "软件工程", teacher.getId());
        adminClassMapper.insert(adminClass);
        assertThat(adminClassMapper.selectVoById(adminClass.getId()).headTeacherName())
                .isEqualTo("IT 班主任 删除");

        assertThat(instructorMapper.deleteById(teacher.getId())).isEqualTo(1);

        AdminClass reloaded = adminClassMapper.selectById(adminClass.getId());
        assertThat(reloaded).isNotNull();
        assertThat(reloaded.getHeadTeacherId()).isNull();
    }

    @Test
    void selectAllWithCountReportsRealStudentCount() {
        AdminClass withStudents = newClass("IT 班级 统计 A", 2024, "软件工程", null);
        AdminClass emptyClass = newClass("IT 班级 统计 B", 2024, "软件工程", null);
        adminClassMapper.insert(withStudents);
        adminClassMapper.insert(emptyClass);

        insertStudent("学生甲", withStudents.getId());
        insertStudent("学生乙", withStudents.getId());
        insertStudent("学生丙", withStudents.getId());

        List<AdminClassVO> all = adminClassMapper.selectAllWithCount();
        assertThat(all).extracting(AdminClassVO::id).isSorted();

        AdminClassVO withCount = findById(all, withStudents.getId());
        assertThat(withCount.studentCount()).isEqualTo(3L);

        AdminClassVO empty = findById(all, emptyClass.getId());
        assertThat(empty.studentCount()).isZero();

        AdminClassVO detail = adminClassMapper.selectVoById(withStudents.getId());
        assertThat(detail.studentCount()).isEqualTo(3L);
    }

    @Test
    void updateByIdClearsNullableColumnsViaAlwaysStrategy() {
        Instructor teacher = newInstructor("IT 班主任 清空");
        instructorMapper.insert(teacher);

        AdminClass adminClass = newClass("IT 班级 清空", 2024, "计算机", teacher.getId());
        adminClassMapper.insert(adminClass);

        // 只带 id 的 patch：gradeYear / major / headTeacherId 为 null，ALWAYS 策略必须把它们写回 NULL
        AdminClass patch = new AdminClass();
        patch.setId(adminClass.getId());
        assertThat(adminClassMapper.updateById(patch)).isEqualTo(1);

        AdminClass reloaded = adminClassMapper.selectById(adminClass.getId());
        assertThat(reloaded.getName()).isEqualTo("IT 班级 清空");
        assertThat(reloaded.getGradeYear()).isNull();
        assertThat(reloaded.getMajor()).isNull();
        assertThat(reloaded.getHeadTeacherId()).isNull();

        AdminClassVO detail = adminClassMapper.selectVoById(adminClass.getId());
        assertThat(detail.headTeacherName()).isNull();
        assertThat(detail.studentCount()).isZero();
    }

    @Test
    void updateBumpsUpdatedAtViaTrigger() throws InterruptedException {
        AdminClass adminClass = newClass("IT 班级 触发器", 2024, "软件工程", null);
        adminClassMapper.insert(adminClass);
        AdminClass before = adminClassMapper.selectById(adminClass.getId());

        Thread.sleep(50);
        AdminClass patch = new AdminClass();
        patch.setId(adminClass.getId());
        patch.setName("IT 班级 触发器 改名");
        patch.setGradeYear(2024);
        patch.setMajor("软件工程");
        assertThat(adminClassMapper.updateById(patch)).isEqualTo(1);

        AdminClass after = adminClassMapper.selectById(adminClass.getId());
        assertThat(after.getUpdatedAt()).isAfter(before.getUpdatedAt());
    }

    private AdminClass newClass(String name, Integer gradeYear, String major, Long headTeacherId) {
        AdminClass adminClass = new AdminClass();
        adminClass.setName(name);
        adminClass.setGradeYear(gradeYear);
        adminClass.setMajor(major);
        adminClass.setHeadTeacherId(headTeacherId);
        return adminClass;
    }

    private Instructor newInstructor(String name) {
        Instructor instructor = new Instructor();
        instructor.setName(name);
        return instructor;
    }

    private void insertStudent(String name, Long classId) {
        Student student = new Student();
        student.setStudentNo("IT" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        student.setName(name);
        student.setClassId(classId);
        assertThat(studentMapper.insert(student)).isEqualTo(1);
    }

    private AdminClassVO findById(List<AdminClassVO> all, Long id) {
        return all.stream().filter(vo -> vo.id().equals(id)).findFirst().orElseThrow();
    }
}

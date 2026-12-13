package com.eduplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eduplatform.entity.Student;
import com.eduplatform.vo.StudentProfileVO;
import com.eduplatform.vo.StudentVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 学生学籍数据访问。列表/详情/个人中心与总学分重算见 {@code StudentMapper.xml}。
 */
public interface StudentMapper extends BaseMapper<Student> {

    /** 学生列表（keyword 命中姓名 / 学号 / 用户名；LEFT JOIN 班级与账号），按 id 升序。 */
    List<StudentVO> selectStudents(@Param("keyword") String keyword,
                                   @Param("classId") Long classId,
                                   @Param("enrollmentYear") Integer enrollmentYear,
                                   @Param("limit") int limit,
                                   @Param("offset") int offset);

    /** 学生列表总数，条件与 {@link #selectStudents} 完全一致。 */
    long countStudents(@Param("keyword") String keyword,
                       @Param("classId") Long classId,
                       @Param("enrollmentYear") Integer enrollmentYear);

    /** 学生详情（含班级名与账号字段）。 */
    StudentVO selectStudentVoById(@Param("id") Long id);

    /** 学生个人中心（含选课/完成计数与均分聚合）。 */
    StudentProfileVO selectStudentProfile(@Param("studentId") Long studentId);

    /** 学号唯一性检查；excludeId 排除自身（更新场景），新建时传 null。 */
    long countByStudentNo(@Param("studentNo") String studentNo, @Param("excludeId") Long excludeId);

    /** 班级下学生数（删除班级守卫）。 */
    long countByClassId(@Param("classId") Long classId);

    /**
     * 全量重算已修总学分：completed 且 score &gt;= passScore 的课程 credit 之和。
     * 唯一口径，seed 与录分/退选同事务共同使用，绝不做增量累加。
     */
    int recomputeTotalCredits(@Param("studentId") Long studentId,
                              @Param("passScore") BigDecimal passScore);
}
package com.eduplatform.service;

import com.eduplatform.common.PageResult;
import com.eduplatform.dto.ScoreQuery;
import com.eduplatform.dto.StudentDTO;
import com.eduplatform.dto.StudentQuery;
import com.eduplatform.vo.StudentProfileVO;
import com.eduplatform.vo.StudentScoreSheetVO;
import com.eduplatform.vo.StudentVO;

/**
 * 学生领域服务：管理员维护学籍（CRUD）+ 学生本人个人中心与成绩册。
 */
public interface StudentService {

    /** 学生列表（分页 + 关键字/班级/入学年份筛选）。 */
    PageResult<StudentVO> list(StudentQuery query);

    /** 学生详情。 */
    StudentVO getById(Long id);

    /** 新建学生：同一事务创建 users(role='student') 账号并回填 student.user_id。 */
    Long create(StudentDTO dto);

    /** 更新学生：可空字段允许写 NULL（移出班级、解绑账号）。 */
    void update(Long id, StudentDTO dto);

    /** 删除学生：存在选课或成绩记录时拒绝，账号随之外键级联删除。 */
    void delete(Long id);

    /** 学生个人中心（S1）。 */
    StudentProfileVO profile(Long studentId);

    /** 学生成绩册（S4）：只含 completed 且 score 非空的课程。 */
    StudentScoreSheetVO scoreSheet(ScoreQuery query);
}
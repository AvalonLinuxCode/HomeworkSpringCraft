package com.eduplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eduplatform.entity.User;
import com.eduplatform.vo.DemoAccountVO;
import com.eduplatform.vo.TeacherProfileVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户账号数据访问。单条 CRUD 由 BaseMapper 提供；枚举列写入、改密与演示账号联表查询
 * 走 {@code UserMapper.xml} 的自定义语句（role 需显式 cast 成 user_role）。
 *
 * <p>所有口令相关方法只读写 BCrypt 摘要，不返回明文；日志与响应绝不回显。
 */
public interface UserMapper extends BaseMapper<User> {

    /** 按用户名查账号（用户名 UNIQUE）。 */
    User selectByUsername(@Param("username") String username);

    /** 按邮箱查账号（邮箱 UNIQUE），用于创建前的判重。 */
    User selectByEmail(@Param("email") String email);

    /** 显式插入账号：role 必须 cast 成 {@code user_role}，并回填自增 id。 */
    int insertUser(User user);

    /** 只更新口令摘要，返回影响行数（0 表示用户不存在）。 */
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    /** 只同步邮箱，绝不触碰 password。 */
    int updateEmail(@Param("id") Long id, @Param("email") String email);

    /** 演示候选账号：管理员（users role='admin'）。 */
    List<DemoAccountVO> selectAdminAccounts();

    /** 演示候选账号：教师（instructor JOIN users）。 */
    List<DemoAccountVO> selectTeacherAccounts();

    /** 演示候选账号：学生（student JOIN users）。 */
    List<DemoAccountVO> selectStudentAccounts();

    /**
     * 教师个人中心（T1）：instructor LEFT JOIN users，并附带课程数与选课学生数聚合。
     * 讲师不存在时返回 null，由 Service 抛 404。
     */
    TeacherProfileVO selectTeacherProfile(@Param("instructorId") Long instructorId);
}
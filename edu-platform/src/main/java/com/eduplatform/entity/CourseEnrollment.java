package com.eduplatform.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 选课与成绩表 course_enrollment 的映射对象：一表两职（选课事实 + 该选课的成绩）。
 *
 * <p><b>成绩写入只能走 {@code CourseEnrollmentMapper.upsertGrade(...)} 的
 * ON CONFLICT 语句</b>：数据库不变量 {@code ck_enrollment_completed_score} 要求
 * {@code status='completed'} 时 {@code score} 非空。禁止用 BaseMapper.updateById
 * 分两步「先置 status、再清 score NULL」——null 字段会被默认策略忽略或被显式写空，
 * 两种写法都会撞 CHECK；upsert 在一条语句里同时写 score、status、graded_by、graded_at。
 *
 * <p>{@code status} 是 PostgreSQL 枚举 {@code enrollment_status}，实体侧按 String 读写，
 * 自定义 SQL 写入时显式 cast（{@code #{status}::enrollment_status}）。
 */
@TableName("course_enrollment")
public class CourseEnrollment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long courseId;

    private String academicYear;

    private Integer term;

    /** enrolled / completed / dropped，数据库侧为 enrollment_status 枚举。 */
    private String status;

    private BigDecimal score;

    private Long gradedBy;

    private OffsetDateTime gradedAt;

    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private OffsetDateTime createdAt;

    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private OffsetDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public Integer getTerm() {
        return term;
    }

    public void setTerm(Integer term) {
        this.term = term;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public Long getGradedBy() {
        return gradedBy;
    }

    public void setGradedBy(Long gradedBy) {
        this.gradedBy = gradedBy;
    }

    public OffsetDateTime getGradedAt() {
        return gradedAt;
    }

    public void setGradedAt(OffsetDateTime gradedAt) {
        this.gradedAt = gradedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
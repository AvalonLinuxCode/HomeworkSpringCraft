package com.eduplatform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.eduplatform.mapper.handler.StringArrayTypeHandler;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 课程表 course 的映射对象。tags 为 PostgreSQL {@code text[]}，details 为 {@code jsonb}（以字符串读写）。
 *
 * <p>course 的写入全部走 {@code CourseMapper.xml} 里的自定义语句，BaseMapper 的字段写入策略
 * （{@code FieldStrategy}）在这条路径上根本不生效，故不再标注——免得后人以为改注解能改写入行为。
 * 这里唯一真正被依赖的是 tags 的 typeHandler：{@code selectById} 生成的 autoResultMap 靠它读数组。
 * 时间戳由数据库默认值与触发器维护。
 */
@TableName(value = "course", autoResultMap = true)
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String description;

    private BigDecimal price;

    /** 学分：学生已修总学分的唯一数据源；写入全部走 CourseMapper.xml（更新时 null 保值，绝不写 DEFAULT）。 */
    private BigDecimal credit;

    /** 开课学年 'YYYY-YYYY'（字符串，字典序即时间序）。 */
    private String academicYear;

    /** 开课学期：1=上学期，2=下学期。 */
    private Integer term;

    /** 课表摘要，如「周三 3-4 节 · 教一 204」。 */
    private String schedule;

    private Long instructorId;

    private Long categoryId;

    private String status;

    private String coverImage;

    @TableField(typeHandler = StringArrayTypeHandler.class)
    private String[] tags;

    private String details;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getCredit() {
        return credit;
    }

    public void setCredit(BigDecimal credit) {
        this.credit = credit;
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

    public String getSchedule() {
        return schedule;
    }

    public void setSchedule(String schedule) {
        this.schedule = schedule;
    }

    public Long getInstructorId() {
        return instructorId;
    }

    public void setInstructorId(Long instructorId) {
        this.instructorId = instructorId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(String coverImage) {
        this.coverImage = coverImage;
    }

    public String[] getTags() {
        return tags;
    }

    public void setTags(String[] tags) {
        this.tags = tags;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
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

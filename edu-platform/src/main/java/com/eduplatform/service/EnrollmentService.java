package com.eduplatform.service;

import com.eduplatform.common.PageResult;
import com.eduplatform.dto.CatalogQuery;
import com.eduplatform.dto.EnrollmentDTO;
import com.eduplatform.dto.EnrollmentQuery;
import com.eduplatform.vo.CatalogCourseVO;
import com.eduplatform.vo.EnrollmentVO;

/**
 * 选课服务：选课记录查询、可选课程目录、选课与退选（退选写状态位不删行）。
 */
public interface EnrollmentService {

    /** 学生选课记录（S2，含 dropped 历史）。 */
    PageResult<EnrollmentVO> list(EnrollmentQuery query);

    /** 可选课程目录（S3，服务端强制 published）。 */
    PageResult<CatalogCourseVO> catalog(CatalogQuery query);

    /** 选课（S3 POST）：学年/学期从 course 快照；历史 dropped 行复活。 */
    Long enroll(EnrollmentDTO dto);

    /** 退选（S3 DELETE）：守卫置 dropped；成功后同事务重算总学分。 */
    void drop(Long enrollmentId, Long studentId);
}
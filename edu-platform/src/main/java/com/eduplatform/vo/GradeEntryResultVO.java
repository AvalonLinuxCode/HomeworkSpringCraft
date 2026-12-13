package com.eduplatform.vo;

import java.util.List;

/**
 * 批量录分结果。
 *
 * @param updated         成功写入（含幂等覆盖）的条数
 * @param skipped         被跳过的条数（如重复学生、非法行）
 * @param affectedStudents 受影响的去重学生数
 * @param creditsAfter    每个受影响学生的学分变化直证
 */
public record GradeEntryResultVO(int updated, int skipped, int affectedStudents,
                                 List<CreditsVO> creditsAfter) {
}
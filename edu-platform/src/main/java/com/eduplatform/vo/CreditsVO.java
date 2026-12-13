package com.eduplatform.vo;

import java.math.BigDecimal;

/**
 * 学分变化直证（批量录分响应中的 creditsAfter 项）：录分前后学生已修总学分。
 */
public record CreditsVO(Long studentId, String name,
                        BigDecimal totalCreditsBefore, BigDecimal totalCreditsAfter) {
}
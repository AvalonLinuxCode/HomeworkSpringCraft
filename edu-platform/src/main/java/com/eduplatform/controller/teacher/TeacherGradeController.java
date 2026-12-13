package com.eduplatform.controller.teacher;

import com.eduplatform.common.PageResult;
import com.eduplatform.common.Result;
import com.eduplatform.dto.ClassRankQuery;
import com.eduplatform.dto.CourseGradeQuery;
import com.eduplatform.dto.GradeEntryDTO;
import com.eduplatform.dto.YearlyAvgQuery;
import com.eduplatform.service.GradeService;
import com.eduplatform.vo.ClassRankVO;
import com.eduplatform.vo.CourseAverageVO;
import com.eduplatform.vo.CourseGradeVO;
import com.eduplatform.vo.GradeEntryResultVO;
import com.eduplatform.vo.GradeEntryRowVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 教师成绩与统计：班级排名、单课成绩排名、学年均分、录分花名册与批量录分。
 *
 * <p><b>演示态说明</b>：{@code instructorId} 由客户端显式携带（无鉴权）；服务端对课程做归属校验，
 * 非本人课程返回 403。
 */
@Tag(name = "教师-成绩与统计", description = "班级排名、单课成绩排名、学年均分、花名册与批量录分")
@RestController
@RequestMapping("/api/teacher")
public class TeacherGradeController {

    private final GradeService gradeService;

    public TeacherGradeController(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    @Operation(summary = "班级均绩排名",
            description = "classId 必填；或 unassigned=true 查未分班组；RANK 同分同名次")
    @GetMapping("/class-rankings")
    public Result<PageResult<ClassRankVO>> classRankings(ClassRankQuery query) {
        return Result.success(gradeService.classRanking(query));
    }

    @Operation(summary = "单门课程成绩排名",
            description = "归属校验先行（非本人 403）；includeUngraded=true 时未录分学生追加末尾、不占名次")
    @GetMapping("/courses/{courseId}/grades")
    public Result<PageResult<CourseGradeVO>> courseGrades(@PathVariable Long courseId,
                                                          CourseGradeQuery query) {
        return Result.success(gradeService.courseGrades(courseId, query));
    }

    @Operation(summary = "学年课程均分",
            description = "academicYear 必填且格式为 2024-2025；无成绩课程聚合列为 null")
    @GetMapping("/yearly-averages")
    public Result<List<CourseAverageVO>> yearlyAverages(YearlyAvgQuery query) {
        return Result.success(gradeService.yearlyAverages(query));
    }

    @Operation(summary = "录分花名册",
            description = "该课程在选/已录分学生与现有成绩；非本人课程 403")
    @GetMapping("/courses/{courseId}/roster")
    public Result<List<GradeEntryRowVO>> roster(@PathVariable Long courseId,
                                                @RequestParam Long instructorId,
                                                @RequestParam(required = false) String academicYear) {
        return Result.success(gradeService.roster(courseId, instructorId, academicYear));
    }

    @Operation(summary = "批量录分",
            description = "幂等覆盖（ON CONFLICT）；去重后逐个重算总学分；items 为空或成绩越界返回 400")
    @PutMapping("/courses/{courseId}/grades")
    public Result<GradeEntryResultVO> enterGrades(@PathVariable Long courseId,
                                                  @RequestParam Long instructorId,
                                                  @RequestBody GradeEntryDTO dto) {
        return Result.success(gradeService.enterGrades(courseId, instructorId, dto));
    }
}

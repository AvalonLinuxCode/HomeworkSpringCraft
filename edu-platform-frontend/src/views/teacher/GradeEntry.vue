<template>
  <div class="page">
    <div class="page-head">
      <h2>录入成绩</h2>
    </div>

    <el-empty v-if="session.instructorId === null" description="请先在顶栏选择演示账号" />

    <template v-else>
      <el-form inline class="search-bar" @submit.prevent>
        <el-form-item label="课程">
          <el-select
            v-model="courseId"
            placeholder="选择课程"
            style="width: 240px"
            @change="onCourseChange"
          >
            <el-option v-for="c in courses" :key="c.id" :label="c.title" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="学年">
          <el-select
            v-model="academicYear"
            placeholder="选择学年"
            clearable
            style="width: 160px"
            @change="onYearChange"
          >
            <el-option v-for="y in years" :key="y" :label="y" :value="y" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="submitting"
            :disabled="!canSubmit"
            @click="submit"
          >
            提交成绩
          </el-button>
        </el-form-item>
      </el-form>

      <el-empty v-if="!courses.length" description="暂无开设课程" />

      <template v-else>
        <p class="label-caps entry-hint">录入 0-100 的百分制成绩，提交后自动重算学生总学分。</p>

        <p v-if="termMissing" class="term-warning">
          <span class="accent-label accent-label--highlight">提示</span>
          该课程未设置学期，无法录入成绩。
        </p>

        <el-table :data="roster" v-loading="loading" border>
          <el-table-column prop="studentNo" label="学号" width="140" />
          <el-table-column prop="name" label="姓名" width="120" />
          <el-table-column prop="className" label="班级" width="150" />
          <el-table-column label="当前成绩" width="110">
            <template #default="{ row }">
              <span v-if="row.currentScore === null" class="label-caps">未录</span>
              <span v-else class="data-value">{{ row.currentScore }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.currentStatus === 'completed' ? 'success' : 'info'">
                {{ enrollmentText(row.currentStatus) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="学分" width="90">
            <template #default="{ row }">
              <span class="data-value">{{ row.credit }}</span>
            </template>
          </el-table-column>
          <el-table-column label="本次录入" width="170">
            <template #default="{ row }">
              <el-input-number
                v-model="scoreInputs[row.studentId]"
                :min="0"
                :max="100"
                :precision="1"
                :step="1"
                size="small"
              />
            </template>
          </el-table-column>
        </el-table>

        <el-empty v-if="!roster.length && !loading" description="该课程暂无选课学生" />

        <div v-if="creditsAfter.length" class="flat-card result-card">
          <h3 class="card-title">学分变化</h3>
          <p class="card-desc">
            本次更新 {{ updatedCount }} 条，跳过 {{ skippedCount }} 条，影响
            {{ creditsAfter.length }} 名学生的总学分。
          </p>
          <el-table :data="creditsAfter" border>
            <el-table-column prop="name" label="姓名" width="160" />
            <el-table-column label="原总学分" width="150">
              <template #default="{ row }">
                <span class="data-value">{{ row.totalCreditsBefore }}</span>
              </template>
            </el-table-column>
            <el-table-column label="新总学分" width="150">
              <template #default="{ row }">
                <span class="data-value">{{ row.totalCreditsAfter }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </template>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { demoApi } from '@/api/demo'
import { teacherApi } from '@/api/teacher'
import { useSessionStore } from '@/stores/session'
import type {
  CreditsVO,
  GradeEntryDTO,
  GradeEntryItem,
  GradeEntryRowVO,
  TeachingCourseVO
} from '@/types'

const session = useSessionStore()

const courses = ref<TeachingCourseVO[]>([])
const years = ref<string[]>([])
const roster = ref<GradeEntryRowVO[]>([])
const scoreInputs = reactive<Record<number, number | null | undefined>>({})

const courseId = ref<number | null>(null)
const academicYear = ref('')
const loading = ref(false)
const submitting = ref(false)

const creditsAfter = ref<CreditsVO[]>([])
const updatedCount = ref(0)
const skippedCount = ref(0)

const selectedCourse = computed(
  () => courses.value.find((course) => course.id === courseId.value) ?? null
)

// 录分 DTO 的 term 参与选课记录唯一键定位，课程未设学期时不能静默兜底为 1，
// 否则可能把成绩写到错误学期的选课行上。
const termMissing = computed(() => {
  const course = selectedCourse.value
  return course !== null && (course.term === null || course.term === undefined)
})
const canSubmit = computed(() => roster.value.length > 0 && !termMissing.value)

function enrollmentText(status: string): string {
  return status === 'completed' ? '已出分' : status === 'dropped' ? '已退选' : '在选'
}

function clearResult() {
  creditsAfter.value = []
  updatedCount.value = 0
  skippedCount.value = 0
}

function resetScoreInputs(rows: GradeEntryRowVO[]) {
  for (const key of Object.keys(scoreInputs)) delete scoreInputs[Number(key)]
  for (const row of rows) scoreInputs[row.studentId] = row.currentScore ?? undefined
}

async function loadRoster() {
  const instructorId = session.instructorId
  if (instructorId === null || courseId.value === null) {
    roster.value = []
    return
  }
  loading.value = true
  try {
    const rows = await teacherApi.roster(courseId.value, instructorId, academicYear.value || undefined)
    roster.value = rows
    resetScoreInputs(rows)
  } catch {
    // client.ts 拦截器已提示，这里只落空态。
    roster.value = []
  } finally {
    loading.value = false
  }
}

async function bootstrap() {
  clearResult()
  const instructorId = session.instructorId
  if (instructorId === null) {
    courses.value = []
    years.value = []
    roster.value = []
    courseId.value = null
    academicYear.value = ''
    return
  }
  loading.value = true
  try {
    const [coursePage, yearList] = await Promise.all([
      teacherApi.courses(instructorId, { pageNum: 1, pageSize: 100 }),
      demoApi.academicYears()
    ])
    courses.value = coursePage.records
    years.value = yearList
    const first = courses.value[0]
    courseId.value = first ? first.id : null
    academicYear.value = first?.academicYear ?? yearList[0] ?? ''
  } catch {
    courses.value = []
    years.value = []
    courseId.value = null
    academicYear.value = ''
  } finally {
    loading.value = false
  }
  if (courseId.value !== null) await loadRoster()
}

function onCourseChange() {
  clearResult()
  const course = selectedCourse.value
  if (course) academicYear.value = course.academicYear ?? academicYear.value
  void loadRoster()
}

function onYearChange() {
  clearResult()
  void loadRoster()
}

async function submit() {
  const instructorId = session.instructorId
  const course = selectedCourse.value
  if (instructorId === null || !course) return
  if (!academicYear.value) {
    ElMessage.warning('请先选择学年')
    return
  }
  const term = course.term
  if (term === null || term === undefined) {
    ElMessage.warning('该课程未设置学期，无法录入成绩')
    return
  }
  const items: GradeEntryItem[] = []
  for (const row of roster.value) {
    const value = scoreInputs[row.studentId]
    if (value === null || value === undefined) continue
    if (value < 0 || value > 100) {
      ElMessage.warning(`「${row.name}」的成绩必须在 0 到 100 之间`)
      return
    }
    items.push({ studentId: row.studentId, score: value })
  }
  if (!items.length) {
    ElMessage.warning('请先录入至少一名学生的成绩')
    return
  }
  submitting.value = true
  try {
    const dto: GradeEntryDTO = {
      academicYear: academicYear.value,
      term,
      items
    }
    const result = await teacherApi.saveGrades(course.id, instructorId, dto)
    updatedCount.value = result.updated
    skippedCount.value = result.skipped
    creditsAfter.value = result.creditsAfter
    ElMessage.success(`成绩已提交：更新 ${result.updated} 条，跳过 ${result.skipped} 条`)
    await loadRoster()
  } catch {
    // client.ts 拦截器已按后端 message 提示，这里不重复弹。
  } finally {
    submitting.value = false
  }
}

onMounted(bootstrap)
watch(() => session.accountId, () => void bootstrap())
</script>

<style scoped>
.page-head {
  margin-bottom: 16px;
}

.search-bar {
  margin-bottom: 8px;
}

.entry-hint {
  margin: 0 0 12px;
}

.term-warning {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 0 0 12px;
  font-weight: var(--font-weight-bold);
}

.result-card {
  margin-top: 24px;
}

.result-card .card-title {
  margin: 0 0 8px;
}

.result-card .card-desc {
  margin: 0 0 16px;
}
</style>

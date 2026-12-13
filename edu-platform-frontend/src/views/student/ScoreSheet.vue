<template>
  <div class="page">
    <div class="page-head">
      <h2>成绩单</h2>
      <el-select
        v-model="academicYear"
        clearable
        placeholder="全部学年"
        style="width: 180px"
        @change="load"
      >
        <el-option v-for="y in years" :key="y" :label="y" :value="y" />
      </el-select>
    </div>

    <el-empty v-if="studentId === null" description="请先在顶栏选择演示账号" />

    <div v-else v-loading="loading">
      <div v-if="sheet" class="summary-grid">
        <div class="flat-card summary-item">
          <span class="label-caps">加权平均</span>
          <span class="data-value summary-value">{{ fmt(sheet.weightedAverage) }}</span>
        </div>
        <div class="flat-card summary-item">
          <span class="label-caps">简单平均</span>
          <span class="data-value summary-value">{{ fmt(sheet.simpleAverage) }}</span>
        </div>
        <div class="flat-card summary-item">
          <span class="label-caps">总学分</span>
          <span class="data-value summary-value">{{ sheet.totalCredits }}</span>
        </div>
        <div class="flat-card summary-item">
          <span class="label-caps">课程数</span>
          <span class="data-value summary-value">{{ sheet.courseCount }}</span>
        </div>
        <div class="flat-card summary-item">
          <span class="label-caps">及格数</span>
          <span class="data-value summary-value">{{ sheet.passCount }}</span>
        </div>
      </div>

      <template v-if="sheet">
        <el-table v-if="sheet.records.length" :data="sheet.records" border>
          <el-table-column prop="courseTitle" label="课程" min-width="180" show-overflow-tooltip />
          <el-table-column prop="credit" label="学分" width="80" />
          <el-table-column label="成绩" width="90">
            <template #default="{ row }">
              <span class="data-value">{{ row.score }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="gradeLevel" label="等级" width="100" />
          <el-table-column label="修读状态" width="100">
            <template #default>
              <el-tag type="success">已修</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="academicYear" label="学年" width="110" />
          <el-table-column prop="term" label="学期" width="80" />
          <el-table-column prop="instructorName" label="讲师" width="110" />
          <el-table-column label="录入时间" width="120">
            <template #default="{ row }">{{ formatDate(row.gradedAt) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="该学年暂无已出成绩的课程" />
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { demoApi } from '@/api/demo'
import { studentApi } from '@/api/student'
import { useSessionStore } from '@/stores/session'
import type { StudentScoreSheetVO } from '@/types'

const session = useSessionStore()
const studentId = computed(() => session.studentId)

const academicYear = ref<string | undefined>(undefined)
const years = ref<string[]>([])
const sheet = ref<StudentScoreSheetVO | null>(null)
const loading = ref(false)

async function load() {
  const id = studentId.value
  if (id === null) {
    sheet.value = null
    return
  }
  loading.value = true
  try {
    sheet.value = await studentApi.scores(id, academicYear.value || undefined)
  } catch {
    // client.ts 拦截器已提示
    sheet.value = null
  } finally {
    loading.value = false
  }
}

function fmt(value: number | null): string {
  return value === null ? '—' : String(value)
}

function formatDate(value: string | null): string {
  return value ? value.slice(0, 10) : '—'
}

watch(
  studentId,
  (id) => {
    if (id === null) {
      sheet.value = null
      return
    }
    load()
  },
  { immediate: true }
)

onMounted(async () => {
  try {
    years.value = await demoApi.academicYears()
  } catch {
    // 学年下拉拿不到不影响成绩主流程
  }
})
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-16);
}
.summary-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--spacing-16);
  margin-bottom: var(--spacing-24);
}
.summary-item {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-8);
}
.summary-value {
  font-size: var(--text-heading-lg);
  line-height: 1;
}
@media (max-width: 900px) {
  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>

<template>
  <div class="page">
    <div class="page-head">
      <h2>课程成绩</h2>
    </div>

    <el-empty v-if="session.instructorId === null" description="请先在顶栏选择演示账号" />

    <template v-else>
      <el-form inline class="search-bar" @submit.prevent>
        <el-form-item label="课程">
          <el-select
            v-model="query.courseId"
            placeholder="选择课程"
            filterable
            style="width: 260px"
            @change="search"
          >
            <el-option v-for="c in courses" :key="c.id" :label="c.title" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="学年">
          <el-select
            v-model="query.academicYear"
            placeholder="全部学年"
            clearable
            style="width: 160px"
            @change="search"
          >
            <el-option v-for="y in years" :key="y" :label="y" :value="y" />
          </el-select>
        </el-form-item>
        <el-form-item label="含未录分">
          <el-switch v-model="query.includeUngraded" @change="search" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" v-loading="loading" border>
        <el-table-column label="名次" width="90">
          <template #default="{ row }">
            <span v-if="row.ranking === null" class="label-caps">—</span>
            <span v-else-if="row.ranking <= 3" class="accent-label accent-label--data">
              {{ row.ranking }}
            </span>
            <span v-else class="label-caps">{{ row.ranking }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="学号" width="140" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column label="成绩" width="140">
          <template #default="{ row }">
            <span v-if="row.score === null" class="label-caps">未录入</span>
            <span v-else class="data-value">{{ row.score }}</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!records.length && !loading" description="该课程暂无成绩数据" />

      <el-pagination
        class="pager"
        layout="total, prev, pager, next, sizes"
        :total="total"
        :current-page="query.pageNum"
        :page-size="query.pageSize"
        :page-sizes="[10, 20, 50]"
        @current-change="onPageChange"
        @size-change="onSizeChange"
      />
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { demoApi } from '@/api/demo'
import { teacherApi } from '@/api/teacher'
import { useSessionStore } from '@/stores/session'
import type { CourseGradeVO, TeachingCourseVO } from '@/types'

const session = useSessionStore()

const courses = ref<TeachingCourseVO[]>([])
const years = ref<string[]>([])
const records = ref<CourseGradeVO[]>([])
const total = ref(0)
const loading = ref(false)

const query = reactive({
  courseId: null as number | null,
  academicYear: '',
  includeUngraded: false,
  pageNum: 1,
  pageSize: 10
})

async function fetchGrades() {
  const instructorId = session.instructorId
  const courseId = query.courseId
  if (instructorId === null || courseId === null) return
  loading.value = true
  try {
    const data = await teacherApi.courseGrades(courseId, instructorId, {
      academicYear: query.academicYear || undefined,
      includeUngraded: query.includeUngraded,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    })
    records.value = data.records
    total.value = data.total
  } catch {
    // client.ts 拦截器已提示，这里不重复弹。
  } finally {
    loading.value = false
  }
}

async function bootstrap() {
  const instructorId = session.instructorId
  // 身份变化时先清空旧数据，避免接口失败后仍展示上一个演示账号的成绩。
  records.value = []
  total.value = 0
  if (instructorId === null) {
    courses.value = []
    years.value = []
    loading.value = false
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
    query.courseId = coursePage.records.length > 0 ? coursePage.records[0].id : null
    query.academicYear = yearList[0] ?? ''
    query.pageNum = 1
  } catch {
    loading.value = false
    return
  }
  if (query.courseId === null) {
    records.value = []
    total.value = 0
    loading.value = false
    return
  }
  await fetchGrades()
}

function search() {
  query.pageNum = 1
  void fetchGrades()
}

function onPageChange(page: number) {
  query.pageNum = page
  void fetchGrades()
}

function onSizeChange(size: number) {
  query.pageSize = size
  query.pageNum = 1
  void fetchGrades()
}

onMounted(bootstrap)
watch(() => session.instructorId, () => void bootstrap())
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-16);
}
.search-bar {
  margin-bottom: var(--spacing-unit);
}
.pager {
  margin-top: var(--spacing-16);
  justify-content: flex-end;
}
</style>

<template>
  <div class="page">
    <div class="page-head">
      <h2>我的选课</h2>
    </div>

    <el-empty v-if="studentId === null" description="请先在顶栏选择演示账号" />

    <template v-else>
      <el-form inline class="search-bar" @submit.prevent>
        <el-form-item label="学年">
          <el-select v-model="query.academicYear" clearable placeholder="全部" style="width: 160px">
            <el-option v-for="y in years" :key="y" :label="y" :value="y" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 140px">
            <el-option label="在选" value="enrolled" />
            <el-option label="已修" value="completed" />
            <el-option label="已退选" value="dropped" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" v-loading="loading" border>
        <el-table-column prop="courseTitle" label="课程" min-width="180" show-overflow-tooltip />
        <el-table-column prop="credit" label="学分" width="80" />
        <el-table-column prop="academicYear" label="学年" width="110" />
        <el-table-column prop="term" label="学期" width="80" />
        <el-table-column prop="instructorName" label="讲师" width="110" />
        <el-table-column prop="schedule" label="上课安排" min-width="130" show-overflow-tooltip />
        <el-table-column label="成绩" width="90">
          <template #default="{ row }">
            <span :class="{ 'data-value': row.score !== null }">{{ row.score ?? '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canDrop(row)" link type="danger" @click="drop(row)">退选</el-button>
            <span v-else>—</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!records.length && !loading" description="暂无选课记录" />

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
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { demoApi } from '@/api/demo'
import { studentApi } from '@/api/student'
import { useSessionStore } from '@/stores/session'
import type { EnrollmentStatus, EnrollmentVO } from '@/types'

const session = useSessionStore()
const studentId = computed(() => session.studentId)

const years = ref<string[]>([])
const records = ref<EnrollmentVO[]>([])
const total = ref(0)
const loading = ref(false)

const query = reactive<{
  academicYear: string | undefined
  status: EnrollmentStatus | undefined
  pageNum: number
  pageSize: number
}>({
  academicYear: undefined,
  status: undefined,
  pageNum: 1,
  pageSize: 10
})

async function load() {
  const id = studentId.value
  if (id === null) {
    records.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const data = await studentApi.enrollments(id, {
      academicYear: query.academicYear || undefined,
      status: query.status || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    })
    records.value = data.records
    total.value = data.total
  } catch {
    // client.ts 拦截器已按后端错误码提示
  } finally {
    loading.value = false
  }
}

async function loadYears() {
  try {
    years.value = await demoApi.academicYears()
  } catch {
    // 学年下拉拿不到不影响主列表
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.academicYear = undefined
  query.status = undefined
  query.pageNum = 1
  load()
}

function onPageChange(page: number) {
  query.pageNum = page
  load()
}

function onSizeChange(size: number) {
  query.pageSize = size
  query.pageNum = 1
  load()
}

function statusText(status: EnrollmentStatus): string {
  if (status === 'completed') return '已修'
  if (status === 'dropped') return '已退选'
  return '在选'
}

function statusTag(status: EnrollmentStatus): 'success' | 'info' | 'warning' {
  if (status === 'completed') return 'success'
  if (status === 'dropped') return 'info'
  return 'warning'
}

function canDrop(row: EnrollmentVO): boolean {
  return row.status === 'enrolled' && row.score === null
}

async function drop(row: EnrollmentVO) {
  const id = studentId.value
  if (id === null) return
  try {
    await ElMessageBox.confirm(`确定退选《${row.courseTitle}》吗？`, '退选确认', {
      type: 'warning',
      confirmButtonText: '退选',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await studentApi.unenroll(row.id, id)
    ElMessage.success('已退选')
    await load()
  } catch {
    // client.ts 拦截器已提示（已有成绩 / 已退选 / 非本人等后端错误码）
  }
}

watch(
  studentId,
  (id) => {
    if (id === null) {
      records.value = []
      total.value = 0
      return
    }
    query.pageNum = 1
    load()
  },
  { immediate: true }
)

onMounted(loadYears)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-16);
}
.search-bar {
  margin-bottom: var(--spacing-8);
}
.pager {
  margin-top: var(--spacing-16);
  justify-content: flex-end;
}
</style>

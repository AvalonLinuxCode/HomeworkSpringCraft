<template>
  <div class="page">
    <div class="page-head">
      <h2>班级排名</h2>
    </div>

    <el-empty v-if="session.instructorId === null" description="请先在顶栏选择演示账号" />

    <template v-else>
      <el-form inline class="search-bar" @submit.prevent>
        <el-form-item label="班级">
          <el-select
            v-model="query.classId"
            placeholder="选择班级"
            style="width: 200px"
            @change="search"
          >
            <el-option v-for="c in classes" :key="c.id" :label="c.name" :value="c.id" />
            <el-option label="未分班" :value="UNASSIGNED" />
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
        <el-table-column label="均分" width="120">
          <template #default="{ row }">
            <span v-if="row.avgScore === null" class="label-caps">—</span>
            <span v-else class="data-value">{{ row.avgScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="课程数" width="110">
          <template #default="{ row }">
            <span class="data-value">{{ row.courseCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="总学分" width="110">
          <template #default="{ row }">
            <span class="data-value">{{ row.totalCredits }}</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!records.length && !loading" description="暂无排名数据" />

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
import { teacherApi, type ClassRankQuery } from '@/api/teacher'
import { useSessionStore } from '@/stores/session'
import type { AdminClassVO, ClassRankVO } from '@/types'

/** 「未分班」在下拉里的哨兵值，落到后端变成 unassigned=true。 */
const UNASSIGNED = -1

const session = useSessionStore()

const classes = ref<AdminClassVO[]>([])
const years = ref<string[]>([])
const records = ref<ClassRankVO[]>([])
const total = ref(0)
const loading = ref(false)

const query = reactive({
  classId: null as number | null,
  academicYear: '',
  pageNum: 1,
  pageSize: 10
})

async function fetchRankings() {
  const instructorId = session.instructorId
  const classId = query.classId
  if (instructorId === null || classId === null) return
  loading.value = true
  try {
    const params: ClassRankQuery = {
      academicYear: query.academicYear || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    }
    if (classId === UNASSIGNED) {
      params.unassigned = true
    } else {
      params.classId = classId
    }
    const data = await teacherApi.classRankings(instructorId, params)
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
  // 身份变化时先清空旧数据，避免接口失败后仍展示上一个演示账号的排名。
  records.value = []
  total.value = 0
  if (instructorId === null) {
    classes.value = []
    years.value = []
    loading.value = false
    return
  }
  loading.value = true
  try {
    const [classList, yearList] = await Promise.all([
      teacherApi.classes(instructorId),
      demoApi.academicYears()
    ])
    classes.value = classList
    years.value = yearList
    query.classId = classList.length > 0 ? classList[0].id : UNASSIGNED
    query.academicYear = yearList[0] ?? ''
    query.pageNum = 1
  } catch {
    loading.value = false
    return
  }
  await fetchRankings()
}

function search() {
  query.pageNum = 1
  void fetchRankings()
}

function onPageChange(page: number) {
  query.pageNum = page
  void fetchRankings()
}

function onSizeChange(size: number) {
  query.pageSize = size
  query.pageNum = 1
  void fetchRankings()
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

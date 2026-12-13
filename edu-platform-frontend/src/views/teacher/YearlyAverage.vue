<template>
  <div class="page">
    <div class="page-head">
      <h2>学年汇总</h2>
    </div>

    <el-empty v-if="session.instructorId === null" description="请先在顶栏选择演示账号" />

    <template v-else>
      <el-form inline class="search-bar" @submit.prevent>
        <el-form-item label="学年">
          <el-select
            v-model="academicYear"
            placeholder="选择学年"
            style="width: 180px"
            @change="load"
          >
            <el-option v-for="y in years" :key="y" :label="y" :value="y" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" v-loading="loading" border>
        <el-table-column prop="title" label="课程" min-width="200" show-overflow-tooltip />
        <el-table-column label="学分" width="100">
          <template #default="{ row }">
            <span class="data-value">{{ row.credit }}</span>
          </template>
        </el-table-column>
        <el-table-column label="平均分" width="120">
          <template #default="{ row }">
            <span v-if="row.avgScore === null" class="label-caps">—</span>
            <span v-else class="data-value">{{ row.avgScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最高分" width="120">
          <template #default="{ row }">
            <span v-if="row.maxScore === null" class="label-caps">—</span>
            <span v-else class="data-value">{{ row.maxScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最低分" width="120">
          <template #default="{ row }">
            <span v-if="row.minScore === null" class="label-caps">—</span>
            <span v-else class="data-value">{{ row.minScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="及格率" width="140">
          <template #default="{ row }">
            <span v-if="row.passRate === null" class="label-caps">—</span>
            <span v-else class="accent-label accent-label--data">{{ row.passRate }}%</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!records.length && !loading" description="该学年暂无课程成绩数据" />
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { demoApi } from '@/api/demo'
import { teacherApi } from '@/api/teacher'
import { useSessionStore } from '@/stores/session'
import type { CourseAverageVO } from '@/types'

const session = useSessionStore()

const years = ref<string[]>([])
const academicYear = ref('')
const records = ref<CourseAverageVO[]>([])
const loading = ref(false)

async function load() {
  const instructorId = session.instructorId
  if (instructorId === null || !academicYear.value) {
    records.value = []
    return
  }
  loading.value = true
  try {
    records.value = await teacherApi.yearlyAverages(instructorId, academicYear.value)
  } catch {
    // client.ts 拦截器已提示，这里不重复弹。
  } finally {
    loading.value = false
  }
}

async function bootstrap() {
  const instructorId = session.instructorId
  // 身份变化时先清空旧数据，避免接口失败后仍展示上一个演示账号的汇总。
  records.value = []
  if (instructorId === null) {
    years.value = []
    academicYear.value = ''
    loading.value = false
    return
  }
  loading.value = true
  try {
    years.value = await demoApi.academicYears()
    academicYear.value = years.value[0] ?? ''
  } catch {
    loading.value = false
    return
  }
  if (!academicYear.value) {
    records.value = []
    loading.value = false
    return
  }
  await load()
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
</style>

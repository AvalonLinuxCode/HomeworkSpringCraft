<template>
  <div class="page">
    <div class="page-head">
      <h2>选课目录</h2>
    </div>

    <el-empty v-if="studentId === null" description="请先在顶栏选择演示账号" />

    <template v-else>
      <el-form inline class="search-bar" @submit.prevent>
        <el-form-item label="关键字">
          <el-input
            v-model="query.keyword"
            placeholder="课程标题"
            clearable
            style="width: 200px"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.categoryId" clearable placeholder="全部" style="width: 160px">
            <el-option v-for="c in flatCategories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" v-loading="loading" border>
        <el-table-column prop="title" label="课程" min-width="180" show-overflow-tooltip />
        <el-table-column prop="instructorName" label="讲师" width="110" />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column prop="credit" label="学分" width="80" />
        <el-table-column prop="academicYear" label="学年" width="110" />
        <el-table-column prop="term" label="学期" width="80" />
        <el-table-column prop="schedule" label="上课安排" min-width="130" show-overflow-tooltip />
        <el-table-column label="价格" width="100">
          <template #default="{ row }">
            <span class="data-value">¥ {{ row.price }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.enrolled ? 'success' : 'info'">
              {{ row.enrolled ? '已选' : '未选' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="!row.enrolled"
              link
              type="primary"
              :loading="enrollingId === row.courseId"
              @click="enroll(row)"
            >
              选课
            </el-button>
            <el-button
              v-else-if="row.enrollmentId !== null"
              link
              type="danger"
              @click="unenroll(row)"
            >
              退选
            </el-button>
            <span v-else>—</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!records.length && !loading" description="暂无可选课程" />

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
import { categoryApi } from '@/api/category'
import { studentApi } from '@/api/student'
import { useSessionStore } from '@/stores/session'
import type { CatalogCourseVO, CategoryVO } from '@/types'

const session = useSessionStore()
const studentId = computed(() => session.studentId)

const records = ref<CatalogCourseVO[]>([])
const total = ref(0)
const loading = ref(false)
const flatCategories = ref<CategoryVO[]>([])
const enrollingId = ref<number | null>(null)

const query = reactive<{
  keyword: string
  categoryId: number | undefined
  pageNum: number
  pageSize: number
}>({
  keyword: '',
  categoryId: undefined,
  pageNum: 1,
  pageSize: 10
})

function flatten(nodes: CategoryVO[]): CategoryVO[] {
  const out: CategoryVO[] = []
  for (const node of nodes) {
    out.push(node)
    if (node.children?.length) out.push(...flatten(node.children))
  }
  return out
}

async function load() {
  const id = studentId.value
  if (id === null) {
    records.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const data = await studentApi.courseCatalog(id, {
      keyword: query.keyword.trim() || undefined,
      categoryId: query.categoryId || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    })
    records.value = data.records
    total.value = data.total
  } catch {
    // client.ts 拦截器已提示
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    flatCategories.value = flatten(await categoryApi.tree())
  } catch {
    // 分类下拉拿不到不影响选课主流程
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.categoryId = undefined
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

async function enroll(row: CatalogCourseVO) {
  const id = studentId.value
  if (id === null) return
  enrollingId.value = row.courseId
  try {
    await studentApi.enroll({ studentId: id, courseId: row.courseId })
    ElMessage.success('选课成功')
    await load()
  } catch {
    // client.ts 拦截器已提示（重复选课 / 未开放选课 / 未设置学年等后端错误码）
  } finally {
    enrollingId.value = null
  }
}

async function unenroll(row: CatalogCourseVO) {
  const id = studentId.value
  const enrollmentId = row.enrollmentId
  if (id === null || enrollmentId === null) return
  try {
    await ElMessageBox.confirm(`确定退选《${row.title}》吗？`, '退选确认', {
      type: 'warning',
      confirmButtonText: '退选',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await studentApi.unenroll(enrollmentId, id)
    ElMessage.success('已退选')
    await load()
  } catch {
    // client.ts 拦截器已提示（已有成绩无法退选等后端错误码）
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

onMounted(loadCategories)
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

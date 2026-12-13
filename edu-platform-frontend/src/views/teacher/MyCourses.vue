<template>
  <div class="page">
    <div class="page-head">
      <h2>我的课程</h2>
      <el-button type="primary" @click="openCreate">开设课程</el-button>
    </div>

    <el-empty v-if="session.instructorId === null" description="请先在顶栏选择演示账号" />

    <template v-else>
      <el-form inline class="search-bar" @submit.prevent>
        <el-form-item label="状态">
          <el-select
            v-model="query.status"
            clearable
            placeholder="全部"
            style="width: 140px"
            @change="search"
          >
            <el-option label="草稿" value="draft" />
            <el-option label="已上架" value="published" />
            <el-option label="已归档" value="archived" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" v-loading="loading" border>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="课程" min-width="180" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column label="学分" width="90">
          <template #default="{ row }">
            <span class="data-value">{{ row.credit }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="academicYear" label="学年" width="120" />
        <el-table-column label="学期" width="90">
          <template #default="{ row }">{{ termText(row.term) }}</template>
        </el-table-column>
        <el-table-column prop="schedule" label="上课时间" min-width="140" show-overflow-tooltip />
        <el-table-column label="选课 / 已录分" width="130">
          <template #default="{ row }">
            <span class="data-value">{{ row.enrolledCount }}</span>
            <span> / {{ row.gradedCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="均分" width="90">
          <template #default="{ row }">
            <span v-if="row.avgScore === null" class="label-caps">—</span>
            <span v-else class="data-value">{{ row.avgScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'published'"
              link
              type="danger"
              @click="cancel(row)"
            >
              取消开课
            </el-button>
            <span v-else class="label-caps">—</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!records.length && !loading" description="暂无课程" />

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

      <el-dialog v-model="dialogVisible" title="开设课程" width="640px">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
          <el-form-item label="标题" prop="title">
            <el-input v-model="form.title" maxlength="200" />
          </el-form-item>
          <el-form-item label="简介">
            <el-input v-model="form.description" type="textarea" :rows="2" maxlength="500" />
          </el-form-item>
          <el-form-item label="价格" prop="price">
            <el-input-number v-model="form.price" :min="0" :precision="2" :step="10" />
          </el-form-item>
          <el-form-item label="学分" prop="credit">
            <el-input-number v-model="form.credit" :min="0.5" :max="10" :precision="1" :step="0.5" />
          </el-form-item>
          <el-form-item label="学年" prop="academicYear">
            <el-select
              v-model="form.academicYear"
              filterable
              allow-create
              default-first-option
              placeholder="如 2024-2025"
              style="width: 100%"
            >
              <el-option v-for="y in years" :key="y" :label="y" :value="y" />
            </el-select>
          </el-form-item>
          <el-form-item label="学期" prop="term">
            <el-select v-model="form.term" style="width: 100%">
              <el-option label="上学期" :value="1" />
              <el-option label="下学期" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="上课时间">
            <el-input v-model="form.schedule" maxlength="120" placeholder="如 周一 3-4 节" />
          </el-form-item>
          <el-form-item label="分类">
            <el-select v-model="form.categoryId" clearable placeholder="未分类" style="width: 100%">
              <el-option v-for="c in flatCategories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="标签">
            <el-select
              v-model="form.tags"
              multiple
              filterable
              allow-create
              default-first-option
              placeholder="输入后回车新增"
              style="width: 100%"
            />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="save">保存</el-button>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { categoryApi } from '@/api/category'
import { demoApi } from '@/api/demo'
import { teacherApi, type TeacherCourseQuery } from '@/api/teacher'
import { useSessionStore } from '@/stores/session'
import type { CategoryVO, TeacherCourseDTO, TeachingCourseVO } from '@/types'

const session = useSessionStore()

const records = ref<TeachingCourseVO[]>([])
const total = ref(0)
const loading = ref(false)
const years = ref<string[]>([])
const flatCategories = ref<CategoryVO[]>([])

const query = reactive({
  status: undefined as string | undefined,
  pageNum: 1,
  pageSize: 10
})

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<TeacherCourseDTO>({
  instructorId: 0,
  title: '',
  description: '',
  price: 0,
  credit: 1,
  academicYear: '',
  term: 1,
  schedule: '',
  categoryId: null,
  coverImage: null,
  tags: []
})

const rules: FormRules = {
  title: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
  price: [{ required: true, message: '请填写价格', trigger: 'blur' }],
  credit: [{ required: true, message: '请填写学分', trigger: 'blur' }],
  academicYear: [
    { required: true, message: '请选择或填写学年', trigger: 'change' },
    { pattern: /^\d{4}-\d{4}$/, message: '学年格式应为 2024-2025', trigger: 'change' }
  ],
  term: [{ required: true, message: '请选择学期', trigger: 'change' }]
}

function flatten(nodes: CategoryVO[]): CategoryVO[] {
  const out: CategoryVO[] = []
  for (const node of nodes) {
    out.push(node)
    if (node.children?.length) out.push(...flatten(node.children))
  }
  return out
}

function statusText(status: string): string {
  return status === 'published' ? '已上架' : status === 'archived' ? '已归档' : '草稿'
}

function statusTag(status: string): 'success' | 'info' | 'warning' {
  return status === 'published' ? 'success' : status === 'archived' ? 'info' : 'warning'
}

function termText(term: number | null): string {
  return term === 1 ? '上学期' : term === 2 ? '下学期' : '—'
}

async function load() {
  const instructorId = session.instructorId
  if (instructorId === null) {
    records.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const params: TeacherCourseQuery = {
      status: query.status || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    }
    const data = await teacherApi.courses(instructorId, params)
    records.value = data.records
    total.value = data.total
  } catch {
    // client.ts 拦截器已提示，这里只落空态。
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function bootstrap() {
  if (session.instructorId === null) {
    records.value = []
    total.value = 0
    years.value = []
    flatCategories.value = []
    return
  }
  try {
    const [yearList, tree] = await Promise.all([demoApi.academicYears(), categoryApi.tree()])
    years.value = yearList
    flatCategories.value = flatten(tree)
  } catch {
    // 下拉数据缺失不阻断列表；拦截器已提示。
    years.value = []
    flatCategories.value = []
  }
  query.pageNum = 1
  await load()
}

function search() {
  query.pageNum = 1
  void load()
}

function onPageChange(page: number) {
  query.pageNum = page
  void load()
}

function onSizeChange(size: number) {
  query.pageSize = size
  query.pageNum = 1
  void load()
}

function openCreate() {
  const instructorId = session.instructorId
  if (instructorId === null) return
  Object.assign(form, {
    instructorId,
    title: '',
    description: '',
    price: 0,
    credit: 1,
    academicYear: years.value[0] ?? '',
    term: 1,
    schedule: '',
    categoryId: null,
    coverImage: null,
    tags: []
  })
  dialogVisible.value = true
}

async function save() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    const instructorId = session.instructorId
    if (instructorId === null) return
    saving.value = true
    try {
      const payload: TeacherCourseDTO = {
        instructorId,
        title: form.title.trim(),
        description: form.description?.trim() || null,
        price: Number(form.price),
        credit: Number(form.credit),
        academicYear: form.academicYear,
        term: form.term,
        schedule: form.schedule?.trim() || null,
        categoryId: form.categoryId ?? null,
        coverImage: form.coverImage ?? null,
        tags: form.tags ?? []
      }
      await teacherApi.createCourse(payload)
      ElMessage.success('开课成功，课程已保存为草稿')
      dialogVisible.value = false
      query.pageNum = 1
      await load()
    } catch {
      // client.ts 拦截器已提示，这里不重复弹。
    } finally {
      saving.value = false
    }
  })
}

async function cancel(row: TeachingCourseVO) {
  const instructorId = session.instructorId
  if (instructorId === null) return
  try {
    await ElMessageBox.confirm(`确定取消「${row.title}」的开课吗？取消后课程将归档。`, '取消开课', {
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await teacherApi.cancelCourse(row.id, instructorId)
    ElMessage.success('已取消开课')
    await load()
  } catch (error) {
    // 后端按错误码返回明确文案（403 非本人 / 400 状态不允许 / 404 不存在），
    // client.ts 拦截器已统一弹出，这里只对 404 做列表兜底刷新，避免重复弹提示。
    if ((error as { response?: { status?: number } })?.response?.status === 404) {
      await load()
    }
  }
}

onMounted(bootstrap)
watch(() => session.accountId, () => void bootstrap())
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.search-bar {
  margin-bottom: 8px;
}

.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>

<template>
  <div class="page">
    <div class="page-head">
      <h2>学生管理</h2>
      <el-button type="primary" @click="openCreate">新增学生</el-button>
    </div>

    <el-form inline class="search-bar" @submit.prevent>
      <el-form-item label="关键字">
        <el-input
          v-model="query.keyword"
          placeholder="学号 / 姓名 / 用户名"
          clearable
          @keyup.enter="search"
        />
      </el-form-item>
      <el-form-item label="班级">
        <el-select v-model="query.classId" clearable filterable placeholder="全部" style="width: 200px">
          <el-option v-for="item in classes" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="入学年份">
        <el-input-number
          v-model="query.enrollmentYear"
          :min="1949"
          :max="2999"
          :controls="false"
          placeholder="如 2024"
          style="width: 130px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="records" v-loading="loading" border>
      <el-table-column prop="studentNo" label="学号" width="130" />
      <el-table-column prop="name" label="姓名" width="110" />
      <el-table-column label="性别" width="80">
        <template #default="{ row }">{{ row.gender || '—' }}</template>
      </el-table-column>
      <el-table-column label="班级" width="160">
        <template #default="{ row }">{{ row.className || '未分班' }}</template>
      </el-table-column>
      <el-table-column prop="enrollmentYear" label="入学年份" width="100" />
      <el-table-column label="登录账号" width="130">
        <template #default="{ row }">{{ row.username || '未开通' }}</template>
      </el-table-column>
      <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
      <el-table-column prop="phone" label="手机" width="130" />
      <el-table-column label="已修学分" width="100">
        <template #default="{ row }"><span class="data-value">{{ row.totalCredits }}</span></template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!records.length && !loading" description="暂无学生数据" />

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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑学生' : '新增学生'" width="620px">
      <div v-if="editingId" class="form-tip">
        编辑时登录账号与初始密码不可修改。
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="学号" prop="studentNo">
          <el-input v-model="form.studentNo" maxlength="32" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" maxlength="50" />
        </el-form-item>
        <el-form-item label="性别">
          <el-select v-model="form.gender" clearable placeholder="未填写" style="width: 160px">
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级">
          <el-select v-model="form.classId" clearable filterable placeholder="未分班" style="width: 100%">
            <el-option v-for="item in classes" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="入学年份">
          <el-input-number
            v-model="form.enrollmentYear"
            :min="1949"
            :max="2999"
            :controls="false"
            placeholder="如 2024"
            style="width: 160px"
          />
        </el-form-item>
        <el-form-item label="手机">
          <el-input v-model="form.phone" maxlength="20" />
        </el-form-item>
        <el-form-item label="登录账号">
          <el-input
            v-model="form.username"
            maxlength="50"
            :disabled="editingId !== null"
            placeholder="留空则不创建登录账号"
          />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" maxlength="100" placeholder="可选" />
        </el-form-item>
        <el-form-item label="初始密码">
          <el-input
            v-model="form.initialPassword"
            type="password"
            show-password
            autocomplete="new-password"
            :disabled="editingId !== null"
            placeholder="可选，账号开通时的初始密码"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { adminClassApi, adminStudentApi } from '@/api/adminExtra'
import type { AdminClassVO, StudentDTO, StudentQuery, StudentVO } from '@/types'

interface StudentFilter {
  keyword: string
  classId: number | null
  // ElInputNumber 清空时 emit undefined，故筛选项用 undefined 而非 null。
  enrollmentYear: number | undefined
  pageNum: number
  pageSize: number
}

const records = ref<StudentVO[]>([])
const classes = ref<AdminClassVO[]>([])
const total = ref(0)
const loading = ref(false)

const query = reactive<StudentFilter>({
  keyword: '',
  classId: null,
  enrollmentYear: undefined,
  pageNum: 1,
  pageSize: 10
})

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const form = reactive<StudentDTO>({
  studentNo: '',
  name: '',
  gender: null,
  classId: null,
  enrollmentYear: null,
  phone: '',
  username: '',
  email: '',
  initialPassword: ''
})

const rules: FormRules = {
  studentNo: [{ required: true, message: '学号不能为空', trigger: 'blur' }],
  name: [{ required: true, message: '姓名不能为空', trigger: 'blur' }]
}

async function loadClasses() {
  try {
    classes.value = await adminClassApi.list()
  } catch {
    // client.ts 拦截器已提示，这里只负责不中断页面
  }
}

async function load() {
  loading.value = true
  try {
    const params: StudentQuery = {
      keyword: query.keyword.trim() || undefined,
      classId: query.classId ?? undefined,
      enrollmentYear: query.enrollmentYear ?? undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize
    }
    const data = await adminStudentApi.page(params)
    records.value = data.records
    total.value = data.total
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.classId = null
  query.enrollmentYear = undefined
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

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    studentNo: '',
    name: '',
    gender: null,
    classId: null,
    enrollmentYear: null,
    phone: '',
    username: '',
    email: '',
    initialPassword: ''
  })
  dialogVisible.value = true
}

function openEdit(row: StudentVO) {
  editingId.value = row.id
  Object.assign(form, {
    studentNo: row.studentNo,
    name: row.name,
    gender: row.gender,
    classId: row.classId,
    enrollmentYear: row.enrollmentYear,
    phone: row.phone ?? '',
    username: row.username ?? '',
    email: row.email ?? '',
    initialPassword: ''
  })
  dialogVisible.value = true
}

function buildPayload(): StudentDTO {
  return {
    studentNo: form.studentNo.trim(),
    name: form.name.trim(),
    gender: form.gender || null,
    classId: form.classId ?? null,
    enrollmentYear: form.enrollmentYear ?? null,
    phone: form.phone?.trim() || null,
    // 编辑只同步邮箱；登录账号仅在新增时创建，避免对已有账号重复开户。
    username: editingId.value === null ? form.username?.trim() || null : null,
    // 留空时不传该字段（undefined 会被 JSON 省略），避免把既有邮箱清空。
    email: form.email?.trim() || undefined,
    initialPassword: editingId.value === null ? form.initialPassword?.trim() || null : null
  }
}

async function save() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = buildPayload()
      if (editingId.value) {
        await adminStudentApi.update(editingId.value, payload)
        ElMessage.success('更新成功')
      } else {
        await adminStudentApi.create(payload)
        ElMessage.success('创建成功')
      }
      dialogVisible.value = false
      load()
    } catch {
      // 拦截器已提示
    } finally {
      saving.value = false
    }
  })
}

async function remove(row: StudentVO) {
  try {
    await ElMessageBox.confirm(`确定删除学生「${row.name}（${row.studentNo}）」吗？`, '提示', {
      type: 'warning'
    })
  } catch {
    return // 用户点了取消，不是错误
  }
  try {
    await adminStudentApi.remove(row.id)
    ElMessage.success('删除成功')
    if (records.value.length === 1 && query.pageNum > 1) {
      query.pageNum -= 1
    }
    load()
  } catch {
    // 拦截器已提示
  }
}

onMounted(async () => {
  await Promise.all([loadClasses(), load()])
})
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
.form-tip {
  margin-bottom: 12px;
  font-size: 12px;
  line-height: 1.4;
}
</style>

<template>
  <div class="page">
    <div class="page-head">
      <h2>班级管理</h2>
      <el-button type="primary" @click="openCreate">新增班级</el-button>
    </div>

    <el-table :data="records" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="班级名称" min-width="180" show-overflow-tooltip />
      <el-table-column prop="gradeYear" label="入学年份" width="110" />
      <el-table-column prop="major" label="专业" min-width="180" show-overflow-tooltip />
      <el-table-column label="班主任" width="140">
        <template #default="{ row }">{{ row.headTeacherName || '未指定' }}</template>
      </el-table-column>
      <el-table-column label="学生数" width="100">
        <template #default="{ row }"><span class="data-value">{{ row.studentCount }}</span></template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!records.length && !loading" description="暂无班级，新增一个吧" />

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑班级' : '新增班级'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="班级名称" prop="name">
          <el-input v-model="form.name" maxlength="100" />
        </el-form-item>
        <el-form-item label="入学年份">
          <el-input-number
            v-model="form.gradeYear"
            :min="1949"
            :max="2999"
            :controls="false"
            placeholder="如 2024"
            style="width: 160px"
          />
        </el-form-item>
        <el-form-item label="专业">
          <el-input v-model="form.major" maxlength="100" />
        </el-form-item>
        <el-form-item label="班主任">
          <el-select v-model="form.headTeacherId" clearable filterable placeholder="未指定" style="width: 100%">
            <el-option v-for="item in instructors" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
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
import { adminClassApi } from '@/api/adminExtra'
import { instructorApi } from '@/api/instructor'
import type { AdminClassDTO, AdminClassVO, InstructorVO } from '@/types'

const records = ref<AdminClassVO[]>([])
const instructors = ref<InstructorVO[]>([])
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const form = reactive<AdminClassDTO>({
  name: '',
  gradeYear: null,
  major: '',
  headTeacherId: null
})

const rules: FormRules = {
  name: [{ required: true, message: '班级名称不能为空', trigger: 'blur' }]
}

async function loadInstructors() {
  try {
    // 服务端 pageSize 上限 100；班级数量与讲师规模同量级，演示态足够。
    const data = await instructorApi.page({ pageNum: 1, pageSize: 100 })
    instructors.value = data.records
  } catch {
    // client.ts 拦截器已提示，这里只负责不中断页面
  }
}

async function load() {
  loading.value = true
  try {
    records.value = await adminClassApi.list()
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { name: '', gradeYear: null, major: '', headTeacherId: null })
  dialogVisible.value = true
}

function openEdit(row: AdminClassVO) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    gradeYear: row.gradeYear,
    major: row.major ?? '',
    headTeacherId: row.headTeacherId
  })
  dialogVisible.value = true
}

function buildPayload(): AdminClassDTO {
  return {
    name: form.name.trim(),
    gradeYear: form.gradeYear ?? null,
    major: form.major?.trim() || null,
    headTeacherId: form.headTeacherId ?? null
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
        await adminClassApi.update(editingId.value, payload)
        ElMessage.success('更新成功')
      } else {
        await adminClassApi.create(payload)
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

async function remove(row: AdminClassVO) {
  try {
    await ElMessageBox.confirm(
      `确定删除班级「${row.name}」吗？删除后该班学生将变为未分班。`,
      '提示',
      { type: 'warning' }
    )
  } catch {
    return // 用户点了取消，不是错误
  }
  try {
    await adminClassApi.remove(row.id)
    ElMessage.success('删除成功')
    load()
  } catch {
    // 拦截器已提示
  }
}

onMounted(async () => {
  await Promise.all([loadInstructors(), load()])
})
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
</style>

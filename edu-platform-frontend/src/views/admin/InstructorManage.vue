<template>
  <div class="page">
    <div class="page-head">
      <h2>教师管理</h2>
      <el-button type="primary" @click="openCreate">新增教师</el-button>
    </div>

    <el-form inline class="search-bar" @submit.prevent>
      <el-form-item label="姓名">
        <el-input v-model="keyword" placeholder="按姓名搜索" clearable @keyup.enter="load" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="records" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="姓名" width="140" />
      <el-table-column prop="title" label="职称" width="180" />
      <el-table-column prop="description" label="简介" show-overflow-tooltip />
      <el-table-column label="账号 ID" width="100">
        <template #default="{ row }">{{ row.userId ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="账号状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.userId ? 'success' : 'info'">
            {{ row.userId ? '已开通' : '未开通' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="200" />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      class="pager"
      layout="total, prev, pager, next, sizes"
      :total="total"
      :current-page="pageNum"
      :page-size="pageSize"
      :page-sizes="[10, 20, 50]"
      @current-change="onPageChange"
      @size-change="onSizeChange"
    />

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑教师' : '新增教师'" width="560px">
      <div v-if="editingId" class="form-tip">
        编辑仅同步邮箱；登录用户名与初始密码仅在新增教师时设置。
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" maxlength="50" />
        </el-form-item>
        <el-form-item label="职称">
          <el-input v-model="form.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="头像 URL">
          <el-input v-model="form.avatar" maxlength="255" />
        </el-form-item>
        <el-form-item label="登录用户名">
          <el-input
            v-model="form.username"
            maxlength="50"
            :disabled="editingId !== null"
            placeholder="留空则不创建教师账号"
          />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" maxlength="100" placeholder="留空表示不修改邮箱" />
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
        <el-form-item label="简介">
          <el-input v-model="form.description" type="textarea" :rows="3" />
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
import { instructorApi } from '@/api/instructor'
import type { InstructorDTO, InstructorVO } from '@/types'

const records = ref<InstructorVO[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<InstructorDTO>({
  name: '',
  title: '',
  avatar: '',
  description: '',
  username: '',
  email: '',
  initialPassword: ''
})
const rules: FormRules = {
  name: [{ required: true, message: '姓名不能为空', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const data = await instructorApi.page({
      keyword: keyword.value || undefined,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    records.value = data.records
    total.value = data.total
  } catch {
    // client.ts 拦截器已经弹过提示，这里只负责别再抛出去
  } finally {
    loading.value = false
  }
}

function reset() {
  keyword.value = ''
  pageNum.value = 1
  load()
}

function onPageChange(page: number) {
  pageNum.value = page
  load()
}

function onSizeChange(size: number) {
  pageSize.value = size
  pageNum.value = 1
  load()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    name: '',
    title: '',
    avatar: '',
    description: '',
    username: '',
    email: '',
    initialPassword: ''
  })
  dialogVisible.value = true
}

function openEdit(row: InstructorVO) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    title: row.title ?? '',
    avatar: row.avatar ?? '',
    description: row.description ?? '',
    // InstructorVO 不返回账号/邮箱；编辑时留空表示不修改，初始密码仅在新增时设置。
    username: '',
    email: '',
    initialPassword: ''
  })
  dialogVisible.value = true
}

async function save() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload: InstructorDTO = {
        name: form.name,
        avatar: form.avatar || null,
        title: form.title || null,
        description: form.description || null,
        // 新增时按需开通教师账号；编辑只同步邮箱，绝不上送密码。
        username: editingId.value === null ? form.username?.trim() || null : null,
        // 留空时不传该字段（undefined 会被 JSON 省略），避免编辑把既有邮箱清空。
        email: form.email?.trim() || undefined,
        initialPassword: editingId.value === null ? form.initialPassword?.trim() || null : null
      }
      if (editingId.value) {
        await instructorApi.update(editingId.value, payload)
        ElMessage.success('更新成功')
      } else {
        await instructorApi.create(payload)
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

async function remove(row: InstructorVO) {
  try {
    await ElMessageBox.confirm(`确定删除讲师「${row.name}」吗？`, '提示', { type: 'warning' })
  } catch {
    return // 用户点了取消，不是错误
  }
  try {
    await instructorApi.remove(row.id)
    ElMessage.success('删除成功')
    if (records.value.length === 1 && pageNum.value > 1) {
      pageNum.value -= 1
    }
    load()
  } catch {
    // 拦截器已提示
  }
}

onMounted(load)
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
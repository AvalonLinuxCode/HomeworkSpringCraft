<template>
  <div class="page">
    <div class="page-head">
      <h2>轮播管理</h2>
      <el-button type="primary" @click="openCreate">新增轮播</el-button>
    </div>

    <el-table :data="records" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="title" label="主标题" min-width="160" show-overflow-tooltip />
      <el-table-column prop="subtitle" label="副标题" min-width="200" show-overflow-tooltip />
      <el-table-column prop="linkUrl" label="跳转链接" width="150">
        <template #default="{ row }">{{ row.linkUrl || '—' }}</template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!records.length && !loading" description="暂无轮播，新增一条吧" />

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="主标题" prop="title">
          <el-input v-model="form.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="副标题">
          <el-input v-model="form.subtitle" maxlength="200" />
        </el-form-item>
        <el-form-item label="跳转链接" prop="linkUrl">
          <el-input v-model="form.linkUrl" placeholder="站内相对路径，如 /courses；留空则不可点击" maxlength="255" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { bannerApi } from '@/api/banner'
import type { BannerDTO, BannerVO } from '@/types'

const records = ref<BannerVO[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<BannerDTO>({ title: '', subtitle: '', linkUrl: '', sortOrder: 0, enabled: true })

// 与服务端同规则：只允许站内相对路径，挡掉 //协议相对与 javascript: 伪协议
function validateLink(_rule: unknown, value: string, callback: (error?: Error) => void) {
  const link = (value ?? '').trim()
  if (!link || (link.startsWith('/') && !link.startsWith('//'))) {
    callback()
  } else {
    callback(new Error('必须是站内相对路径（如 /courses），留空表示不可点击'))
  }
}

const rules: FormRules = {
  title: [{ required: true, message: '主标题不能为空', trigger: 'blur' }],
  linkUrl: [{ validator: validateLink, trigger: 'blur' }]
}

const dialogTitle = computed(() => (editingId.value ? '编辑轮播' : '新增轮播'))

async function load() {
  loading.value = true
  try {
    records.value = await bannerApi.adminList()
  } catch {
    // client.ts 拦截器已经弹过提示，这里只负责别再抛出去
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { title: '', subtitle: '', linkUrl: '', sortOrder: 0, enabled: true })
  dialogVisible.value = true
}

function openEdit(row: BannerVO) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title,
    subtitle: row.subtitle ?? '',
    linkUrl: row.linkUrl ?? '',
    sortOrder: row.sortOrder ?? 0,
    enabled: row.enabled
  })
  dialogVisible.value = true
}

async function save() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload: BannerDTO = {
        title: form.title,
        subtitle: form.subtitle?.trim() || null,
        linkUrl: form.linkUrl?.trim() || null,
        sortOrder: form.sortOrder ?? 0,
        enabled: form.enabled ?? true
      }
      if (editingId.value) {
        await bannerApi.update(editingId.value, payload)
        ElMessage.success('更新成功')
      } else {
        await bannerApi.create(payload)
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

async function remove(row: BannerVO) {
  try {
    await ElMessageBox.confirm(`确定删除轮播「${row.title}」吗？`, '提示', { type: 'warning' })
  } catch {
    return // 用户点了取消，不是错误
  }
  try {
    await bannerApi.remove(row.id)
    ElMessage.success('删除成功')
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
</style>

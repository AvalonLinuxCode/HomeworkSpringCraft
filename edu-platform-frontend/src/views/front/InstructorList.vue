<template>
  <div v-loading="loading">
    <h2 class="title">讲师列表</h2>
    <el-row :gutter="16">
      <el-col v-for="ins in instructors" :key="ins.id" :xs="24" :sm="12" :md="8">
        <router-link :to="`/instructors/${ins.id}`" class="card-link">
          <el-card class="ins-card">
            <el-avatar :size="64">{{ ins.name.slice(0, 1) }}</el-avatar>
            <h3>{{ ins.name }}</h3>
            <p class="title-text">{{ ins.title || '讲师' }}</p>
            <p class="desc">{{ ins.description || '暂无简介' }}</p>
          </el-card>
        </router-link>
      </el-col>
    </el-row>
    <el-empty v-if="!instructors.length && !loading" description="暂无讲师" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { instructorApi } from '@/api/instructor'
import type { InstructorVO } from '@/types'

const instructors = ref<InstructorVO[]>([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    instructors.value = await instructorApi.listAll()
  } catch {
    // client.ts 拦截器已经弹过提示，这里只负责别再抛出去
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.title {
  font-size: 40px;
  line-height: 1.1;
  letter-spacing: -0.02em;
  font-weight: 900;
  margin: 0 0 32px;
}
.ins-card {
  height: 100%;
}
.ins-card h3 {
  margin: 16px 0 8px;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.2;
}
/* 职称 = 次级强调赭色 */
.title-text {
  color: #b45700;
  font-size: 14px;
  font-weight: 700;
  margin: 0 0 16px;
}
.desc {
  color: #000000;
  font-size: 14px;
  line-height: 1.6;
  margin: 0;
}
</style>
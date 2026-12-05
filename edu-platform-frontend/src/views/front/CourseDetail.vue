<template>
  <div v-loading="loading">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/courses' }">课程</el-breadcrumb-item>
      <el-breadcrumb-item>{{ course?.title || '详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <el-card v-if="course">
      <div class="detail-head">
        <div class="cover">{{ course.title.slice(0, 1) }}</div>
        <div class="meta">
          <h1>{{ course.title }}</h1>
          <p class="desc">{{ course.description || '暂无简介' }}</p>
          <div class="tags">
            <el-tag v-for="tag in course.tags" :key="tag" size="small" class="tag">{{ tag }}</el-tag>
          </div>
          <div class="info-grid">
            <div><span class="label">讲师：</span>{{ course.instructorName || '未指定' }}</div>
            <div><span class="label">分类：</span>{{ course.categoryName || '未归类' }}</div>
            <div><span class="label">状态：</span>{{ statusText(course.status) }}</div>
            <div class="price">¥ {{ course.price }}</div>
          </div>
        </div>
      </div>

      <el-divider />
      <h2 class="section-title">课程详情</h2>
      <pre class="details">{{ prettyDetails }}</pre>
    </el-card>

    <el-empty v-else-if="!loading" description="课程不存在或已下架" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { courseApi } from '@/api/course'
import type { CourseDetailVO } from '@/types'

const route = useRoute()
const course = ref<CourseDetailVO | null>(null)
const loading = ref(false)

const prettyDetails = computed(() => {
  if (!course.value?.details) return '暂无详细内容'
  try {
    return JSON.stringify(JSON.parse(course.value.details), null, 2)
  } catch {
    return course.value.details
  }
})

function statusText(status: string) {
  return status === 'published' ? '已上架' : status === 'archived' ? '已归档' : '草稿'
}

async function load() {
  const id = Number(route.params.id)
  if (!id) return
  loading.value = true
  try {
    course.value = await courseApi.frontGetById(id)
  } catch {
    course.value = null
  } finally {
    loading.value = false
  }
}

watch(() => route.params.id, load)
onMounted(load)
</script>

<style scoped>
.crumb {
  margin-bottom: 24px;
}
.detail-head {
  display: flex;
  gap: 32px;
}
/* 详情页封面：单色黑块、直角（无渐变） */
.cover {
  width: 224px;
  height: 152px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 64px;
  font-weight: 900;
  line-height: 1.05;
  color: #ffffff;
  background: #000000;
}
.meta h1 {
  margin: 0 0 8px;
  font-size: 40px;
  line-height: 1.1;
  letter-spacing: -0.02em;
  font-weight: 900;
}
.desc {
  color: #000000;
  font-size: 18px;
  line-height: 1.6;
  margin: 0 0 16px;
}
.tags {
  margin-bottom: 16px;
}
.tag {
  margin-right: 8px;
}
.info-grid {
  display: flex;
  gap: 32px;
  flex-wrap: wrap;
  color: #000000;
  font-size: 16px;
  line-height: 1.6;
}
/* 眉题标签：12/700/0.12em —— 层级靠字重，不靠灰色 */
.label {
  display: block;
  color: #000000;
  font-size: 12px;
  font-weight: 700;
  line-height: 1.4;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}
.price {
  font-size: 24px;
  line-height: 1.2;
  align-self: flex-end;
}
.section-title {
  font-size: 24px;
  line-height: 1.2;
  letter-spacing: -0.01em;
  font-weight: 700;
  margin: 0 0 16px;
}
.details {
  background: #ffffff;
  border: 2px solid #000000;
  padding: 32px;
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 14px;
  line-height: 1.6;
  color: #000000;
  margin: 0;
}
</style>
<template>
  <div v-loading="loading">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/instructors' }">讲师</el-breadcrumb-item>
      <el-breadcrumb-item>{{ instructor?.name || '详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <el-card v-if="instructor">
      <div class="head">
        <el-avatar :size="88">{{ instructor.name.slice(0, 1) }}</el-avatar>
        <div class="meta">
          <h1>{{ instructor.name }}</h1>
          <p class="title-text">{{ instructor.title || '讲师' }}</p>
          <p class="desc">{{ instructor.description || '暂无简介' }}</p>
        </div>
      </div>
    </el-card>

    <section v-if="instructor" class="section">
      <h2 class="section-title">所授课程</h2>
      <el-row :gutter="16">
        <el-col v-for="course in courses" :key="course.id" :xs="24" :sm="12" :md="8">
          <router-link :to="`/courses/${course.id}`" class="card-link">
            <el-card class="course-card">
              <div class="cover">{{ course.title.slice(0, 1) }}</div>
              <h3 class="card-title">{{ course.title }}</h3>
              <p class="card-desc">{{ course.description || '暂无简介' }}</p>
              <div class="card-meta">
                <span>{{ course.categoryName || '未分类' }}</span>
                <span class="price">¥ {{ course.price }}</span>
              </div>
            </el-card>
          </router-link>
        </el-col>
      </el-row>
      <el-empty v-if="!courses.length && !loading" description="暂无已上架课程" />
    </section>

    <el-empty v-else-if="!loading" description="讲师不存在" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { instructorApi } from '@/api/instructor'
import type { CourseVO, InstructorVO } from '@/types'

const route = useRoute()
const instructor = ref<InstructorVO | null>(null)
const courses = ref<CourseVO[]>([])
const loading = ref(false)

async function load() {
  const id = Number(route.params.id)
  if (!id) return
  loading.value = true
  instructor.value = null
  courses.value = []
  try {
    instructor.value = await instructorApi.frontGetById(id)
  } catch {
    // 拦截器已提示；讲师取不到才按「不存在」显示
    loading.value = false
    return
  }
  try {
    courses.value = await instructorApi.frontCourses(id)
  } catch {
    // 课程取不到只让「所授课程」显示空态，不能把讲师也一并判成不存在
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
.head {
  display: flex;
  gap: 32px;
  align-items: flex-start;
}
.meta h1 {
  margin: 0 0 8px;
  font-size: 40px;
  line-height: 1.1;
  letter-spacing: -0.02em;
  font-weight: 900;
}
/* 职称 = 次级强调，赭色（与浏览主色区分，不用蓝色） */
.title-text {
  color: #b45700;
  font-size: 18px;
  font-weight: 700;
  margin: 0 0 16px;
}
.desc {
  color: #000000;
  font-size: 18px;
  line-height: 1.6;
  margin: 0;
}
.section {
  margin-top: 128px;
}
.section-title {
  font-size: 24px;
  line-height: 1.2;
  letter-spacing: -0.01em;
  font-weight: 700;
  margin: 0 0 32px;
}
/* 课程卡共享模式来自 design-system.css */
.card-title {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>

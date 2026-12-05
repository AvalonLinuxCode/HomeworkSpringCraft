<template>
  <div>
    <el-carousel v-if="banners.length" height="280px" class="hero" :interval="5000">
      <el-carousel-item v-for="item in banners" :key="item.id">
        <component
          :is="item.linkUrl ? 'router-link' : 'div'"
          v-bind="item.linkUrl ? { to: item.linkUrl } : {}"
          class="hero-slide"
        >
          <h1>{{ item.title }}</h1>
          <p v-if="item.subtitle">{{ item.subtitle }}</p>
        </component>
      </el-carousel-item>
    </el-carousel>

    <section class="section">
      <div class="section-head">
        <h2>热门课程</h2>
        <router-link to="/courses" class="more">查看全部 →</router-link>
      </div>
      <el-row :gutter="16">
        <el-col v-for="course in courses" :key="course.id" :xs="24" :sm="12" :md="8">
          <router-link :to="`/courses/${course.id}`" class="card-link">
            <el-card class="course-card">
              <div class="cover">{{ course.title.slice(0, 1) }}</div>
              <h3 class="card-title">{{ course.title }}</h3>
              <p class="card-desc">{{ course.description || '暂无简介' }}</p>
              <div class="card-meta">
                <span>{{ course.instructorName || '未指定讲师' }}</span>
                <span class="price">¥ {{ course.price }}</span>
              </div>
            </el-card>
          </router-link>
        </el-col>
      </el-row>
      <el-empty v-if="!courses.length && !loading" description="暂无已上架课程" />
    </section>

    <section class="section">
      <div class="section-head">
        <h2>名师风采</h2>
        <router-link to="/instructors" class="more">查看全部 →</router-link>
      </div>
      <el-row :gutter="16">
        <el-col v-for="ins in instructors" :key="ins.id" :xs="24" :sm="12" :md="8">
          <router-link :to="`/instructors/${ins.id}`" class="card-link">
            <el-card class="ins-card">
              <el-avatar :size="56">{{ ins.name.slice(0, 1) }}</el-avatar>
              <h3 class="card-title">{{ ins.name }}</h3>
              <p class="card-desc">{{ ins.title || '讲师' }}</p>
            </el-card>
          </router-link>
        </el-col>
      </el-row>
      <el-empty v-if="!instructors.length && !loading" description="暂无讲师" />
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { bannerApi } from '@/api/banner'
import { courseApi } from '@/api/course'
import { instructorApi } from '@/api/instructor'
import type { BannerVO, CourseVO, InstructorVO } from '@/types'

const banners = ref<BannerVO[]>([])
const courses = ref<CourseVO[]>([])
const instructors = ref<InstructorVO[]>([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const [bannerList, coursePage, insList] = await Promise.all([
      bannerApi.frontList(),
      courseApi.search({ pageNum: 1, pageSize: 6 }),
      instructorApi.listAll()
    ])
    banners.value = bannerList
    courses.value = coursePage.records
    instructors.value = insList.slice(0, 6)
  } catch {
    // client.ts 拦截器已经弹过提示，这里只负责别再抛出去
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.hero {
  border-radius: 0;
  border: 2px solid #000000;
  overflow: hidden;
  margin-bottom: 128px;
}
/* 首页 banner = 黑反转区块（每页不超过两次） */
.hero-slide {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: flex-start;
  padding: 0 64px;
  color: #ffffff;
  background: #000000;
}
.hero-slide h1 {
  font-size: 64px;
  line-height: 1.05;
  letter-spacing: -0.03em;
  font-weight: 900;
  margin: 0 0 16px;
}
.hero-slide p {
  font-size: 18px;
  line-height: 1.6;
  margin: 0;
}
.section {
  margin-bottom: 128px;
}
.section:last-child {
  margin-bottom: 0;
}
.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 32px;
}
.section-head h2 {
  margin: 0;
  font-size: 40px;
  line-height: 1.1;
  letter-spacing: -0.02em;
  font-weight: 900;
}
.more {
  color: #000000;
  font-size: 14px;
  font-weight: 700;
  transition-property: color;
  transition-duration: 200ms;
}
.more:hover {
  text-decoration: underline;
}
.more:active {
  color: #ff3366;
}
.course-card {
  height: 100%;
}
.ins-card {
  height: 100%;
}
</style>
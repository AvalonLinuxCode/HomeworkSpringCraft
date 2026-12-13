<template>
  <div class="front-shell">
    <header class="front-header">
      <router-link to="/" class="logo">在线教育平台</router-link>
      <nav class="nav">
        <router-link to="/" exact-active-class="active">首页</router-link>
        <router-link to="/courses" active-class="active">课程</router-link>
        <router-link to="/instructors" active-class="active">讲师</router-link>
        <router-link to="/login" class="admin-link">登录 / 切换身份</router-link>
      </nav>
    </header>
    <main class="front-main">
      <router-view />
    </main>
    <footer class="front-footer">© 2026 在线教育平台 · 软件工程课程实验</footer>
  </div>
</template>

<style scoped>
.front-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: #ffffff;
}
.front-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 80px;
  padding: 0 32px;
  background: #ffffff;
  border-bottom: 2px solid #0f172a;
}
.logo {
  font-size: 24px;
  line-height: 1.2;
  font-weight: 900;
  letter-spacing: -0.01em;
  color: #0f172a;
}
.nav {
  display: flex;
  gap: 24px;
  font-size: 16px;
  font-weight: 700;
}
.nav a {
  color: #0f172a;
  padding: 8px 16px;
  transition-property: background-color, color;
  transition-duration: 200ms;
}
/* hover / 当前页 = 前景背景直接反转，不用阴影 */
.nav a:hover,
.nav a.active {
  background: #0f172a;
  color: #ffffff;
}
.nav a:active {
  background: #1e40af;
  color: #ffffff;
}
/* 次级入口：提示紫与浏览类链接区分（强调色各司其职）
   选择器多一层 a，压过上面的 .nav a:hover 深色反转 */
.admin-link {
  color: #c559f0;
}
.nav a.admin-link:hover,
.nav a.admin-link.active {
  background: #c559f0;
  color: #ffffff;
}
.front-main {
  flex: 1;
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
  padding: 64px 24px;
}
/* 页脚 = 前台页面的深色反转区块（color-design.md Surfaces：反转区块与页脚） */
.front-footer {
  padding: 32px;
  text-align: center;
  color: #ffffff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  background: #0f172a;
}
</style>

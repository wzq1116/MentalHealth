<template>
  <div class="frontend-layout">
    <!-- 顶部导航栏 -->
    <nav class="navbar">
      <div class="navbar-container">
        <div class="navbar-content">
          <!-- 左侧品牌区域 -->
          <div class="brand-section">
            <div class="brand-logo">
              <img src="/logo.svg" alt="logo" class="brand-logo-img" />
              <h1 class="brand-title">"心语"AI伙伴</h1>
            </div>
          </div>
          
          <!-- 右侧导航菜单 -->
          <div class="nav-section">
            <div class="nav-links">
              <router-link to="/" class="nav-link">首页</router-link>
              <router-link to="/consultation" class="nav-link" v-if="isLoggedIn">AI咨询</router-link>
              <router-link to="/emotion-diary" class="nav-link" v-if="isLoggedIn">情绪日记</router-link>
              <router-link to="/knowledge" class="nav-link">知识文库</router-link>
              <router-link to="/favorites" class="nav-link" v-if="isLoggedIn">我的收藏</router-link>
            </div>
            
            <!-- 认证区域 -->
            <div class="auth-section">
              <template v-if="isLoggedIn">
                <el-dropdown trigger="click" @command="handleDropdownCommand">
                  <div class="user-dropdown">
                    <el-avatar :size="32" :src="avatarUrl" class="user-avatar">
                      {{ userInfo?.name?.charAt(0)?.toUpperCase() || userInfo?.username?.charAt(0)?.toUpperCase() || 'U' }}
                    </el-avatar>
                    <span class="user-name">{{ userInfo?.name || userInfo?.username || '用户' }}</span>
                    <i class="fas fa-chevron-down dropdown-arrow"></i>
                  </div>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="profile">
                        <i class="fas fa-user dropdown-icon"></i>
                        个人资料
                      </el-dropdown-item>
                      <el-dropdown-item divided command="logout">
                        <i class="fas fa-sign-out-alt dropdown-icon"></i>
                        退出登录
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </template>
              <template v-else>
                <router-link to="/auth/login" class="login-link">登录</router-link>
                <router-link to="/auth/register" class="register-btn">注册</router-link>
              </template>
            </div>
          </div>
        </div>
      </div>
    </nav>

    <!-- 主要内容区域 -->
    <main class="main-content">
      <router-view />
    </main>

    <!-- 页脚 -->
    <footer class="footer">
      <div class="footer-container">
        <div class="footer-bottom">
          <p>&copy; 2026 心语AI伙伴. All Rights Reserved.</p>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useUserStore } from '@/store/user'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'

const userStore = useUserStore()
const router = useRouter()

const isLoggedIn = computed(() => !!userStore.token)
const userInfo = computed(() => userStore.userInfo)

const avatarUrl = computed(() => {
  return userInfo.value?.avatar || ''
})

const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    await userStore.logout()
    router.push('/auth/login')
  }).catch(() => {})
}

const handleDropdownCommand = (command) => {
  switch (command) {
    case 'profile':
      router.push('/profile')
      break
    case 'logout':
      handleLogout()
      break
  }
}
</script>

<style scoped>
/* 导入Font Awesome图标库样式 */
@import url('https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.0.0/css/all.min.css');

.frontend-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  font-family: 'Noto Sans SC', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}

/* 导航栏样式 */
.navbar {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  position: sticky;
  top: 0;
  z-index: 50;
}

.navbar-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 1rem;
}

.navbar-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 4rem;
}

/* 品牌区域 */
.brand-section {
  display: flex;
  align-items: center;
}

.brand-logo {
  display: flex;
  align-items: center;
  height: 100%;
}

.brand-title {
  font-size: 1.25rem;
  font-weight: 600;
  color: #1f2937;
  margin: 0;
}

.brand-logo-img {
  height: 64px;
  width: auto;
  margin-right: 0.75rem;
  display: block;
  image-rendering: -webkit-optimize-contrast;
  object-fit: contain;
}

@media (max-width: 480px) {
  .brand-logo-img {
    height: 30px;
  }
}

/* 导航区域 */
.nav-section {
  display: flex;
  align-items: center;
  gap: 2rem;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 2rem;
}

.nav-link {
  color: #4b5563;
  text-decoration: none;
  padding: 0.5rem 0.75rem;
  border-radius: 0.375rem;
  font-size: 0.875rem;
  font-weight: 500;
  transition: all 0.3s ease;
}

.nav-link:hover {
  color: #4A90E2;
}

.nav-link.router-link-active {
  color: #4A90E2;
}

/* 认证区域 */
.auth-section {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.login-link {
  color: #4b5563;
  text-decoration: none;
  padding: 0.5rem 0.75rem;
  border-radius: 0.375rem;
  font-size: 0.875rem;
  font-weight: 500;
  transition: all 0.3s ease;
}

.login-link:hover {
  color: #4A90E2;
}

.register-btn {
  background: #4A90E2;
  color: white;
  text-decoration: none;
  padding: 0.5rem 1rem;
  border-radius: 0.375rem;
  font-size: 0.875rem;
  font-weight: 500;
  transition: all 0.3s ease;
}

.register-btn:hover {
  background: #3b7bc8;
}

/* 用户下拉菜单样式 */
.user-dropdown {
  display: flex;
  align-items: center;
  padding: 0.25rem 0.5rem;
  border-radius: 0.375rem;
  cursor: pointer;
  transition: all 0.3s ease;
  gap: 0.5rem;
}

.user-dropdown:hover {
  background: #f3f4f6;
}

.user-avatar {
  flex-shrink: 0;
}

.user-name {
  font-size: 0.875rem;
  color: #374151;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 120px;
}

.dropdown-arrow {
  color: #9ca3af;
  font-size: 0.75rem;
  flex-shrink: 0;
}

.dropdown-icon {
  width: 1rem;
  text-align: center;
  color: #6b7280;
  margin-right: 0.5rem;
}

/* Element Plus 下拉菜单样式覆盖 */
:deep(.el-dropdown-menu) {
  border-radius: 0.5rem;
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.1);
  border: 1px solid #e5e7eb;
  padding: 0.5rem 0;
}

:deep(.el-dropdown-menu__item) {
  display: flex;
  align-items: center;
  padding: 0.75rem 1rem;
  font-size: 0.875rem;
  color: #374151;
}

:deep(.el-dropdown-menu__item:hover) {
  background: #f3f4f6;
  color: #1f2937;
}

:deep(.el-dropdown-menu__item.is-divided) {
  border-top: 1px solid #e5e7eb;
  margin-top: 0.25rem;
  padding-top: 0.75rem;
}

/* 主内容区域 */
.main-content {
  flex: 1;
  padding: 0;
}

/* 页脚样式 */
.footer {
  background: #1f2937;
  color: white;
  padding: 1.5rem 0;
  margin-top: auto;
}

.footer-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 1rem;
}

.footer-bottom {
  text-align: center;
}

.footer-bottom p {
  color: #9ca3af;
  margin: 0;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .navbar-container {
    padding: 0 0.5rem;
  }
  
  .navbar-content {
    flex-direction: column;
    height: auto;
    padding: 1rem 0;
    gap: 1rem;
  }
  
  .nav-section {
    flex-direction: column;
    gap: 1rem;
    width: 100%;
  }
  
  .nav-links {
    justify-content: center;
    flex-wrap: wrap;
  }
  
  .auth-section {
    justify-content: center;
  }

  .user-name {
    display: none;
  }
}

@media (max-width: 480px) {
  .brand-title {
    font-size: 1rem;
  }
  
  .nav-links {
    gap: 1rem;
  }
  
  .nav-link {
    font-size: 0.8rem;
  }
}
</style>
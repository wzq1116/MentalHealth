<template>
  <div class="auth-layout">
    <!-- 主要内容区域 -->
    <div class="auth-content">
      <div class="auth-container">
        <!-- 左侧背景区域 -->
        <div class="left-section">
          <div class="left-overlay"></div>
          <div class="left-content">
            <!-- 文字内容区域 -->
            <div class="welcome-content">
              <div class="breathing-animation">
              
                <h2 class="welcome-title">{{ welcomeText.title }}</h2>
                <p class="welcome-text">
                  {{ welcomeText.description }}
                </p>
              </div>
            </div>
            <!-- 跳动的心图标区域 -->
            <div class="robot-section">
              <div class="robot-wrapper">
                <div class="robot-icon heart-theme heart-shape-wrapper">
                  <i class="fas fa-heart"></i>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧表单区域 -->
        <div class="right-section">
          <router-view />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

// 根据路由动态设置欢迎文本
const welcomeText = computed(() => {
  switch (route.name) {
    case 'Login':
      return {
        title: '心理AI助手',
        description: '每个深夜，每个焦虑的时刻，我们都在这里。不必独自承受，让心与心的连接温暖您的每一天'
      }
    case 'Register':
      return {
        title: '加入我们',
        description: '一次温暖的对话，化孤独为慰藉。让我们陪伴您每一步成长，用爱温暖每一颗心灵'
      }
    default:
      return {
        title: '心理健康助手',
        description: '用心倾听每一个故事，用爱温暖每一颗心灵。让心与心的连接温暖您的每一天'
      }
  }
})
</script>

<style scoped>
/* 基础样式 */
.auth-layout {
  background-color: #f9fafb;
  min-height: 100vh;
}


/* 主内容区域 */
.auth-content {
  height: 100vh;
}

.auth-container {
  height: 100%;
  display: flex;
}

/* 左侧背景区域 */
.left-section {
  display: none;
  width: 50%;
  background: linear-gradient(to bottom right, #74ebd5 0%, #acb6e5 100%);
  /* background: linear-gradient(135deg, #4A90E2 0%, #7ED321 100%); */
  position: relative;
  overflow: hidden;
}

@media (min-width: 1024px) {
  .left-section {
    display: flex;
  }
}

.left-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.2);
}

.left-content {
  position: relative;
  z-index: 10;
  display: flex;
  width: 100%;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 100%;
  color: white;

  gap: 3rem;
}

/* 文字内容区域 */
.welcome-content {
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 0 2rem;
}

.breathing-animation {
  max-width: 28rem;
}



.welcome-title {
  font-size: 2.25rem;
  font-weight: bold;
  margin-bottom: 1rem;
  margin-top: 0;
  line-height: 1.2;
}

.welcome-text {
  font-size: 1.125rem;
  color: rgba(255, 255, 255, 0.9);
  line-height: 1.6;
  margin: 0;
}

/* 机器人图标区域 */
.robot-section {
  display: flex;
  justify-content: center;
  align-items: center;
}

.robot-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
}
/*
.robot-icon {
  width: 180px;
  height: 180px;
  clip-path: path('M90 26C73 2, 2 2, 0 60C-1 107, 90 168, 90 168C90 168, 181 107, 180 60C178 2, 107 2, 90 26Z');
  background: linear-gradient(135deg, rgba(255, 182, 193, 0.6) 0%, rgba(255, 105, 180, 0.3) 100%);
  border: none;
  display: flex;
  justify-content: center;
  align-items: center;
  box-shadow: 0 0 20px rgba(255, 105, 180, 0.3);
  position: relative;
  overflow: hidden;
  animation: wrapperHeartBeat 1.9s ease-in-out infinite;
}
  */
.robot-icon {
  width: 180px;
  height: 180px;
  /* 移除 clip-path: path(...) */
  border-radius: 50%; /* 添加圆形 */
  background: linear-gradient(135deg, rgba(255, 182, 193, 0.6) 0%, rgba(255, 105, 180, 0.3) 100%);
  border: none;
  display: flex;
  justify-content: center;
  align-items: center;
  box-shadow: 0 0 20px rgba(255, 105, 180, 0.3);
  position: relative;
  overflow: hidden;
  animation: wrapperHeartBeat 1.9s ease-in-out infinite;
}

/* 内部心形图标样式 - 已调大 */
.robot-icon i {
  color: #ff4d6d;
  font-size: 5rem; /* 从 3.5rem 增大到 5rem */
  text-shadow: 0 0 25px rgba(255, 77, 109, 0.8);
  position: relative;
  z-index: 1;
  animation: innerHeartBeat 1.9s ease-in-out infinite;
}

/* 光泽扫过效果 */
.robot-icon::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: linear-gradient(45deg, transparent, rgba(255, 255, 255, 0.1), transparent);
  transform: rotate(45deg);
  animation: shine 3s ease-in-out infinite;
}

/* 外圈心形心跳动画 */
@keyframes wrapperHeartBeat {
  0%, 70%, 100% { 
    transform: scale(1); 
    opacity: 0.8; 
    box-shadow: 0 0 20px rgba(255, 105, 180, 0.3);
  }
  14% { 
    transform: scale(1.06);
    opacity: 1; 
    box-shadow: 0 0 30px rgba(255, 105, 180, 0.5);
  }
  28% { 
    transform: scale(1.01); 
  }
  42% { 
    transform: scale(1.06); 
  }
}

/* 内圈心形心跳动画 */
@keyframes innerHeartBeat {
  0%, 70%, 100% { 
    transform: scale(1); 
  }
  14% { 
    transform: scale(1.15);
  }
  28% { 
    transform: scale(1.08); 
  }
  42% { 
    transform: scale(1.15); 
  }
}

@keyframes shine {
  0% { transform: translateX(-100%) translateY(-100%) rotate(45deg); }
  50% { transform: translateX(100%) translateY(100%) rotate(45deg); }
  100% { transform: translateX(-100%) translateY(-100%) rotate(45deg); }
}

/* 呼吸动画 */
.breathing-animation {
  animation: breathing 4s ease-in-out infinite;
}

@keyframes breathing {
  0%, 100% { 
    transform: scale(1); 
  }
  50% { 
    transform: scale(1.02); 
  }
}

/* 右侧表单区域 */
.right-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 3rem 1rem;
}

@media (min-width: 640px) {
  .right-section {
    padding: 3rem 1.5rem;
  }
}

@media (min-width: 1024px) {
  .right-section {
    padding: 3rem 5rem;
  }
}

@media (min-width: 1280px) {
  .right-section {
    padding: 3rem 6rem;
  }
}

/* 左侧区域响应式设计 - 同步调整内部心形大小 */
@media (max-width: 1023px) {
  .left-content {
    padding: 2rem;
  }
  
  .welcome-title {
    font-size: 2rem;
  }
  
  .welcome-text {
    font-size: 1rem;
  }
  
  .robot-icon {
    width: 150px;
    height: 150px;
    border-radius: 50%; /* 确保是圆形 */
  }
  
  .robot-icon i {
    font-size: 4.2rem; /* 从 3rem 增大到 4.2rem */
  }
}

@media (max-width: 768px) {
  .robot-section {
    padding-top: 1rem;
  }
  
  .robot-icon {
    width: 120px;
    height: 120px;
    border-radius: 50%; /* 确保是圆形 */
  }
  
  .robot-icon i {
    font-size: 3.4rem; /* 从 2.4rem 增大到 3.4rem */
  }
  
  .welcome-title {
    font-size: 1.75rem;
  }
}

/* 全局链接效果 */
a {
  transition: color 0.3s ease;
}
</style>
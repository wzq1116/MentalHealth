<template>
  <div class="not-found">
    <!-- 水墨背景 -->
    <div
      v-for="blot in inkBlots"
      :key="blot.id"
      class="ink-blot"
      :style="{
        width: blot.size + 'px',
        height: blot.size + 'px',
        top: blot.top,
        left: blot.left,
        right: blot.right,
        bottom: blot.bottom,
        animationDelay: blot.delay
      }"
    />

    <!-- 内容 -->
    <div class="content">
      <svg class="svg-404" viewBox="0 0 200 100">
        <path d="M30,80 L30,20 M30,50 L70,10 M70,10 L70,80" />
        <path d="M90,80 C90,20 150,20 150,80 C150,140 90,140 90,80 Z" />
        <path d="M170,80 L170,20 M170,50 L210,10 M210,10 L210,80" />
      </svg>

      <h1 class="title">页面未寻得</h1>
      <p class="subtitle">
        所觅之页，如墨入水，散于无形<br />
        或返首页，或观他处，皆可随心
      </p>

      <button class="back-home" @click="$router.push('/')">
        返回首页
      </button>
    </div>
  </div>
</template>

<script setup>
const inkBlots = [
  { id: 1, size: 250, top: '10%', left: '5%', delay: '0s' },
  { id: 2, size: 300, top: '15%', right: '5%', delay: '0.5s' },
  { id: 3, size: 200, bottom: '20%', left: '10%', delay: '1s' },
  { id: 4, size: 350, bottom: '15%', right: '5%', delay: '1.5s' },
  { id: 5, size: 180, top: '60%', left: '15%', delay: '0.8s' },
  { id: 6, size: 220, top: '30%', right: '20%', delay: '1.2s' }
]
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC&display=swap');

.not-found {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #f9f5e9;
  font-family: 'Noto Serif SC', serif;
  padding: 2rem;
  position: relative;
  overflow: hidden;
}

/* 水墨背景 */
.ink-blot {
  position: absolute;
  background: radial-gradient(circle, rgba(0, 0, 0, 0.08) 0%, rgba(0, 0, 0, 0) 70%);
  border-radius: 50%;
  animation: inkSpread 3s ease-out forwards;
  pointer-events: none;
}

@keyframes inkSpread {
  0% {
    transform: scale(0.8);
    opacity: 0;
  }
  100% {
    transform: scale(1);
    opacity: 0.2;
  }
}

/* 内容 */
.content {
  position: relative;
  z-index: 1;
  text-align: center;
  max-width: 600px;
}

.svg-404 {
  width: 200px;
  height: 200px;
  margin-bottom: 2rem;
}

.svg-404 path {
  stroke: #333;
  stroke-width: 2;
  fill: none;
  stroke-dasharray: 1000;
  stroke-dashoffset: 1000;
  animation: brushStroke 3s ease-in-out forwards;
}

@keyframes brushStroke {
  to {
    stroke-dashoffset: 0;
  }
}

.title {
  font-size: 2.5rem;
  color: #333;
  font-weight: 400;
  margin-bottom: 1rem;
  letter-spacing: 5px;
}

.subtitle {
  font-size: 1.1rem;
  color: #666;
  line-height: 1.8;
  margin-bottom: 2rem;
}

.back-home {
  padding: 12px 32px;
  background: transparent;
  color: #333;
  border: 1px solid #333;
  font-size: 1rem;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
}

.back-home::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
}

.back-home:hover::before {
  left: 0;
}
</style>
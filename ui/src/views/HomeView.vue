<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'

type FavoriteResponse = {
  postName: string
  title: string
  permalink: string
  cover: string
  excerpt: string
  favoritedAt: string | null
  favorited: boolean
}

const API_BASE = '/apis/api.halo.run/v1alpha1'

const favorites = ref<FavoriteResponse[]>([])
const postName = ref('')
const currentStatus = ref<FavoriteResponse | null>(null)
const loadingList = ref(false)
const loadingAction = ref(false)
const feedback = ref('')
const error = ref('')

const hasFavorites = computed(() => favorites.value.length > 0)

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
    },
    ...init,
  })

  if (!response.ok) {
    const text = await response.text()
    throw new Error(text || `Request failed: ${response.status}`)
  }

  return (await response.json()) as T
}

async function loadFavorites() {
  loadingList.value = true
  error.value = ''

  try {
    favorites.value = await request<FavoriteResponse[]>('/favorites')
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载收藏列表失败'
  } finally {
    loadingList.value = false
  }
}

async function checkStatus() {
  if (!postName.value.trim()) {
    error.value = '请先输入文章的 postName。'
    return
  }

  loadingAction.value = true
  error.value = ''
  feedback.value = ''

  try {
    currentStatus.value = await request<FavoriteResponse>(
      `/favorites/${encodeURIComponent(postName.value.trim())}/status`,
    )
  } catch (err) {
    error.value = err instanceof Error ? err.message : '查询收藏状态失败'
  } finally {
    loadingAction.value = false
  }
}

async function toggleFavorite() {
  if (!postName.value.trim()) {
    error.value = '请先输入文章的 postName。'
    return
  }

  loadingAction.value = true
  error.value = ''
  feedback.value = ''

  try {
    const result = await request<FavoriteResponse>(
      `/favorites/${encodeURIComponent(postName.value.trim())}/toggle`,
      { method: 'POST' },
    )
    currentStatus.value = result
    feedback.value = result.favorited ? '已加入收藏。' : '已取消收藏。'
    await loadFavorites()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '切换收藏状态失败'
  } finally {
    loadingAction.value = false
  }
}

function useFavorite(item: FavoriteResponse) {
  postName.value = item.postName
  currentStatus.value = item
  feedback.value = ''
  error.value = ''
}

function formatTime(value: string | null) {
  if (!value) {
    return '未收藏'
  }

  return new Date(value).toLocaleString()
}

onMounted(loadFavorites)
</script>

<template>
  <section class="favorites-page">
    <header class="hero">
      <p class="eyebrow">Post Favorites</p>
      <h1>我的收藏</h1>
      <p class="subtitle">查看当前账号的文章收藏列表，并按 postName 查询或切换收藏状态。</p>
    </header>

    <div class="panel actions">
      <div class="actions__header">
        <div>
          <h2>快速操作</h2>
          <p>这里适合先把后端接口跑通，再接入前台主题按钮。</p>
        </div>
        <button class="ghost" type="button" :disabled="loadingList" @click="loadFavorites">
          {{ loadingList ? '刷新中...' : '刷新列表' }}
        </button>
      </div>

      <label class="field">
        <span>文章 postName</span>
        <input v-model="postName" placeholder="例如：my-first-post" />
      </label>

      <div class="actions__buttons">
        <button type="button" :disabled="loadingAction" @click="checkStatus">查询状态</button>
        <button class="accent" type="button" :disabled="loadingAction" @click="toggleFavorite">
          {{ loadingAction ? '处理中...' : '收藏 / 取消收藏' }}
        </button>
      </div>

      <p v-if="feedback" class="feedback success">{{ feedback }}</p>
      <p v-if="error" class="feedback error">{{ error }}</p>

      <div v-if="currentStatus" class="status-card">
        <div>
          <p class="status-card__label">当前文章</p>
          <h3>{{ currentStatus.title || currentStatus.postName }}</h3>
        </div>
        <span :class="['pill', currentStatus.favorited ? 'pill--on' : 'pill--off']">
          {{ currentStatus.favorited ? '已收藏' : '未收藏' }}
        </span>
        <p class="muted">postName: {{ currentStatus.postName }}</p>
        <p class="muted">收藏时间: {{ formatTime(currentStatus.favoritedAt) }}</p>
      </div>
    </div>

    <div class="panel list">
      <div class="list__header">
        <div>
          <h2>收藏列表</h2>
          <p>当前登录用户的收藏记录。</p>
        </div>
        <span class="count">{{ favorites.length }}</span>
      </div>

      <div v-if="loadingList" class="empty-state">正在加载收藏列表...</div>
      <div v-else-if="!hasFavorites" class="empty-state">还没有收藏任何文章。</div>
      <ul v-else class="favorite-list">
        <li v-for="item in favorites" :key="item.postName" class="favorite-item">
          <div class="favorite-item__body">
            <p class="favorite-item__meta">{{ formatTime(item.favoritedAt) }}</p>
            <h3>{{ item.title || item.postName }}</h3>
            <p class="favorite-item__name">postName: {{ item.postName }}</p>
            <p v-if="item.excerpt" class="favorite-item__excerpt">{{ item.excerpt }}</p>
          </div>
          <div class="favorite-item__actions">
            <button class="ghost favorite-item__button" type="button" @click="useFavorite(item)">
              带入操作区
            </button>
            <a v-if="item.permalink" class="favorite-item__link" :href="item.permalink" target="_blank">
              打开文章
            </a>
          </div>
        </li>
      </ul>
    </div>
  </section>
</template>

<style lang="scss" scoped>
.favorites-page {
  min-height: 100vh;
  padding: 24px;
  background:
    radial-gradient(circle at top left, rgba(255, 210, 140, 0.35), transparent 28%),
    radial-gradient(circle at right 20%, rgba(123, 194, 255, 0.22), transparent 24%),
    linear-gradient(180deg, #f7f3ec 0%, #eef3f7 100%);
  color: #1f2937;
}

.hero {
  max-width: 900px;
  margin: 0 auto 20px;

  .eyebrow {
    margin: 0 0 8px;
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.16em;
    text-transform: uppercase;
    color: #9a3412;
  }

  h1 {
    margin: 0;
    font-size: 36px;
    line-height: 1.1;
  }

  .subtitle {
    max-width: 720px;
    margin: 10px 0 0;
    color: #4b5563;
    font-size: 15px;
    line-height: 1.6;
  }
}

.panel {
  max-width: 900px;
  margin: 0 auto 20px;
  padding: 20px;
  border: 1px solid rgba(148, 163, 184, 0.28);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(10px);
  box-shadow: 0 20px 60px rgba(15, 23, 42, 0.08);
}

.actions__header,
.list__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;

  h2 {
    margin: 0 0 6px;
    font-size: 20px;
  }

  p {
    margin: 0;
    color: #6b7280;
  }
}

.field {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 16px;

  span {
    font-size: 13px;
    font-weight: 600;
    color: #374151;
  }

  input {
    width: 100%;
    height: 44px;
    padding: 0 14px;
    border: 1px solid #d1d5db;
    border-radius: 12px;
    background: #fff;
    font-size: 14px;
  }
}

.actions__buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

button,
.favorite-item__link {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 42px;
  padding: 0 16px;
  border: 0;
  border-radius: 999px;
  background: #111827;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.ghost {
  background: #e5e7eb;
  color: #111827;
}

.accent {
  background: linear-gradient(135deg, #c2410c, #ea580c);
}

.feedback {
  margin: 16px 0 0;
  font-size: 14px;
}

.success {
  color: #166534;
}

.error {
  color: #b91c1c;
}

.status-card {
  margin-top: 16px;
  padding: 16px;
  border-radius: 16px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;

  h3 {
    margin: 4px 0 8px;
  }
}

.status-card__label,
.favorite-item__meta,
.favorite-item__name,
.muted {
  margin: 0 0 6px;
  color: #6b7280;
  font-size: 13px;
}

.pill {
  display: inline-flex;
  margin-bottom: 10px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.pill--on {
  background: #dcfce7;
  color: #166534;
}

.pill--off {
  background: #e5e7eb;
  color: #374151;
}

.count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 36px;
  height: 36px;
  padding: 0 10px;
  border-radius: 999px;
  background: #111827;
  color: #fff;
  font-weight: 700;
}

.empty-state {
  padding: 24px;
  border-radius: 16px;
  background: #f8fafc;
  color: #6b7280;
  text-align: center;
}

.favorite-list {
  display: grid;
  gap: 12px;
  padding: 0;
  margin: 0;
  list-style: none;
}

.favorite-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 16px;
  border-radius: 16px;
  background: #fff;
  border: 1px solid #e5e7eb;

  h3 {
    margin: 0 0 8px;
  }
}

.favorite-item__actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: stretch;
}

.favorite-item__button {
  white-space: nowrap;
}

.favorite-item__body {
  min-width: 0;
}

.favorite-item__excerpt {
  margin: 0;
  color: #4b5563;
  line-height: 1.6;
}

@media (max-width: 640px) {
  .favorites-page {
    padding: 16px;
  }

  .hero h1 {
    font-size: 30px;
  }

  .favorite-item,
  .actions__header,
  .list__header {
    flex-direction: column;
  }

  .favorite-item__link,
  .ghost,
  .favorite-item__button {
    width: 100%;
  }
}
</style>

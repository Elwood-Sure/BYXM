import { defineStore } from 'pinia'
import { ref } from 'vue'
import { addFavorite, removeFavorite, getMyFavorites, checkFavoriteStatus } from '@/api/favorite'
import { showToast } from 'vant'

export const useFavoriteStore = defineStore('favorite', () => {
  // 收藏的动物ID集合
  const favoriteIds = ref(new Set())

  /**
   * 加载单只动物的收藏状态
   */
  async function loadStatus(animalId) {
    try {
      const res = await checkFavoriteStatus(animalId)
      if (res.code === 200) {
        if (res.data) {
          favoriteIds.value.add(Number(animalId))
        } else {
          favoriteIds.value.delete(Number(animalId))
        }
      }
    } catch (error) {
      console.error('获取收藏状态失败:', error)
    }
  }

  /**
   * 切换收藏状态
   */
  async function toggleFavorite(animalId) {
    const id = Number(animalId)
    const isFavorited = favoriteIds.value.has(id)
    try {
      if (isFavorited) {
        const res = await removeFavorite(animalId)
        if (res.code === 200) {
          favoriteIds.value.delete(id)
          showToast('已取消收藏')
        }
      } else {
        const res = await addFavorite(animalId)
        if (res.code === 200) {
          favoriteIds.value.add(id)
          showToast('收藏成功')
        }
      }
      return !isFavorited
    } catch (error) {
      console.error('切换收藏状态失败:', error)
      return isFavorited
    }
  }

  /**
   * 获取我的收藏列表
   */
  async function fetchMyFavorites(page = 1, size = 10) {
    try {
      const res = await getMyFavorites({ page, size })
      if (res.code === 200) {
        // 将当前页的动物ID加入收藏集合
        const records = res.data.records || []
        records.forEach((item) => {
          if (item.animalId) {
            favoriteIds.value.add(Number(item.animalId))
          }
        })
        return res.data
      }
      return null
    } catch (error) {
      console.error('获取收藏列表失败:', error)
      return null
    }
  }

  return {
    favoriteIds,
    loadStatus,
    toggleFavorite,
    fetchMyFavorites
  }
})

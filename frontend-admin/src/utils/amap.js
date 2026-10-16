/**
 * 高德地图工具类
 * 动态加载高德 JS API 2.0，提供地图创建、坐标校验等功能
 */

let amapPromise = null

/**
 * 动态加载高德地图 JS API 2.0（带缓存）
 * @returns {Promise<typeof AMap>}
 */
export function loadAMap() {
  if (amapPromise) return amapPromise

  amapPromise = new Promise((resolve, reject) => {
    if (window.AMap) {
      resolve(window.AMap)
      return
    }

    const key = import.meta.env.VITE_AMAP_KEY
    if (!key) {
      reject(new Error('未配置高德地图 Key（VITE_AMAP_KEY）'))
      return
    }

    const callbackName = '__amap_init_callback__'
    window[callbackName] = () => {
      resolve(window.AMap)
      delete window[callbackName]
    }

    const script = document.createElement('script')
    script.type = 'text/javascript'
    script.async = true
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${key}&callback=${callbackName}`
    script.onerror = () => {
      reject(new Error('高德地图 JS API 加载失败'))
      amapPromise = null
    }
    document.head.appendChild(script)
  })

  return amapPromise
}

/**
 * 创建地图实例
 * @param {HTMLElement|string} container 地图容器 DOM 或 id
 * @param {object} options 地图配置项
 * @returns {Promise<AMap.Map>}
 */
export async function createMap(container, options = {}) {
  const AMap = await loadAMap()
  const defaultOptions = {
    zoom: 11,
    center: [116.397428, 39.90923],
    mapStyle: 'amap://styles/normal'
  }
  return new AMap.Map(container, { ...defaultOptions, ...options })
}

/**
 * 校验坐标是否有效
 * @param {number|string} lng 经度
 * @param {number|string} lat 纬度
 * @returns {boolean}
 */
export function isValidCoord(lng, lat) {
  if (lng === null || lng === undefined || lat === null || lat === undefined) return false
  const longitude = Number(lng)
  const latitude = Number(lat)
  if (isNaN(longitude) || isNaN(latitude)) return false
  return longitude >= -180 && longitude <= 180 && latitude >= -90 && latitude <= 90
}

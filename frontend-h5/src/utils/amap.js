/**
 * 高德地图 JS SDK 统一封装（H5 端）
 * - 动态加载官方 loader，避免在 index.html 中固定引入
 * - 提供 AMap 实例获取、坐标校验、逆地理编码辅助
 * 说明：JS API 2.0 若在高德控制台开启「安全密钥」，需在下方 SECURITY_JS_CODE 配置 jscode，
 *       未开启安全校验则该值为空即可。
 */
import { showToast } from 'vant'

const AMAP_KEY = import.meta.env.VITE_AMAP_KEY || ''
const SECURITY_JS_CODE = import.meta.env.VITE_AMAP_SECURITY_CODE || ''

let mapPromise = null

/**
 * 确保高德 JS API 已加载，返回 window.AMap
 */
export function loadAMap() {
  if (!mapPromise) {
    mapPromise = new Promise((resolve, reject) => {
      if (!AMAP_KEY) {
        reject(new Error('缺少高德 key：请在 .env 配置 VITE_AMAP_KEY'))
        return
      }
      if (window.AMap) {
        resolve(window.AMap)
        return
      }
      // 2.0 安全密钥：须在 index.html 动态注入 _AMapSecurityConfig（放在 loader 脚本之前生效）
      if (SECURITY_JS_CODE) {
        window._AMapSecurityConfig = { securityJsCode: SECURITY_JS_CODE }
      }
      const script = document.createElement('script')
      script.src = `https://webapi.amap.com/maps?v=2.0&key=${AMAP_KEY}`
      script.onload = () => {
        if (window.AMap) {
          resolve(window.AMap)
        } else {
          reject(new Error('AMap 加载失败'))
        }
      }
      script.onerror = () => reject(new Error('AMap 脚本加载失败'))
      document.head.appendChild(script)
    })
  }
  return mapPromise
}

/**
 * 创建地图实例（需等容器渲染完毕）
 */
export async function createMap(container, options = {}) {
  const AMap = await loadAMap()
  try {
    return new AMap.Map(container, {
      zoom: options.zoom ?? 10,
      center: options.center, // 不传则默认城市中心
      viewMode: '2D',
      ...options
    })
  } catch (e) {
    showToast('地图加载失败，请稍后重试')
    throw e
  }
}

/**
 * 坐标合法性校验（高德 GCJ-02 坐标系：经度 73~135，纬度 3~54）
 */
export function isValidCoord(lng, lat) {
  return (
    lng != null &&
    lat != null &&
    !Number.isNaN(Number(lng)) &&
    lng >= 73 && lng <= 135 &&
    lat >= 3 && lat <= 54
  )
}

/**
 * 逆地理编码：经纬度 → 地址描述（用于救助上报选点后回填）
 */
export async function reverseGeocode(lng, lat) {
  const AMap = await loadAMap()
  return new Promise((resolve) => {
    AMap.plugin('AMap.Geocoder', () => {
      const geocoder = new AMap.Geocoder({ city: '全国' })
      geocoder.getAddress([Number(lng), Number(lat)], (status, result) => {
        if (status === 'complete' && result.regeocode) {
          resolve(result.regeocode.formattedAddress || '')
        } else {
          resolve('')
        }
      })
    })
  })
}

/**
 * 创建标记（统一图标字号，返回 marker 实例）
 */
export function createMarker(AMap, position, options = {}) {
  return new AMap.Marker({
    position,
    offset: new AMap.Pixel(-14, -40),
    ...options // 可传 content(HTML) / title 等覆盖默认
  })
}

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
      try {
        const geocoder = new AMap.Geocoder({ city: '全国' })
        geocoder.getAddress([Number(lng), Number(lat)], (status, result) => {
          if (status === 'complete' && result && result.regeocode) {
            const re = result.regeocode
            resolve(re.formattedAddress || buildAddress(re.addressComponent))
          } else {
            // status 常见值：no_data(无数据) / error(key 未开通 Web 服务或权限不足)
            console.error('[amap] 逆地理编码失败 status=', status, 'result=', result)
            resolve('')
          }
        })
      } catch (e) {
        console.error('[amap] 逆地理编码异常:', e)
        resolve('')
      }
    })
  })
}

/**
 * 用 addressComponent 拼接地址（formattedAddress 缺失时的兜底）
 */
function buildAddress(c) {
  if (!c) return ''
  return [c.province, c.city, c.district, c.township, c.street, c.streetNumber]
    .filter(Boolean)
    .join('')
}

/**
 * 正向地理编码：地址描述 → 经纬度（用于手动输入地址后同步地图标记）
 */
export async function geocode(address) {
  const AMap = await loadAMap()
  return new Promise((resolve) => {
    AMap.plugin('AMap.Geocoder', () => {
      const geocoder = new AMap.Geocoder({ city: '全国' })
      geocoder.getLocation(address, (status, result) => {
        if (status === 'complete' && result.geocodes && result.geocodes.length) {
          const { lng, lat } = result.geocodes[0].location
          resolve({
            lng: Number(lng),
            lat: Number(lat),
            formattedAddress: result.geocodes[0].formattedAddress || address
          })
        } else {
          resolve(null)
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


/**
 * 浏览器定位（WGS/GCJ 混用场景下浏览器坐标可能为 WGS84，
 * 高德地图内距离计算为估算值，足够日常展示）
 */
export function getBrowserPosition() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('当前浏览器不支持定位'))
      return
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => resolve({ lat: pos.coords.latitude, lng: pos.coords.longitude }),
      (err) => reject(new Error(err.message || '定位失败')),
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 60000 }
    )
  })
}

/** Haversine 计算两点距离（米） */
export function calcDistanceMeters(lat1, lng1, lat2, lng2) {
  const R = 6371000
  const toRad = (d) => (d * Math.PI) / 180
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)))
}

export function formatDistance(meters) {
  if (meters < 1000) return `${meters} 米`
  return `${(meters / 1000).toFixed(1)} 公里`
}


/**
 * 使用高德官方 GeometryUtil.distance 计算两点实际距离（米）
 * @param {object} AMap window.AMap
 * @param {{lat:number,lng:number}} p1
 * @param {{lat:number,lng:number}} p2
 */
export function distanceViaAMap(AMap, p1, p2) {
  if (AMap && AMap.GeometryUtil && typeof AMap.GeometryUtil.distance === 'function') {
    // 接受 [lng,lat] 数组或 AMap.LngLat
    return Math.round(AMap.GeometryUtil.distance(
      [Number(p1.lng), Number(p1.lat)],
      [Number(p2.lng), Number(p2.lat)]
    ))
  }
  // 回退：官方方法不可用时用 Haversine
  return calcDistanceMeters(p1.lat, p1.lng, p2.lat, p2.lng)
}

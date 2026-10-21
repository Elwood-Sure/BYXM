/**
 * 高德地图 JS SDK 统一封装（PC 端）
 * - 动态加载官方 loader，避免在 index.html 中固定引入
 * - 提供 AMap 实例获取、坐标校验、逆地理编码、标记点创建等辅助
 * 说明：JS API 2.0 若在高德控制台开启「安全密钥」，需配置 VITE_AMAP_SECURITY_CODE，
 *       未开启安全校验则该值为空即可。
 */

const AMAP_KEY = import.meta.env.VITE_AMAP_KEY || ''
const SECURITY_JS_CODE = import.meta.env.VITE_AMAP_SECURITY_CODE || ''

let mapPromise = null

/**
 * 确保高德 JS API 已加载，返回 window.AMap
 * @returns {Promise<typeof AMap>}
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
      // 2.0 安全密钥：须在 loader 脚本之前注入 _AMapSecurityConfig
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
 * 创建地图实例（需等容器 DOM 渲染完毕）
 * @param {string|HTMLElement} container - 容器 ID 或 DOM 元素
 * @param {object} options - 地图配置
 * @returns {Promise<AMap.Map>}
 */
export async function createMap(container, options = {}) {
  const AMap = await loadAMap()
  return new AMap.Map(container, {
    zoom: options.zoom ?? 15,
    center: options.center,
    viewMode: '2D',
    ...options
  })
}

/**
 * 坐标合法性校验（高德 GCJ-02 坐标系：经度 73~135，纬度 3~54）
 * @param {number|string} lng
 * @param {number|string} lat
 * @returns {boolean}
 */
export function isValidCoord(lng, lat) {
  return (
    lng != null &&
    lat != null &&
    !Number.isNaN(Number(lng)) &&
    Number(lng) >= 73 &&
    Number(lng) <= 135 &&
    Number(lat) >= 3 &&
    Number(lat) <= 54
  )
}

/**
 * 逆地理编码：经纬度 → 地址描述
 * @param {number|string} lng
 * @param {number|string} lat
 * @returns {Promise<string>} 格式化后的地址字符串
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
 * @param {string} address
 * @returns {Promise<{lng:number, lat:number, formattedAddress:string}|null>} 解析失败返回 null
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
 * 创建标记点
 * @param {typeof AMap} AMap
 * @param {[number, number]} position - [lng, lat]
 * @param {object} options - Marker 配置
 * @returns {AMap.Marker}
 */
export function createMarker(AMap, position, options = {}) {
  return new AMap.Marker({
    position,
    offset: new AMap.Pixel(-14, -40),
    ...options
  })
}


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

export function calcDistanceMeters(lat1, lng1, lat2, lng2) {
  const R = 6371000
  const toRad = (d) => (d * Math.PI) / 180
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)))
}

export function formatDistance(meters) {
  if (meters < 1000) return `${meters} 米`
  return `${(meters / 1000).toFixed(1)} 公里`
}

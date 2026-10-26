/**
 * 高德地图统一封装（对齐官方 Web服务 API / JS API 2.0 约定）
 * 参考：https://lbs.amap.com/api/webservice/summary
 *      https://lbs.amap.com/api/javascript-api-v2/summary
 *
 * 坐标系规范：
 * - 高德地图使用 GCJ-02（火星坐标）
 * - 位置参数统一「经度,纬度」即 lng,lat（小数点建议 ≤6 位）
 * - 浏览器 Geolocation 返回 WGS84，展示/测距前需转换为 GCJ-02
 *
 * 能力：
 * - loadAMap / createMap：JS API 2.0 动态加载与建图
 * - isValidCoord：GCJ-02 范围校验
 * - geocode / reverseGeocode：正/逆地理编码（JS Geocoder）
 * - getBrowserPosition → toGCJ02：浏览器定位并纠偏
 * - distanceViaAMap：AMap.GeometryUtil.distance 计算实际距离（米）
 */

const AMAP_KEY = import.meta.env.VITE_AMAP_KEY || ''
const AMAP_WEB_KEY = import.meta.env.VITE_AMAP_WEBSERVICE_KEY || AMAP_KEY
const SECURITY_JS_CODE = import.meta.env.VITE_AMAP_SECURITY_CODE || ''

let mapPromise = null

/** 确保高德 JS API 已加载，返回 window.AMap */
export function loadAMap() {
  if (!mapPromise) {
    mapPromise = new Promise((resolve, reject) => {
      if (!AMAP_KEY) {
        mapPromise = null
        reject(new Error('缺少高德 key：请在 .env 配置 VITE_AMAP_KEY'))
        return
      }
      if (window.AMap) {
        resolve(window.AMap)
        return
      }
      if (SECURITY_JS_CODE) {
        window._AMapSecurityConfig = { securityJsCode: SECURITY_JS_CODE }
      }
      const script = document.createElement('script')
      script.src = `https://webapi.amap.com/maps?v=2.0&key=${AMAP_KEY}`
      script.onload = () => {
        if (window.AMap) {
          resolve(window.AMap)
        } else {
          mapPromise = null
          reject(new Error('AMap 加载失败'))
        }
      }
      script.onerror = () => {
        mapPromise = null
        reject(new Error('AMap 脚本加载失败'))
      }
      document.head.appendChild(script)
    })
  }
  return mapPromise
}

/** 创建地图实例（center 为 [lng, lat]，GCJ-02） */
export async function createMap(container, options = {}) {
  const AMap = await loadAMap()
  return new AMap.Map(container, {
    zoom: options.zoom ?? 12,
    center: options.center,
    viewMode: '2D',
    ...options
  })
}

/** 坐标合法性（GCJ-02 中国范围：lng 73~135，lat 3~54） */
export function isValidCoord(lng, lat) {
  return (
    lng != null &&
    lat != null &&
    !Number.isNaN(Number(lng)) &&
    Number(lng) >= 73 && Number(lng) <= 135 &&
    Number(lat) >= 3 && Number(lat) <= 54
  )
}

/**
 * WGS-84 → GCJ-02（浏览器定位纠偏；官方坐标系说明）
 * 仅在偏移范围内生效，超出中国范围原样返回
 */
export function toGCJ02(lng, lat) {
  const L = Number(lat)
  const B = Number(lng)
  if (!isValidCoord(B, L)) return { lng: B, lat: L }
  // 简化椭球变换（与高德纠偏常用实现一致）
  const a = 6378245.0
  const ee = 0.00669342162296594323
  let dLat = -100 + 2 * B + 3 * L + 0.2 * L * L + 0.1 * B * L + 0.2 * Math.sqrt(Math.abs(B))
  dLat += (20 * Math.sin(6 * B * Math.PI) + 20 * Math.sin(2 * B * Math.PI)) * 2 / 3
  dLat += (20 * Math.sin(L * Math.PI) + 40 * Math.sin(L / 3 * Math.PI)) * 2 / 3
  dLat += (160 * Math.sin(L / 12 * Math.PI) + 320 * Math.sin(L * Math.PI / 30)) * 2 / 3
  let dLng = -100 + 2 * B + 3 * L + 0.2 * L * L + 0.1 * B * L + 0.2 * Math.sqrt(Math.abs(B))
  dLng += (20 * Math.sin(6 * B * Math.PI) + 20 * Math.sin(2 * B * Math.PI)) * 4 / 3
  dLng += (20 * Math.sin(B * Math.PI) + 40 * Math.sin(B / 3 * Math.PI)) * 4 / 3
  dLng += (150 * Math.sin(B / 12 * Math.PI) + 300 * Math.sin(B / 30 * Math.PI)) * 4 / 3
  const dLatRad = dLat / 180 * Math.PI
  const dLngRad = dLng / 180 * Math.PI
  const magic = Math.sin(dLatRad)
  const sqrtMagic = Math.sqrt(1 - ee * magic * magic)
  const mLat = (a * (1 - ee)) / (sqrtMagic * sqrtMagic * sqrtMagic) * Math.PI
  const mLng = a / sqrtMagic * Math.cos(dLatRad) * Math.PI
  return {
    lat: L + dLat / mLat * 180,
    lng: B + dLng / mLng * 180
  }
}

/** 浏览器定位（WGS84） */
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

/** 浏览器定位并转为 GCJ-02，供地图与测距使用 */
export async function getBrowserPositionGCJ02() {
  const pos = await getBrowserPosition()
  return toGCJ02(pos.lng, pos.lat)
}

/**
 * 高德官方距离计算：AMap.GeometryUtil.distance
 * 传入 [lng, lat]（GCJ-02），返回米
 */
export function distanceViaAMap(AMap, p1, p2) {
  const toLL = (p) => [Number(p.lng), Number(p.lat)]
  if (AMap && AMap.GeometryUtil && typeof AMap.GeometryUtil.distance === 'function') {
    return Math.round(AMap.GeometryUtil.distance(toLL(p1), toLL(p2)))
  }
  return haversineMeters(p1.lat, p1.lng, p2.lat, p2.lng)
}

/** 回退距离计算（GeometryUtil 不可用时） */
export function haversineMeters(lat1, lng1, lat2, lng2) {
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

/** 逆地理编码：GCJ-02 坐标 → 地址 */
export async function reverseGeocode(lng, lat) {
  const AMap = await loadAMap()
  return new Promise((resolve) => {
    AMap.plugin('AMap.Geocoder', () => {
      const geocoder = new AMap.Geocoder({ city: '全国' })
      geocoder.getAddress([Number(lng), Number(lat)], (status, result) => {
        if (status === 'complete' && result && result.regeocode) {
          resolve(result.regeocode.formattedAddress || buildAddress(result.regeocode.addressComponent))
        } else {
          resolve('')
        }
      })
    })
  })
}

function buildAddress(c) {
  if (!c) return ''
  return [c.province, c.city, c.district, c.township, c.street, c.streetNumber]
    .filter(Boolean).join('')
}

/** 正向地理编码：地址 → GCJ-02 坐标 */
export async function geocode(address) {
  const AMap = await loadAMap()
  return new Promise((resolve) => {
    AMap.plugin('AMap.Geocoder', () => {
      const geocoder = new AMap.Geocoder({ city: '全国' })
      geocoder.getLocation(address, (status, result) => {
        if (status === 'complete' && result && result.geocodes && result.geocodes.length) {
          const loc = result.geocodes[0].location
          resolve({ lng: Number(loc.lng), lat: Number(loc.lat) })
        } else {
          resolve(null)
        }
      })
    })
  })
}

/** 创建标记点 */
export function createMarker(AMap, position, options = {}) {
  return new AMap.Marker({
    position: [Number(position.lng), Number(position.lat)],
    title: options.title,
    label: options.label
  })
}


/**
 * 高德官方驾车距离（米）：AMap.Driving 路线规划取 route.distance
 * 参考：https://lbs.amap.com/api/javascript-api-v2/guide/services/navigation
 * @param {object} AMap
 * @param {{lng:number,lat:number}} origin GCJ-02
 * @param {{lng:number,lat:number}} dest GCJ-02
 * @returns {Promise<number|null>} 驾车距离（米），失败返回 null
 */
export function drivingDistanceViaAMap(AMap, origin, dest) {
  return new Promise((resolve) => {
    try {
      AMap.plugin('AMap.Driving', () => {
        const driving = new AMap.Driving({
          policy: AMap.DrivingPolicy.LEAST_TIME,
          hideMarkers: true
        })
        driving.search(
          [Number(origin.lng), Number(origin.lat)],
          [Number(dest.lng), Number(dest.lat)],
          (status, result) => {
            if (status === 'complete' && result && result.routes && result.routes.length) {
              // 优先取官方路线 distance（米）
              resolve(Math.round(result.routes[0].distance))
            } else {
              console.error('[amap] 驾车路线失败 status=', status, result)
              resolve(null)
            }
          }
        )
      })
    } catch (e) {
      console.error('[amap] Driving 异常:', e)
      resolve(null)
    }
  })
}


export function staticMapUrl(lng, lat, opts = {}) {
  const key = AMAP_WEB_KEY
  if (!key || !import.meta.env.VITE_AMAP_WEBSERVICE_KEY) {
    return ''
  }
  const size = opts.size || '640*360'
  const zoom = opts.zoom || 14
  const markers = `mid,0xFF2D6B,${lng},${lat}`
  return `https://restapi.amap.com/v3/staticmap?location=${lng},${lat}&zoom=${zoom}&size=${size}&markers=${markers}&key=${key}`
}

/**
 * 预加载高德 JS SDK（空闲时调用，缩短首次建图等待）
 */
export function preloadAMap() {
  if (typeof window === 'undefined') return
  const run = () => {
    loadAMap().catch(() => {})
  }
  if ('requestIdleCallback' in window) {
    requestIdleCallback(run, { timeout: 3000 })
  } else {
    setTimeout(run, 300)
  }
}

/**
 * 在 HTML head 中加入 preconnect，降低 TLS/首包延迟
 */
export function addAMapPreconnect() {
  if (typeof document === 'undefined') return
  const hosts = ['https://webapi.amap.com', 'https://webst01.is.autonavi.com']
  for (const href of hosts) {
    if (document.querySelector(`link[data-amap-pre][href="${href}"]`)) continue
    const l = document.createElement('link')
    l.rel = 'preconnect'
    l.href = href
    l.setAttribute('data-amap-pre', '1')
    document.head.appendChild(l)
  }
}

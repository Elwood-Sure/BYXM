/**
 * 资源 URL 统一转换（FE-1 修复）
 * 后端文件接口返回相对路径（如 /uploads/2026/09/22/xxx.jpg），
 * 浏览器直接使用会指向前端 dev server 或丢失 baseURL，导致图片无法显示。
 * 统一在此拼接 VITE_API_BASE_URL；绝对地址与 data: 协议原样返回。
 */
export function assetUrl(url) {
  if (!url) return ''
  if (/^(https?:)?\/\//i.test(url)) return url
  if (/^data:/i.test(url)) return url
  const base = import.meta.env.VITE_API_BASE_URL || ''
  if (url.startsWith('/')) return base + url
  return base + '/' + url
}

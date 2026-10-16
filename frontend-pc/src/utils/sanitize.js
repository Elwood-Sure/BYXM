/**
 * 轻量级 XSS 净化工具（SEC-5 修复）
 * 白名单策略：仅保留安全的富文本标签与属性，移除 script/iframe/事件属性/危险协议。
 * 不依赖第三方库，适用于服务端返回的富文本/消息内容渲染前的二次过滤。
 */

// 允许保留的标签白名单
const ALLOWED_TAGS = new Set([
  'p', 'br', 'hr', 'div', 'span', 'blockquote', 'pre', 'code',
  'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
  'ul', 'ol', 'li', 'dl', 'dt', 'dd',
  'strong', 'b', 'em', 'i', 'u', 's', 'sub', 'sup', 'small',
  'a', 'img', 'table', 'thead', 'tbody', 'tfoot', 'tr', 'th', 'td', 'caption'
])

// 标签 → 允许的属性白名单
const ALLOWED_ATTRS = {
  a: ['href', 'title', 'target', 'rel'],
  img: ['src', 'alt', 'title', 'width', 'height'],
  th: ['colspan', 'rowspan'],
  td: ['colspan', 'rowspan']
}

// 禁止的标签（直接移除节点，含其内容）
const FORBIDDEN_TAGS = new Set([
  'script', 'iframe', 'object', 'embed', 'link', 'meta', 'style',
  'form', 'input', 'button', 'textarea', 'select', 'option',
  'video', 'audio', 'source', 'canvas', 'svg', 'math',
  'base', 'frame', 'frameset', 'applet', 'noscript', 'template'
])

// 危险协议前缀（href/src 属性值过滤）
const DANGEROUS_PROTOCOLS = ['javascript:', 'vbscript:', 'data:text/html', 'file:']

function isSafeProtocol(value) {
  if (!value) return true
  // 剥离控制字符/空白，防止 java&#x0A;script: 绕过
  const lower = String(value).replace(/[\u0000-\u0020]/g, '').toLowerCase()
  return !DANGEROUS_PROTOCOLS.some((p) => lower.startsWith(p))
}

/**
 * 净化 HTML 字符串
 * @param {string} html 原始富文本
 * @returns {string} 净化后的安全 HTML
 */
export function sanitizeHtml(html) {
  if (!html) return ''
  if (typeof document === 'undefined' || typeof DOMParser === 'undefined') {
    // 非浏览器环境兜底：移除明显危险标签
    return String(html)
      .replace(/<script[\s\S]*?<\/script>/gi, '')
      .replace(/<iframe[\s\S]*?<\/iframe>/gi, '')
      .replace(/<object[\s\S]*?<\/object>/gi, '')
      .replace(/<embed[\s\S]*?<\/embed>/gi, '')
      .replace(/<style[\s\S]*?<\/style>/gi, '')
      .replace(/\son\w+\s*=\s*["']?[^"'\s>]*/gi, '')
      .replace(/(href|src)\s*=\s*["']\s*javascript:[^"']*["']/gi, '$1="#"');
  }

  const doc = new DOMParser().parseFromString(String(html), 'text/html')

  function sanitizeNode(node) {
    const children = Array.from(node.childNodes || [])
    children.forEach((child) => {
      if (child.nodeType === 1) {
        // 元素节点
        const tag = child.tagName ? child.tagName.toLowerCase() : ''
        if (FORBIDDEN_TAGS.has(tag)) {
          child.remove()
          return
        }
        if (!ALLOWED_TAGS.has(tag)) {
          // 非白名单标签：保留其文本内容，移除标签本身
          const fragment = doc.createDocumentFragment()
          while (child.firstChild) {
            fragment.appendChild(child.firstChild)
          }
          child.parentNode.replaceChild(fragment, child)
          return
        }
        // 清理属性
        const attrs = Array.from(child.attributes || [])
        attrs.forEach((attr) => {
          const name = attr.name.toLowerCase()
          const isAllowed = (ALLOWED_ATTRS[tag] || []).includes(name)
          const isSafeEvent = name.startsWith('on')
          if (!isAllowed || isSafeEvent) {
            child.removeAttribute(attr.name)
            return
          }
          // 协议过滤：href/src 不允许危险协议
          if ((name === 'href' || name === 'src') && !isSafeProtocol(attr.value)) {
            child.removeAttribute(attr.name)
            return
          }
          // target 仅允许 _blank / _self / _top / _parent
          if (name === 'target' && !['_blank', '_self', '_top', '_parent'].includes(attr.value)) {
            child.removeAttribute(attr.name)
          }
          // rel 仅允许 noopener noreferrer 组合（防 tabnabbing）
          if (name === 'rel') {
            const allowed = String(attr.value).split(/\s+/).filter((t) => t === 'noopener' || t === 'noreferrer')
            if (allowed.length === 0) {
              child.removeAttribute(attr.name)
            } else {
              child.setAttribute('rel', allowed.join(' '))
            }
          }
        })
        // a[target=_blank] 强制 rel=noopener noreferrer（防 tabnabbing）
        if (child.tagName === 'A' && child.getAttribute('target') === '_blank') {
          const rel = child.getAttribute('rel') || ''
          const parts = rel.split(/\s+/).filter(Boolean)
          if (!parts.includes('noopener')) parts.push('noopener')
          if (!parts.includes('noreferrer')) parts.push('noreferrer')
          child.setAttribute('rel', parts.join(' '))
        }
        // 递归处理子节点
        sanitizeNode(child)
      } else if (child.nodeType === 8) {
        // 注释节点移除
        child.remove()
      }
      // 文本节点（nodeType 3）保留
    })
  }

  sanitizeNode(doc.body)
  return doc.body.innerHTML
}

export default sanitizeHtml

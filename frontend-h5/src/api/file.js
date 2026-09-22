import request from './request'

/**
 * 上传图片
 * @param {File} file - 图片文件
 */
export function uploadImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/api/user/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 批量上传图片
 * 后端无 /batch 接口（FE-2 修复），改为逐张调用单文件上传接口
 * @param {File[]} files - 图片文件数组
 */
export async function uploadImages(files) {
  const urls = []
  for (const file of files) {
    const formData = new FormData()
    formData.append('file', file)
    const res = await request.post('/api/user/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    urls.push(res.data?.url || res.data)
  }
  return { code: 200, data: urls }
}

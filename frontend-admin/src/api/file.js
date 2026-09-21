import request from './request'

/**
 * 上传图片
 * @param {File} file - 图片文件
 */
export function uploadImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/api/admin/file/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

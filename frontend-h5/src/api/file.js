import request from './request'

/**
 * 上传图片
 * @param {File} file - 图片文件
 */
export function uploadImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/api/user/file/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 批量上传图片
 * @param {File[]} files - 图片文件数组
 */
export function uploadImages(files) {
  const formData = new FormData()
  files.forEach((file) => {
    formData.append('files', file)
  })
  return request.post('/api/user/file/upload/batch', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

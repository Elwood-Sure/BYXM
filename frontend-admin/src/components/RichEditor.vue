<template>
  <div class="rich-editor-wrapper">
    <Toolbar
      class="editor-toolbar"
      :editor="editorRef"
      :defaultConfig="toolbarConfig"
      mode="default"
    />
    <Editor
      class="editor-content"
      :style="{ height: height + 'px' }"
      v-model="valueHtml"
      :defaultConfig="editorConfig"
      mode="default"
      @onCreated="handleCreated"
      @onChange="handleChange"
    />
  </div>
</template>

<script setup>
import { ref, shallowRef, onBeforeUnmount, watch } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import '@wangeditor/editor/dist/css/style.css'

const props = defineProps({
  value: {
    type: String,
    default: ''
  },
  height: {
    type: [Number, String],
    default: 400
  },
  placeholder: {
    type: String,
    default: '请输入内容...'
  }
})

const emit = defineEmits(['update:value', 'onCreated'])

// 编辑器实例，必须用 shallowRef
const editorRef = shallowRef()

// 内容 HTML
const valueHtml = ref(props.value || '')

// 监听外部 value 变化，同步到编辑器
watch(
  () => props.value,
  (newVal) => {
    if (newVal !== valueHtml.value) {
      valueHtml.value = newVal || ''
    }
  }
)

// 内容变化时通知父组件
function handleChange() {
  emit('update:value', valueHtml.value)
}

// 编辑器创建完成回调
function handleCreated(editor) {
  editorRef.value = editor
  emit('onCreated', editor)
}

// 自定义上传图片
async function customUploadImage(file, insertFn) {
  try {
    const formData = new FormData()
    formData.append('file', file)

    const res = await request.post('/api/admin/file/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })

    if (res.code === 200) {
      const url = res?.data?.url || res.data
      insertFn(url, file.name, url)
    } else {
      ElMessage.error(res.message || '图片上传失败')
    }
  } catch (err) {
    console.error('图片上传失败:', err)
    ElMessage.error(err?.message || '图片上传失败')
  }
}

// 工具栏配置
const toolbarConfig = {
  excludeKeys: []
}

// 编辑器配置
const editorConfig = {
  placeholder: props.placeholder,
  MENU_CONF: {
    uploadImage: {
      customUpload: customUploadImage
    }
  }
}

// 组件销毁时，也及时销毁编辑器
onBeforeUnmount(() => {
  const editor = editorRef.value
  if (editor == null) return
  editor.destroy()
})
</script>

<style scoped>
.rich-editor-wrapper {
  width: 100%;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
}

.editor-toolbar {
  border-bottom: 1px solid #dcdfe6;
}

.editor-content {
  width: 100%;
  overflow-y: auto;
}

.editor-content :deep(.w-e-text-placeholder) {
  color: #a8abb2;
}
</style>

<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">
          <span class="logo-icon">🐾</span>
          流浪动物救助领养平台
        </h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/')">首页</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="main-content">
      <div class="agreement-page">
        <el-page-header class="page-header" @back="$router.back()">
          <template #content>
            <span class="back-label">{{ pageTitle }}</span>
          </template>
        </el-page-header>

        <el-card class="agreement-card" shadow="never" v-loading="loading">
          <h2 class="agreement-title">{{ pageTitle }}</h2>
          <div class="agreement-content" v-html="sanitizeHtml(content)"></div>
        </el-card>
      </div>
    </el-main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getAgreementApi } from '@/api/config'
import { sanitizeHtml } from '@/utils/sanitize'

const route = useRoute()
const loading = ref(false)
const content = ref('')

const pageTitle = computed(() => {
  return route.query.type === 'privacy' ? '隐私政策' : '用户协议'
})

const defaultContent = computed(() => {
  if (route.query.type === 'privacy') {
    return `
      <h3>引言</h3>
      <p>流浪动物救助领养平台（以下简称"我们"）非常重视用户的隐私保护。本隐私政策旨在向您说明我们如何收集、使用、存储和保护您的个人信息。请您仔细阅读本政策，如有任何疑问，请通过平台提供的联系方式与我们联系。</p>
      
      <h3>一、信息收集</h3>
      <p>1.1 您主动提供的信息：当您注册账号、提交领养申请、救助上报时，我们会收集您提供的姓名、手机号、邮箱、地址等信息。</p>
      <p>1.2 自动收集的信息：为了改善服务体验，我们可能会自动收集您的设备信息、浏览记录、操作日志等。</p>
      <p>1.3 第三方来源信息：在您授权的情况下，我们可能从第三方平台获取相关信息。</p>
      
      <h3>二、信息使用</h3>
      <p>2.1 提供、维护和改进我们的服务；</p>
      <p>2.2 处理您的领养申请、救助上报等业务请求；</p>
      <p>2.3 向您发送服务通知、系统消息等；</p>
      <p>2.4 保障账号安全和平台安全；</p>
      <p>2.5 遵守法律法规要求。</p>
      
      <h3>三、信息共享</h3>
      <p>3.1 我们不会向第三方出售您的个人信息；</p>
      <p>3.2 在获得您明确同意后，我们会与第三方共享您的信息；</p>
      <p>3.3 为了完成领养对接等服务，您的部分信息可能会展示给相关救助机构或领养人；</p>
      <p>3.4 根据法律法规要求或政府主管部门的强制性要求，我们可能会披露您的信息。</p>
      
      <h3>四、信息安全</h3>
      <p>4.1 我们采用行业标准的安全技术和管理措施保护您的个人信息；</p>
      <p>4.2 我们建立了完善的数据安全管理制度，限制员工访问您的信息；</p>
      <p>4.3 尽管我们采取了合理的安全措施，但互联网环境并非百分之百安全，我们将尽力保护您的信息安全。</p>
      
      <h3>五、您的权利</h3>
      <p>5.1 您有权访问、更正、删除您的个人信息；</p>
      <p>5.2 您有权撤回您的授权同意；</p>
      <p>5.3 您有权注销您的账号；</p>
      <p>5.4 如需行使上述权利，请通过平台联系方式与我们联系。</p>
      
      <h3>六、未成年人保护</h3>
      <p>6.1 我们非常重视未成年人的隐私保护；</p>
      <p>6.2 若您是未满18周岁的未成年人，请在监护人的陪同下阅读本政策并使用我们的服务。</p>
      
      <h3>七、政策更新</h3>
      <p>7.1 我们可能会适时更新本隐私政策；</p>
      <p>7.2 更新后的政策将在平台上公布，重大变更将通过显著方式通知您。</p>
      
      <h3>八、联系我们</h3>
      <p>如您对本隐私政策有任何疑问、意见或建议，请通过平台公布的联系方式与我们联系。</p>
    `
  } else {
    return `
      <h3>欢迎使用流浪动物救助领养平台</h3>
      <p>感谢您选择使用流浪动物救助领养平台（以下简称"本平台"）。本用户协议是您与本平台之间关于使用平台服务所订立的协议。请您在使用本平台服务前，仔细阅读本协议的全部内容。</p>
      
      <h3>一、服务内容</h3>
      <p>1.1 本平台致力于流浪动物的救助与领养服务，为爱心人士和救助机构提供信息发布、对接沟通的平台；</p>
      <p>1.2 服务内容包括但不限于：动物信息浏览、领养申请提交、救助上报、资讯浏览、消息通知等；</p>
      <p>1.3 本平台保留随时变更、中断或终止部分或全部服务的权利。</p>
      
      <h3>二、账号注册与使用</h3>
      <p>2.1 用户在注册账号时应提供真实、准确、完整的个人信息；</p>
      <p>2.2 用户应妥善保管账号和密码，对账号下的所有行为负责；</p>
      <p>2.3 用户不得将账号转让、出借给他人使用；</p>
      <p>2.4 如发现账号被盗用或存在安全漏洞，应立即通知本平台。</p>
      
      <h3>三、用户行为规范</h3>
      <p>3.1 用户在使用本平台服务时应遵守中华人民共和国相关法律法规；</p>
      <p>3.2 用户不得利用本平台发布违法、违规、虚假、骚扰性信息；</p>
      <p>3.3 用户不得从事任何可能对本平台造成损害的行为，包括但不限于攻击、入侵、破坏平台系统；</p>
      <p>3.4 用户发布的信息应真实、合法，不得侵犯他人合法权益；</p>
      <p>3.5 领养申请和救助上报应如实填写信息，不得恶意提交虚假信息。</p>
      
      <h3>四、知识产权</h3>
      <p>4.1 本平台的所有内容，包括但不限于文字、图片、音频、视频、软件、程序、版面设计等，均受相关法律法规保护；</p>
      <p>4.2 未经本平台书面授权，任何人不得擅自复制、传播、展示本平台内容。</p>
      
      <h3>五、免责声明</h3>
      <p>5.1 本平台仅提供信息发布和对接服务，不对动物的健康状况、领养结果等做担保；</p>
      <p>5.2 用户因使用本平台服务而产生的任何纠纷，由用户自行承担责任；</p>
      <p>5.3 因不可抗力或非本平台原因导致的服务中断，本平台不承担责任。</p>
      
      <h3>六、协议变更</h3>
      <p>6.1 本平台有权根据需要修改本协议条款；</p>
      <p>6.2 修改后的协议将在平台上公布，用户继续使用服务即视为同意修改后的条款。</p>
      
      <h3>七、争议解决</h3>
      <p>7.1 本协议的订立、执行、解释及争议解决均适用中华人民共和国法律；</p>
      <p>7.2 如双方就本协议内容或其执行发生争议，应友好协商解决；协商不成的，任何一方均可向本平台所在地人民法院提起诉讼。</p>
      
      <h3>八、联系我们</h3>
      <p>如您对本协议有任何疑问，请通过平台公布的联系方式与我们联系。</p>
    `
  }
})

async function fetchAgreement() {
  loading.value = true
  try {
    const type = route.query.type || 'user'
    const res = await getAgreementApi(type)
    if (res.code === 200 && res.data) {
      content.value = res.data.content || res.data || defaultContent.value
    } else {
      content.value = defaultContent.value
    }
  } catch (error) {
    console.error('获取协议内容失败:', error)
    content.value = defaultContent.value
  } finally {
    loading.value = false
  }
}

watch(() => route.query.type, () => {
  fetchAgreement()
})

onMounted(fetchAgreement)
</script>

<style scoped>
.pc-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  height: 64px;
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-container {
  max-width: 1200px;
  margin: 0 auto;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}
.logo {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #409eff;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
}
.logo-icon {
  font-size: 24px;
}
.header-menu {
  display: flex;
  align-items: center;
  gap: 8px;
}
.main-content {
  max-width: 900px;
  margin: 0 auto;
  padding: 24px;
}
.agreement-page {
  padding: 20px 0;
}
.page-header {
  padding-top: 0;
  margin-bottom: 20px;
}
.back-label {
  font-weight: bold;
}
.agreement-card {
  min-height: 500px;
}
.agreement-title {
  font-size: 24px;
  text-align: center;
  margin: 0 0 24px 0;
  color: #303133;
}
.agreement-content {
  font-size: 14px;
  line-height: 1.8;
  color: #606266;
}
.agreement-content :deep(p) {
  margin: 0 0 16px 0;
  word-break: break-word;
}
.agreement-content :deep(h3) {
  margin: 24px 0 12px 0;
  font-size: 16px;
  font-weight: bold;
  color: #303133;
}
.agreement-content :deep(ul),
.agreement-content :deep(ol) {
  margin: 0 0 16px 0;
  padding-left: 24px;
}
.agreement-content :deep(li) {
  margin-bottom: 6px;
  line-height: 1.8;
}
.agreement-content :deep(a) {
  color: #409eff;
  text-decoration: none;
}
.agreement-content :deep(a:hover) {
  text-decoration: underline;
}
</style>

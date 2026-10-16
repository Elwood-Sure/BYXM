<template>
  <div class="page">
    <van-nav-bar :title="pageTitle" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div class="agreement-content">
      <template v-if="type === 'user'">
        <h2>用户协议</h2>
        <p>欢迎使用流浪动物救助领养平台！</p>
        <p><strong>一、服务说明</strong></p>
        <p>本平台致力于为流浪动物救助与领养提供信息发布和交流服务。用户在使用本平台服务前，请仔细阅读本协议的全部内容。</p>
        <p><strong>二、用户注册</strong></p>
        <p>1. 用户在注册时需提供真实、准确、完整的个人资料。</p>
        <p>2. 用户应妥善保管账号及密码，对账号下的所有行为负责。</p>
        <p><strong>三、用户行为规范</strong></p>
        <p>1. 用户不得发布虚假、欺诈、违法或违反公序良俗的信息。</p>
        <p>2. 用户不得利用平台从事任何非法活动。</p>
        <p>3. 用户应尊重动物生命，不得虐待、伤害动物。</p>
        <p><strong>四、领养须知</strong></p>
        <p>1. 领养人需具备饲养动物的经济能力和时间条件。</p>
        <p>2. 领养前请充分了解动物习性，确保能够承担起照顾责任。</p>
        <p>3. 领养后不得遗弃、虐待动物，需定期反馈领养情况。</p>
        <p><strong>五、知识产权</strong></p>
        <p>本平台的所有内容，包括但不限于文字、图片、音视频等，均受相关法律法规保护。</p>
        <p><strong>六、协议修改</strong></p>
        <p>本平台保留随时修改本协议的权利，修改后的协议将在平台上公布。</p>
        <p><strong>七、免责声明</strong></p>
        <p>本平台仅提供信息发布服务，不对用户之间的线下交易或领养行为承担责任。</p>
      </template>

      <template v-else>
        <h2>隐私政策</h2>
        <p>我们非常重视您的个人信息和隐私保护。本隐私政策将帮助您了解我们如何收集、使用和保护您的个人信息。</p>
        <p><strong>一、信息收集</strong></p>
        <p>1. 注册信息：当您注册账号时，我们会收集您的手机号、用户名等信息。</p>
        <p>2. 个人资料：您可以选择填写头像、昵称、联系方式等信息。</p>
        <p>3. 使用信息：我们会收集您的浏览记录、操作日志等使用信息。</p>
        <p><strong>二、信息使用</strong></p>
        <p>1. 用于提供、维护和改进我们的服务。</p>
        <p>2. 用于向您发送通知、消息和服务相关信息。</p>
        <p>3. 用于保障账号安全和平台安全。</p>
        <p><strong>三、信息保护</strong></p>
        <p>1. 我们采用行业标准的安全技术和管理措施保护您的个人信息。</p>
        <p>2. 未经您的同意，我们不会向第三方共享您的个人信息，法律法规要求的除外。</p>
        <p><strong>四、信息存储</strong></p>
        <p>您的个人信息将存储在中华人民共和国境内的服务器上。</p>
        <p><strong>五、您的权利</strong></p>
        <p>1. 您有权访问、更正、删除您的个人信息。</p>
        <p>2. 您有权注销账号。</p>
        <p>3. 您有权撤回授权同意。</p>
        <p><strong>六、未成年人保护</strong></p>
        <p>我们非常重视未成年人的个人信息保护。若您是未成年人，请在监护人的指导下使用本平台。</p>
        <p><strong>七、政策更新</strong></p>
        <p>我们可能会适时更新本隐私政策，更新后的政策将在平台上公布。</p>
        <p><strong>八、联系我们</strong></p>
        <p>如您对本隐私政策有任何疑问，请通过平台提供的联系方式与我们联系。</p>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const type = computed(() => route.query.type || 'user')

const pageTitle = computed(() => {
  return type.value === 'privacy' ? '隐私政策' : '用户协议'
})
</script>

<style scoped>
.agreement-content {
  padding: 16px;
}
.agreement-content h2 {
  font-size: 18px;
  font-weight: bold;
  color: #323233;
  margin: 0 0 16px;
  text-align: center;
}
.agreement-content p {
  font-size: 14px;
  color: #646566;
  line-height: 1.8;
  margin: 0 0 12px;
}
.agreement-content p strong {
  color: #323233;
}
</style>

<template>
  <el-footer class="pc-footer">
    <div class="footer-container">
      <div class="footer-info">
        <p class="footer-title">🐾 流浪动物救助领养平台</p>
        <p class="footer-desc">让每一个生命都能被温柔以待</p>
      </div>
      <div class="footer-links">
        <div class="link-group">
          <h4>关于我们</h4>
          <a href="#">平台介绍</a>
          <a href="#">联系我们</a>
          <a href="#">加入我们</a>
        </div>
        <div class="link-group">
          <h4>帮助中心</h4>
          <a href="#">领养指南</a>
          <a href="#">救助流程</a>
          <a href="#">常见问题</a>
        </div>
        <div class="link-group">
          <h4>友情链接</h4>
          <a href="#">动物保护协会</a>
          <a href="#">宠物医院联盟</a>
          <a href="#">志愿者招募</a>
        </div>
      </div>
    </div>
    <div class="footer-bottom">
      <p>© {{ currentYear }} 流浪动物救助领养平台 · 保留所有权利</p>
    </div>
  </el-footer>
</template>

<script setup>
const currentYear = new Date().getFullYear()
</script>

<style scoped>
.pc-footer {
  background: #2c3e50;
  color: #fff;
  padding: 0;
  height: auto;
  margin-top: 60px;
}
.footer-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 24px 24px;
  display: flex;
  justify-content: space-between;
  gap: 40px;
}
.footer-info {
  flex: 1;
}
.footer-title {
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 8px;
  color: #fff;
}
.footer-desc {
  font-size: 13px;
  color: #909399;
  margin: 0;
}
.footer-links {
  display: flex;
  gap: 60px;
}
.link-group h4 {
  font-size: 14px;
  color: #fff;
  margin: 0 0 12px;
  font-weight: 500;
}
.link-group a {
  display: block;
  font-size: 13px;
  color: #909399;
  text-decoration: none;
  line-height: 2;
  transition: color 0.2s;
}
.link-group a:hover {
  color: #409eff;
}
.footer-bottom {
  border-top: 1px solid #3d566e;
  padding: 16px 24px;
  text-align: center;
}
.footer-bottom p {
  margin: 0;
  font-size: 12px;
  color: #6c7a89;
}
@media (max-width: 768px) {
  .footer-container {
    flex-direction: column;
    gap: 24px;
  }
  .footer-links {
    flex-wrap: wrap;
    gap: 24px;
  }
}
</style>

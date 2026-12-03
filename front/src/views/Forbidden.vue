<template>
  <div class="app-page forbidden-page">
    <div class="forbidden-box">
      <h1>403</h1>
      <h2>暂无访问权限</h2>
      <p>当前账号没有访问该页面的权限，请切换租户或联系管理员调整角色权限。</p>
      <el-button type="primary" @click="$router.push('/dashboard')">返回首页</el-button>
    </div>
  </div>
</template>

<style scoped>
.forbidden-page {
  min-height: 520px;
  display: grid;
  place-items: center;
}

.forbidden-box {
  text-align: center;
  color: var(--text-primary);
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-dialog);
  box-shadow: var(--shadow-panel);
  padding: 48px 56px;
  max-width: 460px;
}

.forbidden-box h1 {
  margin: 0;
  font-size: 76px;
  font-weight: 600;
  letter-spacing: -0.04em;
  line-height: 1;
  color: var(--accent-cyan);
}

.forbidden-box h2 {
  margin: var(--space-4) 0 var(--space-2);
  font-size: 20px;
  letter-spacing: -0.02em;
}

.forbidden-box p {
  margin: 0 0 var(--space-6);
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1.6;
}
</style>

<template>
  <div class="layout-container">
    <aside class="sidebar">
      <div class="sidebar-header">
        <div class="logo-icon">AP</div>
        <span class="logo-text">{{ t('app.name') }}</span>
      </div>

      <nav class="sidebar-nav">
        <template v-for="item in navGroups" :key="item.key">
          <router-link
            v-if="!item.children?.length"
            :to="item.path"
            :aria-label="item.label"
            :title="item.label"
            class="nav-item"
            :class="{ active: isActivePath(item.path) }"
          >
            <component :is="item.icon" class="nav-icon" />
            <span class="nav-text">{{ item.label }}</span>
          </router-link>

          <div v-else class="nav-group" :class="{ open: isGroupOpen(item), active: hasActiveChild(item) }">
            <button class="nav-group-title" type="button" :aria-label="item.label" :aria-expanded="isGroupOpen(item)" @click="toggleGroup(item)">
              <component :is="item.icon" class="nav-icon" />
              <span class="nav-text">{{ item.label }}</span>
              <ArrowRight class="group-caret" aria-hidden="true" />
            </button>
            <div v-show="isGroupOpen(item)" class="nav-children">
              <router-link
                v-for="child in item.children"
                :key="child.key"
                :to="child.path"
                :aria-label="child.label"
                :title="child.label"
                class="nav-item nav-child"
                :class="{ active: isActivePath(child.path) }"
              >
                <component :is="child.icon" class="nav-icon" />
                <span class="nav-text">{{ child.label }}</span>
              </router-link>
            </div>
          </div>
        </template>
      </nav>

      <div class="sidebar-footer">
        <div class="user-info">
          <div class="user-avatar">{{ userInfo.username?.charAt(0)?.toUpperCase() || 'A' }}</div>
          <div class="user-details">
            <span class="user-name">{{ userInfo.realName || userInfo.username || 'Admin' }}</span>
            <span class="user-role">{{ t('common.admin') }}</span>
          </div>
        </div>
        <button class="logout-btn" @click="handleLogout" :title="t('common.logout')" :aria-label="t('common.logout')">
          <SwitchButton />
        </button>
      </div>
    </aside>

    <main class="main-content">
      <header class="main-header">
        <div class="header-left">
          <h2 class="page-title">{{ currentPageTitle }}</h2>
        </div>
        <div class="header-right">
          <el-select
            v-if="tenantOptions.length > 1"
            :model-value="currentTenantId"
            class="tenant-switch"
            size="small"
            @change="handleTenantChange"
          >
            <el-option
              v-for="tenant in tenantOptions"
              :key="tenant.id"
              :label="tenant.tenantName"
              :value="tenant.id"
            />
          </el-select>
          <div class="lang-switch">
            <button :class="{ active: locale === 'zh' }" @click="setLocale('zh')">中</button>
            <button :class="{ active: locale === 'en' }" @click="setLocale('en')">EN</button>
          </div>
          <div class="header-time mono">{{ currentTime }}</div>
        </div>
      </header>

      <div class="content-area">
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  ArrowRight,
  Bell,
  Box,
  Connection,
  Cpu,
  DataAnalysis,
  DataLine,
  Finished,
  FolderOpened,
  Key,
  MagicStick,
  Menu,
  Money,
  Monitor,
  OfficeBuilding,
  Promotion,
  SetUp,
  SwitchButton,
  Tickets,
  User,
  UserFilled
} from '@element-plus/icons-vue'
import { useI18n } from '../i18n'
import api from '../api'
import { filterNavByPermissions, readStoredUser } from '../utils/permissions'
import { clearAuth, setAuthToken, setStoredUser } from '../utils/authStorage'

const router = useRouter()
const route = useRoute()
const { locale, t, setLocale } = useI18n()

const currentUser = ref(readUser())
const openGroupKeys = ref(new Set(['group-workbench', 'group-automation', 'group-agent', 'group-operations']))
const fallbackNavGroups = computed(() => [
  {
    key: 'group-workbench',
    label: '工作台',
    icon: DataAnalysis,
    children: [
      navItem('/dashboard', t('nav.overview'), DataAnalysis)
    ]
  },
  {
    key: 'group-automation',
    label: '自动化交付',
    icon: Promotion,
    children: [
      navItem('/project-workspaces', '项目协作', Tickets),
      navItem('/automation', t('nav.automation'), Promotion),
      navItem('/badcases', '失败案例分析', DataAnalysis),
      navItem('/workflows', '工作流编排', Connection),
      navItem('/code-quality', t('nav.codeQuality'), Finished),
      navItem('/ai-output-governance', 'AI产出治理', Connection),
      navItem('/prompt-engineering', '提示词工程', MagicStick),
      navItem('/deploy-profiles', t('nav.deployProfiles'), SetUp)
    ]
  },
  {
    key: 'group-agent',
    label: 'Agent 能力',
    icon: Cpu,
    children: [
      navItem('/skills', t('nav.skills'), MagicStick),
      navItem('/memories', t('nav.memories'), Tickets),
      navItem('/agents', t('nav.agents'), Cpu),
      navItem('/agent-quality', t('nav.quality'), Finished),
      navItem('/agent-runs', '运行控制台', Monitor),
      navItem('/rag', t('nav.rag'), FolderOpened),
      navItem('/models', t('nav.models'), Box),
      navItem('/model-training', t('nav.modelTraining'), DataLine)
    ]
  },
  {
    key: 'group-operations',
    label: '运营观测',
    icon: Monitor,
    children: [
      navItem('/platform-analytics', '平台分析', DataAnalysis),
      navItem('/monitor', t('nav.monitor'), Monitor),
      navItem('/graph', t('nav.graph'), Connection),
      navItem('/benchmark', '数据集测评', DataAnalysis),
      navItem('/billing', t('nav.billing'), Money),
      navItem('/alerts', t('nav.alerts'), Bell),
      navItem('/audit-logs', t('nav.audit'), Tickets),
      navItem('/customers', t('nav.customers'), User),
      navItem('/invoke', t('nav.invoke'), MagicStick)
    ]
  },
  {
    key: 'group-system',
    label: '系统管理',
    icon: Menu,
    children: [
      navItem('/tenants', '租户管理', OfficeBuilding),
      navItem('/members', '成员管理', UserFilled),
      navItem('/roles', '角色权限', Key),
      navItem('/menus', '菜单权限', Menu)
    ]
  }
])

const iconMap = {
  Bell,
  Box,
  Connection,
  Cpu,
  DataAnalysis,
  DataLine,
  Finished,
  FolderOpened,
  Key,
  MagicStick,
  Menu,
  Money,
  Monitor,
  OfficeBuilding,
  Promotion,
  SetUp,
  Tickets,
  User,
  UserFilled
}

const navGroups = computed(() => {
  const menus = currentUser.value.menus || []
  if (!menus.length) return filterNavByPermissions(fallbackNavGroups.value, currentUser.value)
  return filterNavByPermissions(menus.map(toNavNode).filter(item => item.path || item.children.length), currentUser.value)
})

const currentPageTitle = computed(() => {
  const item = flattenNavGroups(navGroups.value).find(n => isActivePath(n.path))
  return item?.label || t('common.console')
})

const userInfo = computed(() => currentUser.value || {})
const tenantOptions = computed(() => currentUser.value.tenants || [])
const currentTenantId = computed(() => currentUser.value.tenant?.id)

function readUser() {
  return readStoredUser()
}

function navItem(path, label, icon) {
  const routePermissions = {
    '/dashboard': 'dashboard:view',
    '/platform-analytics': 'dashboard:view',
    '/project-workspaces': 'project-workspace:view',
    '/automation': 'automation:list',
    '/badcases': 'automation:list',
    '/workflows': 'workflow:manage',
    '/code-quality': 'code-quality:list',
    '/ai-output-governance': 'governance:list',
    '/prompt-engineering': 'prompt:list',
    '/deploy-profiles': 'automation:list',
    '/skills': 'skill:list',
    '/memories': 'memory:list',
    '/agents': 'agent:list',
    '/agent-quality': 'agent:list',
    '/agent-runs': 'agent:invoke',
    '/rag': 'rag:list',
    '/models': 'model:list',
    '/model-training': 'model:update',
    '/monitor': 'monitor:view',
    '/graph': 'graph:manage',
    '/benchmark': 'benchmark:view',
    '/billing': 'billing:view',
    '/alerts': 'alert:view',
    '/audit-logs': 'audit:view',
    '/customers': 'customer:manage',
    '/invoke': 'agent:invoke',
    '/tenants': 'tenant:manage',
    '/members': 'member:manage',
    '/roles': 'role:manage',
    '/menus': 'menu:manage'
  }
  return { key: path, path, label, icon, permissionCode: routePermissions[path], children: [] }
}

function toNavNode(menu) {
  return {
    key: menu.menuCode || menu.path || String(menu.id),
    path: menu.path,
    label: menu.menuName,
    icon: iconMap[menu.icon] || MagicStick,
    permissionCode: menu.path === '/project-workspaces' ? 'project-workspace:view' : menu.permissionCode,
    children: (menu.children || []).map(toNavNode).filter(item => item.path || item.children.length)
  }
}

function flattenNavGroups(items) {
  return items.flatMap(item => [
    ...(item.path ? [item] : []),
    ...flattenNavGroups(item.children || [])
  ])
}

function isActivePath(path) {
  return !!path && (route.path === path || (route.path.startsWith(path) && path !== '/'))
}

function hasActiveChild(group) {
  return flattenNavGroups(group.children || []).some(item => isActivePath(item.path))
}

function isGroupOpen(group) {
  return openGroupKeys.value.has(group.key) || hasActiveChild(group)
}

function toggleGroup(group) {
  const next = new Set(openGroupKeys.value)
  if (next.has(group.key)) {
    next.delete(group.key)
  } else {
    next.add(group.key)
  }
  openGroupKeys.value = next
}

const currentTime = ref('')
let timeInterval

const updateTime = () => {
  const now = new Date()
  currentTime.value = now.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false
  })
}

const handleLogout = () => {
  clearAuth()
  router.push('/login')
}

const handleTenantChange = async (tenantId) => {
  if (!tenantId || tenantId === currentTenantId.value) return
  const res = await api.switchTenant({ tenantId })
  const payload = res.data.data
  setAuthToken(payload.token)
  setStoredUser(payload)
  currentUser.value = payload
  router.push('/dashboard')
}

onMounted(() => {
  currentUser.value = readUser()
  updateTime()
  timeInterval = setInterval(updateTime, 1000)
})

onUnmounted(() => {
  if (timeInterval) clearInterval(timeInterval)
})
</script>

<style scoped>
.layout-container {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--bg-base);
}

.sidebar {
  width: 248px;
  height: 100vh;
  background: var(--glass-sidebar-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  border-right: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  position: relative;
  z-index: 100;
  flex-shrink: 0;
}

.sidebar-header {
  height: 56px;
  padding: 0 18px;
  display: flex;
  align-items: center;
  gap: 11px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  flex-shrink: 0;
}

.logo-icon {
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  border-radius: 8px;
  background: var(--accent-cyan);
  box-shadow: 0 2px 8px rgba(0, 113, 227, 0.26);
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: -0.02em;
}

.logo-text {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  letter-spacing: -0.02em;
}

.sidebar-nav {
  flex: 1;
  padding: 12px 10px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  overflow-y: auto;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-radius: 9px;
  color: var(--text-secondary);
  text-decoration: none;
  transition: background-color var(--transition-fast), color var(--transition-fast), box-shadow var(--transition-fast);
  position: relative;
  overflow: hidden;
}

.nav-group {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav-group-title {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 12px;
  border: 0;
  border-radius: 9px;
  color: var(--text-muted);
  font-size: 12px;
  font-weight: 600;
  background: transparent;
  cursor: pointer;
  text-align: left;
  transition: background-color var(--transition-fast), color var(--transition-fast);
}

.nav-group-title:hover,
.nav-group.active .nav-group-title {
  background: rgba(0, 0, 0, 0.035);
  color: var(--text-primary);
}

.group-caret {
  width: 14px;
  height: 14px;
  flex-shrink: 0;
  margin-left: auto;
  font-size: 12px;
  color: var(--text-muted);
  transform: rotate(0deg);
  transition: transform var(--transition-fast);
}

.nav-group.open .group-caret {
  transform: rotate(90deg);
}

.nav-children {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-left: 4px;
}

.nav-child {
  padding-left: 26px;
}

.nav-item::before {
  display: none;
}

.nav-item:hover {
  background: rgba(0, 0, 0, 0.045);
  color: var(--text-primary);
}

.nav-item.active {
  background: #ffffff;
  color: var(--accent-cyan);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.07), 0 1px 1px rgba(0, 0, 0, 0.04);
}

.nav-item.active .nav-text {
  font-weight: 600;
}

.nav-icon {
  width: 18px;
  height: 18px;
  flex-shrink: 0;
  opacity: 0.88;
}

.nav-item.active .nav-icon {
  opacity: 1;
}

.nav-text {
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 13.5px;
  font-weight: 500;
  letter-spacing: -0.005em;
}

.sidebar-footer {
  padding: 12px 14px;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-info {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(0, 113, 227, 0.12);
  color: var(--accent-cyan);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  font-size: 13px;
  flex-shrink: 0;
}

.user-details {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-role {
  font-size: 11px;
  color: var(--text-muted);
}

.logout-btn {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: transparent;
  border: 1px solid transparent;
  color: var(--text-muted);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background-color var(--transition-fast), color var(--transition-fast);
  flex-shrink: 0;
}

.logout-btn:hover {
  background: #ffecee;
  color: var(--accent-red);
}

.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
  position: relative;
  background: var(--bg-base);
}

.main-header {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  z-index: 40;
  height: 56px;
  padding: 0 var(--space-6);
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--border-color);
  background: var(--glass-header-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  gap: var(--space-4);
}

.header-left {
  display: flex;
  align-items: center;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.tenant-switch {
  width: 156px;
}

.lang-switch {
  display: inline-flex;
  padding: 2px;
  border-radius: 8px;
  background: var(--bg-segmented);
  gap: 2px;
}

.lang-switch button {
  min-width: 38px;
  height: 26px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
  font-size: 12px;
  font-weight: 500;
  transition: background-color var(--transition-fast), color var(--transition-fast), box-shadow var(--transition-fast);
}

.lang-switch button.active {
  background: #ffffff;
  color: var(--text-primary);
  font-weight: 600;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1), 0 1px 1px rgba(0, 0, 0, 0.04);
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: -0.015em;
  color: var(--text-primary);
}

.header-time {
  font-size: 12px;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}

.content-area {
  flex: 1;
  padding-top: 56px;
  overflow-y: auto;
  background: var(--bg-base);
}

@media (max-width: 768px) {
  .sidebar {
    width: 72px;
  }

  .logo-text,
  .nav-text,
  .user-details {
    display: none;
  }

  .sidebar-header {
    justify-content: center;
    padding: 0 var(--space-3);
  }

  .nav-item {
    justify-content: center;
    padding: 10px;
  }

  .nav-group-title {
    justify-content: center;
    padding: 10px;
  }

  .group-caret {
    display: none;
  }

  .nav-children {
    padding-left: 0;
  }

  .nav-child {
    padding: 10px;
  }

  .header-time {
    display: none;
  }

  .main-header {
    padding: 0 var(--space-4);
  }

  .sidebar-footer {
    flex-direction: column;
    gap: var(--space-2);
  }

  .user-info {
    justify-content: center;
  }

  .logout-btn {
    width: 100%;
  }
}

.logout-btn svg {
  width: 18px;
  height: 18px;
}
</style>

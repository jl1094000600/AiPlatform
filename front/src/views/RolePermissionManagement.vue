<template>
  <div class="app-page admin-page">
    <header class="page-head">
      <div>
        <h2>角色权限</h2>
      </div>
    </header>

    <div class="split">
      <el-card shadow="never">
        <template #header>角色</template>
        <el-table :data="roles" highlight-current-row @current-change="selectRole">
          <el-table-column prop="roleName" label="角色名称" />
          <el-table-column prop="roleCode" label="编码" />
        </el-table>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="card-head">
            <span>权限配置</span>
            <el-button type="primary" :disabled="!selectedRole" @click="savePermissions">保存</el-button>
          </div>
        </template>
        <el-checkbox-group v-model="selectedPermissionIds">
          <div class="permission-grid">
            <el-checkbox v-for="permission in permissions" :key="permission.id" :label="permission.id">
              {{ permission.permissionName }} / {{ permission.permissionCode }}
            </el-checkbox>
          </div>
        </el-checkbox-group>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'

const roles = ref([])
const permissions = ref([])
const selectedRole = ref(null)
const selectedPermissionIds = ref([])

async function loadAll() {
  const [roleRes, permissionRes] = await Promise.all([
    api.getTenantRoles(),
    api.getTenantPermissions()
  ])
  roles.value = roleRes.data.data || []
  permissions.value = permissionRes.data.data || []
}

async function selectRole(role) {
  selectedRole.value = role
  selectedPermissionIds.value = []
  if (!role?.id) return
  const res = await api.getRolePermissions(role.id)
  selectedPermissionIds.value = res.data.data || []
}

async function savePermissions() {
  await api.updateRolePermissions(selectedRole.value.id, selectedPermissionIds.value)
  ElMessage.success('权限已保存')
}

onMounted(loadAll)
</script>

<style scoped>
.admin-page { display: flex; flex-direction: column; gap: var(--space-4); }
.page-head h2 { margin: 0; font-size: 24px; letter-spacing: -0.022em; }
.page-head p { margin: 4px 0 0; color: var(--text-muted); font-size: 14px; }
.split { display: grid; grid-template-columns: 360px 1fr; gap: var(--space-4); }
.card-head { display: flex; justify-content: space-between; align-items: center; }
.permission-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--space-3) var(--space-4); }
</style>

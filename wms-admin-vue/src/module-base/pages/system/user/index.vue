<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.user" placeholder="登录名" clearable class="filter-md" @keyup.enter="search" />
        <el-input v-model="query.name" placeholder="姓名" clearable class="filter-md" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="状态" clearable class="filter-xs" @change="search">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button type="primary" @click="openCreate">新增用户</el-button>
        </div>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small" row-key="id">
        <el-table-column label="用户" min-width="190">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="28" class="user-avatar">{{ (row.name || row.username || 'U').slice(0, 1) }}</el-avatar>
              <div class="user-text">
                <span class="user-name">{{ row.name || row.username }}</span>
                <span class="user-login">@{{ row.username }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="roleCode" label="角色" width="140">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.roleCode === 'ADMIN' ? 'primary' : 'info'">
              {{ roleLabel(row.roleCode) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.email || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              :loading="row.__loading"
              :disabled="row.username === 'admin'"
              @change="val => toggleStatus(row, Boolean(val))"
            />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createTime) || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="130">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.username !== 'admin'" link type="danger" @click="remove(row)">删除</el-button>
            <span v-else class="locked">不可删除</span>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="没有符合条件的用户，检查筛选条件或新增账号" :image-size="72" />
        </template>
      </el-table>
      <div class="wms-pager">
        <el-pagination
          v-model:current-page="page.current"
          v-model:page-size="page.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          background
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.mode === 'create' ? '新增用户' : '编辑用户'" width="580px" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px" class="form-grid">
        <el-form-item label="登录名" prop="username">
          <el-input v-model="form.username" :disabled="dialog.mode === 'edit'" maxlength="50" placeholder="如 zhangsan" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" maxlength="50" placeholder="真实姓名或岗位名" />
        </el-form-item>
        <el-form-item label="角色" prop="roleCode">
          <el-select v-model="form.roleCode" class="w-full" placeholder="选择角色">
            <el-option v-for="role in roles" :key="role.code" :label="role.name" :value="role.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" maxlength="100" placeholder="选填" />
        </el-form-item>
        <el-form-item :label="dialog.mode === 'create' ? '初始密码' : '重置密码'" :prop="dialog.mode === 'create' ? 'password' : undefined">
          <el-input v-model="form.password" type="password" show-password maxlength="50" :placeholder="dialog.mode === 'create' ? '至少 6 位' : '留空表示不修改'" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="简介" class="span-2">
          <el-input v-model="form.introduction" type="textarea" :rows="2" maxlength="255" show-word-limit placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createUser, deleteUser, getRoleOptions, getUserPage, updateUser, type WmsUser } from '@/module-base/api/user-admin'

defineOptions({ name: 'UserAdmin' })

interface RoleOption {
  code: string
  name: string
}

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ user: '', name: '', status: '' })
const roles = ref<RoleOption[]>([
  { code: 'ADMIN', name: '租户管理员' },
  { code: 'STORE_MANAGER', name: '仓管员' },
  { code: 'OPERATOR', name: '作业员' },
  { code: 'AUDITOR', name: '审核员' }
])

const dialog = reactive<{ visible: boolean; mode: 'create' | 'edit'; saving: boolean }>({
  visible: false,
  mode: 'create',
  saving: false
})
const formRef = ref<FormInstance>()
const form = reactive<WmsUser>(emptyForm())

const rules: FormRules = {
  username: [{ required: true, message: '请输入登录名', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请选择角色', trigger: 'change' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  password: [
    {
      validator: (_rule, value, callback) => {
        if (dialog.mode === 'create' && !value) {
          callback(new Error('请输入初始密码'))
          return
        }
        if (value && String(value).length < 6) {
          callback(new Error('密码至少 6 位'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function emptyForm(): WmsUser {
  return { username: '', name: '', password: '', email: '', roleCode: 'OPERATOR', status: 1, introduction: '' }
}

function roleLabel(code?: string) {
  return roles.value.find(role => role.code === code)?.name || code || '未分配'
}

function formatTime(value?: string) {
  return value ? value.slice(0, 16).replace('T', ' ') : ''
}

async function load() {
  loading.value = true
  try {
    const res: any = await getUserPage({
      current: page.current,
      size: page.size,
      user: query.user || undefined,
      name: query.name || undefined,
      status: query.status === '' ? undefined : query.status
    })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally {
    loading.value = false
  }
}

function search() {
  page.current = 1
  load()
}

function reset() {
  Object.assign(query, { user: '', name: '', status: '' })
  search()
}

async function loadRoles() {
  try {
    const res: any = await getRoleOptions()
    const list = res.data || []
    if (list.length) {
      roles.value = list.map((item: any) => ({ code: item.code, name: item.name }))
    }
  } catch {
    // 角色接口不可用时保留内置四个角色，建号链路不断
  }
}

function openCreate() {
  dialog.mode = 'create'
  Object.assign(form, emptyForm())
  dialog.visible = true
}

function openEdit(row: any) {
  dialog.mode = 'edit'
  Object.assign(form, emptyForm(), {
    username: row.username,
    name: row.name,
    roleCode: row.roleCode || 'OPERATOR',
    email: row.email || '',
    password: '',
    status: row.status ?? 1,
    introduction: row.introduction || ''
  })
  dialog.visible = true
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  dialog.saving = true
  try {
    if (dialog.mode === 'create') {
      await createUser({ ...form })
      ElMessage.success('用户已创建')
    } else {
      await updateUser(form.username, { ...form })
      ElMessage.success('用户已更新')
    }
    dialog.visible = false
    load()
  } finally {
    dialog.saving = false
  }
}

async function toggleStatus(row: any, enabled: boolean) {
  row.__loading = true
  try {
    await updateUser(row.username, { username: row.username, status: enabled ? 1 : 0 })
    row.status = enabled ? 1 : 0
    ElMessage.success(enabled ? '已启用' : '已停用')
  } finally {
    row.__loading = false
  }
}

async function remove(row: any) {
  const action = await ElMessageBox.confirm(`确认删除用户「${row.username}」？删除后不能登录。`, '删除用户', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => 'cancel')
  if (action === 'cancel') {
    return
  }
  await deleteUser(row.username)
  ElMessage.success('用户已删除')
  if (rows.value.length === 1 && page.current > 1) {
    page.current -= 1
  }
  load()
}

onMounted(() => {
  loadRoles()
  load()
})
</script>

<style scoped>
.filter-md {
  width: 150px;
}

.filter-xs {
  width: 110px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.user-avatar {
  flex: none;
  background: var(--wms-primary-light);
  color: var(--wms-primary);
  font-size: var(--font-12);
}

.user-text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.user-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-13);
  line-height: 18px;
}

.user-login {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--wms-text-secondary);
  font-size: 11px;
  line-height: 16px;
}

.locked {
  margin-left: var(--space-2);
  color: var(--wms-text-placeholder);
  font-size: var(--font-12);
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 var(--space-4);
}

.span-2 {
  grid-column: span 2;
}

.w-full {
  width: 100%;
}

@media (max-width: 700px) {
  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .span-2 {
    grid-column: auto;
  }
}
</style>

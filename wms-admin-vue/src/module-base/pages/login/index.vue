<template>
  <div class="login-page">
    <div class="login-card">
      <aside class="login-brand">
        <div class="brand-mark">心</div>
        <h1 class="brand-title">心飞 WMS</h1>
        <p class="brand-desc">仓储管理系统 · 多租户 · 移动 PDA</p>
        <ul class="brand-points">
          <li>仓库 / 库区 / 库位一体化管理</li>
          <li>入库、出库、盘点全流程可追溯</li>
          <li>AI 智能体与 IOT 设备监控</li>
        </ul>
      </aside>

      <section class="login-form">
        <h2 class="form-title">登录</h2>
        <p class="form-subtitle">请使用租户编码 + 账号密码登录</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
          <el-form-item label="租户编码" prop="tenantCode">
            <el-input v-model="form.tenantCode" placeholder="默认 default" clearable />
          </el-form-item>
          <el-form-item label="登录名" prop="user">
            <el-input v-model="form.user" placeholder="请输入登录名" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码" prop="pwd">
            <el-input
              v-model="form.pwd"
              type="password"
              show-password
              placeholder="请输入密码"
              @keyup.enter="handleLogin"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-checkbox v-model="remember" class="remember">记住租户编码</el-checkbox>
        </el-form>

        <el-button type="primary" class="login-btn" :loading="loading" @click="handleLogin">
          立即登录
        </el-button>
        <p class="login-tip">开发环境默认账号：admin / 123456</p>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { UserModule } from '@/store/modules/user'
import { PermissionModule } from '@/store/modules/permission'
import { registerAsyncRoutes } from '@/router'

defineOptions({ name: 'Login' })

const REMEMBER_KEY = 'xfwms_tenant_code'

const router = useRouter()
const route = useRoute()
const formRef = ref<FormInstance>()
const loading = ref(false)
const remember = ref(true)

const form = reactive({
  tenantCode: localStorage.getItem(REMEMBER_KEY) || 'default',
  user: 'admin',
  pwd: '123456'
})

const rules: FormRules = {
  tenantCode: [{ required: true, message: '请输入租户编码', trigger: 'blur' }],
  user: [{ required: true, message: '请输入登录名', trigger: 'blur' }],
  pwd: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

onMounted(() => {
  formRef.value?.clearValidate()
})

async function handleLogin() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    await UserModule.Login({ user: form.user, pwd: form.pwd, tenantCode: form.tenantCode })
    if (remember.value) {
      localStorage.setItem(REMEMBER_KEY, form.tenantCode)
    } else {
      localStorage.removeItem(REMEMBER_KEY)
    }
    const redirect = (route.query.redirect as string) || '/'
    const permitted = PermissionModule.GenerateRoutes(UserModule.roles, UserModule.permissions)
    registerAsyncRoutes(permitted)
    await router.push(redirect)
    // 深链登录时路由是登录后才挂载的，重新加载一次确保子路由正确渲染
    if (redirect !== '/' && redirect !== '/dashboard') {
      window.location.reload()
    }
  } catch (e: any) {
    ElMessage({ message: e?.message || '登录失败', type: 'error' })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f6f7f9;
  padding: 24px;
}

.login-card {
  width: 880px;
  min-height: 480px;
  display: flex;
  background: #fff;
  border: 1px solid var(--wms-border);
  border-radius: 6px;
  overflow: hidden;
}

.login-brand {
  width: 400px;
  background: #0f172a;
  color: #fff;
  padding: 48px 40px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 4px;
  background: var(--wms-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
}

.brand-title {
  font-size: 22px;
  font-weight: 600;
  margin: 4px 0 0;
}

.brand-desc {
  font-size: 12px;
  color: #94a3b8;
  margin: 0;
}

.brand-points {
  margin: 24px 0 0;
  padding-left: 16px;
  font-size: 12px;
  line-height: 24px;
  color: #cbd5e1;
}

.login-form {
  flex: 1;
  padding: 40px 40px 32px;
  display: flex;
  flex-direction: column;
}

.form-title {
  font-size: 18px;
  font-weight: 600;
  margin: 0;
}

.form-subtitle {
  font-size: 12px;
  color: var(--wms-text-secondary);
  margin: 4px 0 24px;
}

.remember {
  margin-bottom: 12px;
}

.login-btn {
  width: 100%;
  height: 36px;
}

.login-tip {
  margin: 12px 0 0;
  font-size: 12px;
  color: var(--wms-text-secondary);
}

@media (max-width: 900px) {
  .login-card {
    width: 100%;
    min-height: auto;
    flex-direction: column;
  }
  .login-brand {
    width: 100%;
    padding: 24px;
  }
  .brand-points {
    display: none;
  }
}
</style>

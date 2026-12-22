<template>
  <div class="login-page">
    <div class="login-card">
      <aside class="login-brand">
        <img class="brand-logo" src="/img/brand/itxinfei-wms-logo-horizontal-dark.svg" alt="心飞 WMS" />
        <p class="brand-desc">多租户仓储作业系统</p>
        <dl class="brand-spec">
          <div class="brand-spec-row">
            <dt>作业链路</dt>
            <dd>收货、上架、拣货、交接、盘点</dd>
          </div>
          <div class="brand-spec-row">
            <dt>管理范围</dt>
            <dd>库区、库位、库存、损益</dd>
          </div>
          <div class="brand-spec-row">
            <dt>使用方式</dt>
            <dd>Web 后台与 PDA 作业端</dd>
          </div>
        </dl>
        <div class="brand-tags">
          <span class="brand-tag">多租户</span>
          <span class="brand-tag">移动 PDA</span>
        </div>
      </aside>

      <section class="login-form">
        <h1 class="form-title">登录管理端</h1>
        <p class="form-subtitle">请使用租户编码和账号密码登录</p>

        <div v-if="isDemo" class="demo-hint" role="status">
          <p class="demo-hint-title">演示环境 · 心飞软件</p>
          <p>演示账号已预填：账号 <b>admin</b>、密码 <b>123456</b>、租户编码 <b>DEMO</b>，不用手输，直接点「立即登录」进入后台。</p>
        </div>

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
        <p v-if="isDev" class="login-tip">开发环境默认账号：admin / 123456</p>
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

const REMEMBER_KEY = 'itxinfei-wms_tenant_code'

const router = useRouter()
const route = useRoute()
const formRef = ref<FormInstance>()
const loading = ref(false)
const remember = ref(true)
const isDev = import.meta.env.DEV
const isDemo = import.meta.env.VITE_DEMO === 'true'
const DEMO_DEFAULT = { tenantCode: 'DEMO', user: 'admin', pwd: '123456' }

const form = reactive({
  tenantCode: isDemo ? DEMO_DEFAULT.tenantCode : localStorage.getItem(REMEMBER_KEY) || (isDev ? 'default' : ''),
  user: isDemo ? DEMO_DEFAULT.user : isDev ? 'admin' : '',
  pwd: isDemo ? DEMO_DEFAULT.pwd : isDev ? '123456' : ''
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
    // 路由已在当前实例挂载，直接跳转即可；reload 会丢失刚登录的页面状态，并和后续导航抢时序
    await router.replace(redirect)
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
  background: var(--wms-bg);
  padding: var(--space-6);
}

.login-card {
  width: 880px;
  min-height: 480px;
  display: flex;
  background: var(--wms-panel);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.login-brand {
  width: 400px;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: 48px 40px;
  background: var(--wms-brand-dark);
  color: var(--wms-on-brand);
}

.brand-logo {
  width: 240px;
  height: 80px;
  display: block;
  margin: 0 0 var(--space-1);
}

.brand-desc {
  margin: 0;
  color: var(--wms-on-brand-muted);
  font-size: var(--font-13);
  line-height: var(--line-18);
}

.brand-spec {
  display: flex;
  flex-direction: column;
  margin: var(--space-5) 0 0;
}

.brand-spec-row {
  padding: var(--space-3) 0;
  border-top: 1px solid var(--wms-on-brand-line);
}

.brand-spec-row:last-child {
  padding-bottom: 0;
}

.brand-spec dt {
  color: var(--wms-on-brand-muted);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.brand-spec dd {
  margin: var(--space-1) 0 0;
  color: var(--wms-on-brand-body);
  font-size: var(--font-13);
  line-height: var(--line-18);
}

.brand-tags {
  display: flex;
  gap: var(--space-2);
  margin: auto 0 0;
}

.brand-tag {
  padding: var(--space-1) var(--space-2);
  border: 1px solid var(--wms-on-brand-line);
  border-radius: var(--radius-sm);
  color: var(--wms-on-brand-body);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.login-form {
  flex: 1;
  padding: 40px 40px 32px;
  display: flex;
  flex-direction: column;
}

.form-title {
  margin: 0;
  font-size: var(--font-16);
  font-weight: 600;
  line-height: var(--line-24);
}

.form-subtitle {
  margin: var(--space-1) 0 var(--space-6);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.remember {
  margin-bottom: var(--space-3);
}

.demo-hint {
  margin: 0 0 var(--space-4);
  padding: var(--space-3);
  background: var(--wms-warning-light);
  border: 1px solid var(--wms-warning);
  border-radius: var(--radius-sm);
  color: var(--wms-warning-strong);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.demo-hint p {
  margin: 0;
}

.demo-hint-title {
  margin-bottom: var(--space-1);
  font-weight: 600;
}

.demo-hint b {
  font-weight: 600;
}

.login-btn {
  width: 100%;
  height: 36px;
}

.login-tip {
  margin: var(--space-3) 0 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

@media (max-width: 900px) {
  .login-card {
    width: 100%;
    min-height: auto;
    flex-direction: column;
  }
  .login-brand {
    width: 100%;
    padding: var(--space-6);
  }
  .brand-spec,
  .brand-tags {
    display: none;
  }
  .login-form {
    padding: var(--space-6);
  }
}
</style>

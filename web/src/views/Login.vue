<template>
  <div class="login-page">
    <section class="login-brand">
      <div class="login-logo">
        <div class="mark">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
            <path d="M20 4c-8.5.4-14 4-14 10.5 0 2.4 1.3 4.3 3.6 5 4.7 1.4 9.6-2.3 10.4-15.5Z" fill="#fff" fill-opacity=".94"/>
            <path d="M5 21c2.2-5.3 5.3-8.9 10.2-11.2" stroke="#2f7a3d" stroke-width="1.6" stroke-linecap="round"/>
          </svg>
        </div>
        <span>绿循 CYCLE</span>
      </div>

      <div class="login-hero">
        <span class="eyebrow">RECYCLE DIGITAL SAAS · 再生资源数字化</span>
        <h1>让每一公斤废料<br /><em>都有据可查</em></h1>
        <p>
          覆盖「收货 · 计量 · 分拣打包 · 出货」全链路。锁价快照、称重留证、批次核算、B 端账期，
          把回收生意里说不清的账，变成看得清的数据。
        </p>
        <div class="login-metrics">
          <div>
            <div class="num">9<span>端</span></div>
            <div class="label">平台 / 后台 / 小程序协同</div>
          </div>
          <div>
            <div class="num">4<span>条</span></div>
            <div class="label">核心业务闭环</div>
          </div>
          <div>
            <div class="num">99.9<span>%</span></div>
            <div class="label">核心交易链路可用性</div>
          </div>
        </div>
      </div>

      <div class="login-foot">© 2026 绿循再生资源 · 多租户 SaaS 平台 · 数据仅用于演示</div>
    </section>

    <section class="login-form-side">
      <div class="login-card">
        <h2>欢迎回来</h2>
        <p class="desc">选择入口，登录你的数字化回收工作台</p>

        <div class="console-switch">
          <button :class="{ active: form.userType === 'PLATFORM' }" @click="switchConsole('PLATFORM')">平台运营端</button>
          <button :class="{ active: form.userType === 'TENANT' }" @click="switchConsole('TENANT')">租户后台</button>
        </div>

        <el-form @submit.prevent="submit">
          <el-form-item v-if="form.userType === 'TENANT'">
            <el-input v-model="form.tenantCode" size="large" placeholder="企业编码，如 LX202601">
              <template #prefix><el-icon><OfficeBuilding /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.username" size="large" placeholder="账号">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" size="large" type="password" show-password placeholder="密码" @keyup.enter="submit">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <div class="captcha-row">
              <el-input v-model="form.captchaCode" size="large" maxlength="4" placeholder="图形验证码" @keyup.enter="submit" />
              <img v-if="captchaImg" :src="captchaImg" class="captcha-img" alt="验证码" @click="loadCaptcha" title="点击刷新" />
              <div v-else class="captcha-img" style="display:grid;place-items:center;color:#9bb0a5;font-size:12px" @click="loadCaptcha">加载中</div>
            </div>
          </el-form-item>
          <el-button class="login-submit" type="primary" :loading="loading" @click="submit">
            进入{{ form.userType === 'PLATFORM' ? '平台运营端' : '租户后台' }}
          </el-button>
        </el-form>

        <div class="demo-tip">
          <b>演示账号</b><br />
          <span v-if="form.userType === 'PLATFORM'">平台超管：admin / Admin@123</span>
          <span v-else>租户管理员：tadmin / Admin@123 · 企业编码 LX202601</span>
          <br /><span style="color:#93a69c">账号密码已自动填入，可直接登录</span>
        </div>

        <div style="text-align:center; margin-top:14px">
          <el-button link type="primary" @click="router.push('/site')">访问品牌官网 →</el-button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const captchaImg = ref('')

const form = reactive({
  userType: 'TENANT',
  tenantCode: 'LX202601',
  username: 'tadmin',
  password: 'Admin@123',
  captchaKey: '',
  captchaCode: ''
})

const loadCaptcha = async () => {
  const data: any = await authApi.captcha()
  captchaImg.value = data.image
  form.captchaKey = data.key
  form.captchaCode = ''
}

const switchConsole = (type: string) => {
  form.userType = type
  if (type === 'PLATFORM') {
    form.username = 'admin'
    form.password = 'Admin@123'
    form.tenantCode = ''
  } else {
    form.username = 'tadmin'
    form.password = 'Admin@123'
    form.tenantCode = 'LX202601'
  }
  loadCaptcha()
}

const submit = async () => {
  if (!form.captchaCode) {
    ElMessage.warning('请输入图形验证码')
    return
  }
  loading.value = true
  try {
    const user: any = await auth.login({ ...form })
    ElMessage.success(`欢迎回来，${user.displayName || user.username}`)
    router.push(auth.homePath)
  } catch (e) {
    loadCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(loadCaptcha)
</script>

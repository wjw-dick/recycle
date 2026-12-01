<template>
  <div class="site">
    <header class="site-nav">
      <div class="site-inner nav-inner">
        <div class="site-logo" @click="$router.push('/site')">
          <div class="mark">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none">
              <path d="M20 4c-8.5.4-14 4-14 10.5 0 2.4 1.3 4.3 3.6 5 4.7 1.4 9.6-2.3 10.4-15.5Z" fill="#fff" fill-opacity=".94"/>
              <path d="M5 21c2.2-5.3 5.3-8.9 10.2-11.2" stroke="#2f7a3d" stroke-width="1.6" stroke-linecap="round"/>
            </svg>
          </div>
          <div>
            <div class="logo-text">绿循 CYCLE</div>
            <div class="logo-sub">RECYCLE DIGITAL SAAS</div>
          </div>
        </div>
        <nav class="site-links">
          <a href="#price">今日价目</a>
          <a href="#process">服务流程</a>
          <a href="#coverage">覆盖区域</a>
          <a href="#enterprise">企业合作</a>
        </nav>
        <div class="nav-actions">
          <span class="nav-phone">400-800-2026</span>
          <el-button type="primary" @click="$router.push('/login')">登录工作台</el-button>
        </div>
      </div>
    </header>

    <section class="hero">
      <div class="site-inner hero-inner">
        <div class="hero-copy">
          <span class="eyebrow">再生资源 · 数字化回收服务</span>
          <h1>让废品回收<br /><em>成为一门看得清的生意</em></h1>
          <p>
            上门回收、到站交投、企业清运三种收货方式；称重留证、价格锁版、批次核算、B 端账期，
            每一公斤货都能查到从哪来、按什么价收、卖给了谁、赚了多少。
          </p>
          <div class="hero-actions">
            <el-button size="large" class="hero-btn" @click="callPhone">
              <el-icon><PhoneFilled /></el-icon> 电话预约上门
            </el-button>
            <el-button size="large" plain class="hero-ghost" @click="scrollTo('enterprise')">企业清运合作</el-button>
          </div>
          <div class="hero-metrics">
            <div><b>9</b><span>端协同</span></div>
            <div><b>4</b><span>条业务闭环</span></div>
            <div><b>99.9%</b><span>核心链路可用</span></div>
            <div><b>800</b><span>峰值 QPS</span></div>
          </div>
        </div>

        <div class="price-board">
          <div class="board-head">
            <div>
              <div class="board-title">今日参考价</div>
              <div class="board-sub">数据来自价格表实时下发</div>
            </div>
            <span class="live-dot">实时</span>
          </div>
          <div class="board-rows">
            <div v-for="p in topPrices" :key="p.category" class="board-row">
              <div class="p-name">{{ p.category }}</div>
              <div class="p-unit">元 / {{ p.unit }}</div>
              <div class="p-price">{{ Number(p.price).toFixed(2) }}</div>
              <span class="p-tag">参考价</span>
            </div>
          </div>
          <div class="board-foot">
            <span>更新时间 {{ updatedText }}</span>
            <span>实际以现场称重结算为准</span>
          </div>
        </div>
      </div>
    </section>

    <section id="price" class="section">
      <div class="site-inner">
        <div class="section-head">
          <div>
            <span class="section-eyebrow">TODAY'S PRICE</span>
            <h2>价目透明，下单锁价</h2>
            <p>下单瞬间锁定价格快照，30 分钟内有效；称重完成后按快照价结算，调价不影响历史订单。</p>
          </div>
          <span class="update-chip">更新于 {{ updatedText }}</span>
        </div>
        <div class="price-grid">
          <div v-for="p in prices" :key="p.category" class="price-card">
            <div class="pc-top">
              <span class="pc-name">{{ p.category }}</span>
              <span class="pc-unit">{{ p.unit }}</span>
            </div>
            <div class="pc-price"><small>¥</small>{{ Number(p.price).toFixed(2) }}</div>
            <div class="pc-foot">参考价 · 含税</div>
          </div>
        </div>
        <p class="disclaimer">
          价格说明：以上为平台参考价，受品类、纯度、水分、站点与市场行情影响，实际结算以回收员现场称重与扣杂结果为准。危废（废电池、废矿物油、医疗废物）不在回收范围。
        </p>
      </div>
    </section>

    <section id="process" class="section section-alt">
      <div class="site-inner">
        <div class="section-head center">
          <span class="section-eyebrow">HOW IT WORKS</span>
          <h2>四步完成一次回收</h2>
          <p>简单、透明、可追溯。居民与商户都能用。</p>
        </div>
        <div class="steps">
          <div class="step">
            <div class="step-no">01</div>
            <h3>在线下单</h3>
            <p>选择品类、预估重量与上门时段，系统即刻锁定当前价格。</p>
          </div>
          <div class="step">
            <div class="step-no">02</div>
            <h3>上门称重</h3>
            <p>回收员携带经检定电子秤上门，双向读数，拍照留证。</p>
          </div>
          <div class="step">
            <div class="step-no">03</div>
            <h3>确认结算</h3>
            <p>现场确认品类、净重与扣杂，客户签字后实时结算到账。</p>
          </div>
          <div class="step">
            <div class="step-no">04</div>
            <h3>入库出售</h3>
            <p>货物入库分拣打包，按批次核算成本，流向与毛利全程可查。</p>
          </div>
        </div>
      </div>
    </section>

    <section id="coverage" class="section">
      <div class="site-inner coverage">
        <div>
          <span class="section-eyebrow">SERVICE AREA</span>
          <h2>先查一查，是否在你楼下</h2>
          <p class="coverage-desc">输入小区、写字楼或园区名称，立即判断是否在服务范围内。未覆盖区域可登记需求，开通后第一时间通知。</p>
          <div class="coverage-form">
            <el-input v-model="address" size="large" placeholder="如：西溪社区 / 华星时代广场" @keyup.enter="checkCoverage" />
            <el-button type="primary" size="large" @click="checkCoverage">查询服务范围</el-button>
          </div>
          <div v-if="coverageResult" class="coverage-result" :class="coverageResult.covered ? 'ok' : 'no'">
            <el-icon><component :is="coverageResult.covered ? 'CircleCheckFilled' : 'WarningFilled'" /></el-icon>
            <div>
              <b>{{ coverageResult.covered ? '已覆盖' : '暂未覆盖' }}</b>
              <span>{{ coverageResult.message }}</span>
            </div>
          </div>
          <p class="coverage-note">演示环境按关键词模拟，生产环境接入地图围栏与站点服务半径计算。</p>
        </div>
        <div class="coverage-map">
          <div class="map-grid"></div>
          <div class="map-zone z1"></div>
          <div class="map-zone z2"></div>
          <div class="map-zone z3"></div>
          <span class="map-label l1">城东总站 · 5km</span>
          <span class="map-label l2">城西分站 · 4km</span>
        </div>
      </div>
    </section>

    <section id="enterprise" class="section">
      <div class="site-inner">
        <div class="enterprise-card">
          <div>
            <span class="section-eyebrow light">FOR BUSINESS</span>
            <h2>企业清运，从一纸合同到一张对账单</h2>
            <p>面向产废企业、物业、商超与园区，提供定期清运、整厂清运与月结对账。合同、排期、过磅、企业确认、开票回款全流程线上化。</p>
            <div class="ent-features">
              <span><el-icon><Check /></el-icon>定期清运排期</span>
              <span><el-icon><Check /></el-icon>电子对账单</span>
              <span><el-icon><Check /></el-icon>账期与授信管理</span>
              <span><el-icon><Check /></el-icon>合规开票</span>
            </div>
            <el-button size="large" class="ent-btn" @click="$router.push('/login')">进入企业工作台</el-button>
          </div>
          <div class="ent-side">
            <div class="ent-kpi"><b>30 / 60 / 90</b><span>天账期可选</span></div>
            <div class="ent-kpi"><b>T+1</b><span>对账后回款核销</span></div>
            <div class="ent-kpi"><b>100%</b><span>过磅记录留证</span></div>
          </div>
        </div>
      </div>
    </section>

    <footer class="site-footer">
      <div class="site-inner footer-inner">
        <div>
          <div class="site-logo" style="margin-bottom:12px">
            <div class="mark">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none">
                <path d="M20 4c-8.5.4-14 4-14 10.5 0 2.4 1.3 4.3 3.6 5 4.7 1.4 9.6-2.3 10.4-15.5Z" fill="#fff" fill-opacity=".94"/>
                <path d="M5 21c2.2-5.3 5.3-8.9 10.2-11.2" stroke="#2f7a3d" stroke-width="1.6" stroke-linecap="round"/>
              </svg>
            </div>
            <div>
              <div class="logo-text" style="color:#fff">绿循 CYCLE</div>
              <div class="logo-sub">RECYCLE DIGITAL SAAS</div>
            </div>
          </div>
          <p class="footer-desc">再生资源回收数字化服务商，让每一公斤废料都有据可查。</p>
        </div>
        <div class="footer-links">
          <div>
            <h4>服务</h4>
            <span>上门回收</span>
            <span>到站交投</span>
            <span>企业清运</span>
          </div>
          <div>
            <h4>关于</h4>
            <span>公司介绍</span>
            <span>资质证书</span>
            <span>加入我们</span>
          </div>
          <div>
            <h4>联系</h4>
            <span>400-800-2026</span>
            <span>service@cycle.demo</span>
            <span>杭州市西湖区</span>
          </div>
        </div>
      </div>
      <div class="footer-bottom">
        <div class="site-inner">
          <span>© 2026 绿循再生资源有限公司 · 演示站点</span>
          <span>用户协议 · 隐私政策 · 回收服务协议</span>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { publicApi } from '../../api'
import dayjs from 'dayjs'

const prices = ref<any[]>([])
const updatedAt = ref<any>(null)
const address = ref('')
const coverageResult = ref<any>(null)

const topPrices = computed(() => prices.value.slice(0, 5))
const updatedText = computed(() => (updatedAt.value ? dayjs(updatedAt.value).format('YYYY-MM-DD HH:mm') : '刚刚'))

const load = async () => {
  try {
    const data: any = await publicApi.tenant('LX202601')
    prices.value = (data.prices || []).slice(0, 12)
    updatedAt.value = data.updatedAt
  } catch {
    prices.value = []
  }
}

const callPhone = () => {
  ElMessage.success('服务热线 400-800-2026（演示环境不实际拨号）')
}

const scrollTo = (id: string) => {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' })
}

const checkCoverage = () => {
  if (!address.value.trim()) {
    ElMessage.warning('请输入小区或写字楼名称')
    return
  }
  const covered = /杭州|西湖|滨江|拱墅|余杭|上城|西溪|文三|华星|绿城/.test(address.value)
  coverageResult.value = covered
    ? { covered: true, message: '已覆盖，可在会员端或电话预约上门回收。' }
    : { covered: false, message: '暂未覆盖，已记录需求；开通后将第一时间联系您。' }
}

onMounted(load)
</script>

<style scoped>
.site { background: #f6f9f6; color: #182720; }
.site-inner { max-width: 1180px; margin: 0 auto; padding: 0 32px; }

.site-nav {
  position: sticky; top: 0; z-index: 20;
  background: rgba(255, 255, 255, 0.9); backdrop-filter: blur(14px);
  border-bottom: 1px solid #e6eee8;
}
.nav-inner { height: 72px; display: flex; align-items: center; justify-content: space-between; gap: 24px; }
.site-logo { display: flex; align-items: center; gap: 12px; cursor: pointer; }
.site-logo .mark {
  width: 40px; height: 40px; border-radius: 12px;
  background: linear-gradient(140deg, #a8d45a, #4f9f43);
  display: grid; place-items: center;
  box-shadow: 0 8px 20px rgba(80, 160, 70, 0.28);
}
.logo-text { font-size: 16px; font-weight: 800; letter-spacing: 0.5px; color: #10291f; }
.logo-sub { font-size: 9px; letter-spacing: 2.2px; color: #7b9487; margin-top: 2px; }
.site-links { display: flex; gap: 30px; font-size: 13.5px; color: #3f5a4c; }
.site-links a { color: inherit; }
.site-links a:hover { color: #0e6b50; }
.nav-actions { display: flex; align-items: center; gap: 18px; }
.nav-phone { font-size: 13px; font-weight: 700; color: #0e6b50; letter-spacing: 0.4px; }

.hero {
  background:
    radial-gradient(900px 520px at 85% 10%, rgba(143, 191, 63, 0.22), transparent 62%),
    radial-gradient(700px 500px at 10% 100%, rgba(22, 125, 92, 0.4), transparent 65%),
    linear-gradient(150deg, #08251b 0%, #0b3a2a 55%, #0d4a36 100%);
  color: #fff; padding: 84px 0 90px; position: relative; overflow: hidden;
}
.hero::after {
  content: ''; position: absolute; left: 50%; top: -40%; width: 900px; height: 900px;
  border-radius: 50%; border: 1px solid rgba(255,255,255,.05);
  box-shadow: 0 0 0 120px rgba(255,255,255,.02), 0 0 0 240px rgba(255,255,255,.015);
  transform: translateX(-50%);
}
.hero-inner { display: grid; grid-template-columns: 1.15fr 0.85fr; gap: 64px; align-items: center; position: relative; z-index: 1; }
.eyebrow {
  display: inline-block; font-size: 11.5px; letter-spacing: 2px; color: #b7d7c6;
  border: 1px solid rgba(255,255,255,.14); background: rgba(255,255,255,.05);
  padding: 7px 13px; border-radius: 999px;
}
.hero h1 { font-size: 50px; line-height: 1.2; letter-spacing: -1.6px; margin: 24px 0 18px; font-weight: 800; }
.hero h1 em { font-style: normal; color: #a8d45a; }
.hero p { color: #b8d0c3; line-height: 1.95; font-size: 14.5px; max-width: 540px; }
.hero-actions { display: flex; gap: 14px; margin-top: 32px; }
.hero-btn {
  height: 48px; padding: 0 26px; border: none; color: #10291f; font-weight: 700;
  background: linear-gradient(135deg, #b9e06a, #8fbf3f);
  box-shadow: 0 12px 28px rgba(143, 191, 63, 0.28);
}
.hero-btn:hover { background: linear-gradient(135deg, #c6ea7a, #9dcd4b); color: #10291f; }
.hero-ghost {
  height: 48px; padding: 0 24px; color: #dcefe5;
  border-color: rgba(255,255,255,.24); background: rgba(255,255,255,.04);
}
.hero-ghost:hover { color: #fff; border-color: rgba(255,255,255,.4); background: rgba(255,255,255,.08); }
.hero-metrics { display: flex; gap: 44px; margin-top: 46px; }
.hero-metrics b { display: block; font-size: 26px; font-weight: 800; letter-spacing: -0.5px; }
.hero-metrics span { font-size: 11.5px; color: #8fb3a2; }

.price-board {
  background: rgba(255, 255, 255, 0.97); color: #182720;
  border-radius: 22px; padding: 24px 24px 18px;
  box-shadow: 0 30px 70px rgba(0, 0, 0, 0.28);
  border: 1px solid rgba(255,255,255,.6);
}
.board-head { display: flex; align-items: flex-start; justify-content: space-between; padding-bottom: 14px; border-bottom: 1px solid #edf3ef; }
.board-title { font-size: 17px; font-weight: 800; }
.board-sub { font-size: 11px; color: #87998f; margin-top: 4px; }
.live-dot { font-size: 10px; color: #1a7a56; background: #eaf6ef; padding: 4px 9px; border-radius: 999px; font-weight: 600; }
.board-rows { padding: 6px 0; }
.board-row { display: grid; grid-template-columns: 1fr auto auto auto; gap: 12px; align-items: center; padding: 10px 0; border-bottom: 1px dashed #eef3ef; }
.board-row:last-child { border-bottom: none; }
.p-name { font-size: 13.5px; font-weight: 600; color: #2a463a; }
.p-unit { font-size: 11px; color: #8b9d93; }
.p-price { font-size: 17px; font-weight: 800; color: #0e6b50; font-variant-numeric: tabular-nums; }
.p-tag { font-size: 10px; color: #8b9d93; background: #f4f7f5; padding: 2px 7px; border-radius: 5px; }
.board-foot { display: flex; justify-content: space-between; font-size: 10.5px; color: #93a69c; padding-top: 12px; border-top: 1px solid #edf3ef; }

.section { padding: 86px 0; }
.section-alt { background: #fff; }
.section-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 40px; gap: 24px; }
.section-head.center { display: block; text-align: center; margin-bottom: 50px; }
.section-eyebrow { font-size: 11px; letter-spacing: 2.4px; color: #7fae3b; font-weight: 700; }
.section-head h2 { font-size: 34px; letter-spacing: -1px; margin: 12px 0 12px; }
.section-head p { color: #6d8178; font-size: 14px; line-height: 1.9; max-width: 620px; margin: 0; }
.section-head.center p { margin: 0 auto; }
.update-chip { font-size: 12px; color: #6d8178; border: 1px solid #e0eae3; background: #fff; border-radius: 999px; padding: 7px 14px; white-space: nowrap; }

.price-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; }
.price-card { background: #fff; border: 1px solid #e6eee8; border-radius: 16px; padding: 20px; transition: all .2s; }
.price-card:hover { border-color: #b9d8c7; box-shadow: 0 14px 30px rgba(15, 61, 46, 0.07); transform: translateY(-2px); }
.pc-top { display: flex; justify-content: space-between; align-items: center; }
.pc-name { font-size: 14px; font-weight: 700; color: #2a463a; }
.pc-unit { font-size: 10.5px; color: #8b9d93; background: #f4f7f5; padding: 2px 7px; border-radius: 5px; }
.pc-price { font-size: 30px; font-weight: 800; color: #0e6b50; letter-spacing: -1px; margin-top: 14px; }
.pc-price small { font-size: 14px; margin-right: 2px; font-weight: 600; }
.pc-foot { font-size: 10.5px; color: #9aab9f; margin-top: 4px; }
.disclaimer { font-size: 11.5px; color: #93a69c; line-height: 1.9; margin-top: 22px; }

.steps { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 20px; }
.step { background: #f8fbf8; border: 1px solid #e9f0eb; border-radius: 18px; padding: 26px 24px; position: relative; }
.step-no { font-size: 12px; font-weight: 800; color: #8fbf3f; letter-spacing: 1.4px; }
.step h3 { font-size: 17px; margin: 16px 0 10px; }
.step p { font-size: 12.5px; color: #6d8178; line-height: 1.85; margin: 0; }

.coverage { display: grid; grid-template-columns: 1fr 0.95fr; gap: 60px; align-items: center; }
.coverage h2 { font-size: 34px; letter-spacing: -1px; margin: 12px 0 14px; }
.coverage-desc { color: #6d8178; line-height: 1.9; font-size: 14px; }
.coverage-form { display: flex; gap: 10px; margin-top: 24px; max-width: 520px; }
.coverage-result { display: flex; align-items: flex-start; gap: 10px; margin-top: 18px; padding: 13px 16px; border-radius: 12px; font-size: 13px; }
.coverage-result.ok { background: #eaf6ef; color: #1a7a56; border: 1px solid #cfe8da; }
.coverage-result.no { background: #fdf7e9; color: #8c641c; border: 1px solid #f3e3bf; }
.coverage-result b { display: block; margin-bottom: 3px; }
.coverage-note { font-size: 11px; color: #9aab9f; margin-top: 14px; }
.coverage-map {
  height: 330px; border-radius: 22px; position: relative; overflow: hidden;
  background: linear-gradient(150deg, #0c3226, #14513b);
  box-shadow: 0 20px 50px rgba(12, 50, 38, 0.18);
}
.map-grid { position: absolute; inset: 0; background-image: linear-gradient(rgba(255,255,255,.06) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,.06) 1px, transparent 1px); background-size: 40px 40px; }
.map-zone { position: absolute; border: 1px dashed rgba(168, 212, 90, 0.5); border-radius: 50%; background: radial-gradient(circle, rgba(143, 191, 63, 0.16), transparent 70%); }
.z1 { width: 180px; height: 180px; left: 12%; top: 18%; }
.z2 { width: 210px; height: 210px; right: 12%; bottom: 14%; }
.z3 { width: 120px; height: 120px; right: 24%; top: 14%; }
.map-label { position: absolute; font-size: 11px; color: #cbe89a; background: rgba(8, 30, 22, 0.7); padding: 5px 10px; border-radius: 999px; border: 1px solid rgba(168,212,90,.24); }
.l1 { left: 13%; top: 58%; }
.l2 { right: 12%; bottom: 18%; }

.enterprise-card {
  display: grid; grid-template-columns: 1.5fr 1fr; gap: 50px; align-items: center;
  background:
    radial-gradient(700px 400px at 90% 0%, rgba(143,191,63,.2), transparent 60%),
    linear-gradient(145deg, #0a2b20, #0d4433);
  border-radius: 26px; padding: 54px 56px; color: #fff;
}
.section-eyebrow.light { color: #b9df8b; }
.enterprise-card h2 { font-size: 32px; letter-spacing: -1px; margin: 14px 0 16px; line-height: 1.35; }
.enterprise-card p { color: #b8d0c3; line-height: 1.95; font-size: 14px; max-width: 620px; }
.ent-features { display: grid; grid-template-columns: 1fr 1fr; gap: 12px 24px; margin: 24px 0 30px; font-size: 13px; color: #d7e8de; }
.ent-features .el-icon { color: #a8d45a; margin-right: 6px; }
.ent-btn { height: 46px; padding: 0 26px; border: none; color: #10291f; font-weight: 700; background: linear-gradient(135deg, #b9e06a, #8fbf3f); }
.ent-btn:hover { color: #10291f; background: linear-gradient(135deg, #c6ea7a, #9dcd4b); }
.ent-side { display: flex; flex-direction: column; gap: 14px; }
.ent-kpi { background: rgba(255,255,255,.05); border: 1px solid rgba(255,255,255,.09); border-radius: 16px; padding: 20px 22px; }
.ent-kpi b { display: block; font-size: 26px; font-weight: 800; color: #d8f0b8; letter-spacing: -0.5px; }
.ent-kpi span { font-size: 11.5px; color: #9fbfae; }

.site-footer { background: #081f17; color: #c6dcd0; padding-top: 56px; }
.footer-inner { display: flex; justify-content: space-between; gap: 60px; padding-bottom: 40px; }
.footer-desc { font-size: 12px; color: #7f9f8f; max-width: 280px; line-height: 1.9; }
.footer-links { display: flex; gap: 70px; font-size: 12px; }
.footer-links h4 { color: #fff; font-size: 12.5px; margin: 0 0 12px; }
.footer-links span { display: block; color: #8fb0a0; margin-bottom: 9px; cursor: pointer; }
.footer-links span:hover { color: #cbe89a; }
.footer-bottom { border-top: 1px solid rgba(255,255,255,.06); padding: 18px 0; font-size: 11px; color: #6d8d7d; }
.footer-bottom .site-inner { display: flex; justify-content: space-between; }

@media (max-width: 1100px) {
  .hero-inner { grid-template-columns: 1fr; gap: 40px; }
  .hero h1 { font-size: 40px; }
  .price-grid, .steps { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .coverage { grid-template-columns: 1fr; }
  .enterprise-card { grid-template-columns: 1fr; }
  .site-links { display: none; }
}
</style>

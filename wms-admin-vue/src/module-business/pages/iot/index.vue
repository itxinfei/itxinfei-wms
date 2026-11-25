<template>
  <div class="wms-page">
    <div class="wms-panel overview">
      <div class="stat"><span>设备总数</span><b>{{ overview.deviceTotal ?? 0 }}</b></div>
      <div class="stat"><span>在线设备</span><b>{{ overview.deviceOnline ?? 0 }}</b></div>
      <div class="stat"><span>在线率</span><b>{{ overview.onlineRate ?? 0 }}%</b></div>
      <div class="stat"><span>活动报警</span><b class="warn">{{ overview.activeAlarm ?? 0 }}</b></div>
      <div class="stat"><span>P1 报警</span><b class="danger">{{ overview.p1Alarm ?? 0 }}</b></div>
      <div class="stat"><span>24h 数据点</span><b>{{ overview.reportedPoints24h ?? 0 }}</b></div>
      <div class="stat"><span>MQTT</span><b>{{ overview.mqttEnabled ? '已接入' : '未启用' }}</b></div>
    </div>

    <el-tabs v-model="tab" class="wms-panel">
      <el-tab-pane label="设备" name="device">
        <div class="wms-toolbar">
          <el-input v-model="deviceQuery.like_deviceCode" placeholder="设备编码" clearable style="width: 150px" @keyup.enter="loadDevices" />
          <el-button type="primary" @click="loadDevices">查询</el-button>
          <div class="wms-toolbar-right">
            <el-button @click="mockVisible = true">模拟上报</el-button>
            <el-button type="primary" @click="openDevice()">新增设备</el-button>
          </div>
        </div>
        <el-table :data="devices" border size="small">
          <el-table-column prop="deviceCode" label="编码" width="130" />
          <el-table-column prop="deviceName" label="名称" min-width="140" />
          <el-table-column prop="deviceType" label="类型" width="100" />
          <el-table-column prop="areaName" label="库区" width="110" />
          <el-table-column prop="locationCode" label="库位" width="110" />
          <el-table-column prop="protocol" label="协议" width="90" />
          <el-table-column prop="status" label="状态" width="80" align="center">
            <template #default="{ row }"><el-tag size="small" :type="row?.status === 1 ? 'success' : 'info'">{{ row?.status === 1 ? '在线' : '离线' }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="lastHeartbeat" label="最后心跳" width="160"><template #default="{ row }">{{ fmt(row.lastHeartbeat) }}</template></el-table-column>
          <el-table-column label="操作" width="210" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openMetrics(row)">曲线</el-button>
              <el-button link type="primary" @click="openDevice(row)">编辑</el-button>
              <el-button link type="danger" @click="removeDevice(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="报警规则" name="rule">
        <div class="wms-toolbar"><div class="wms-toolbar-right"><el-button type="primary" @click="openRule()">新增规则</el-button></div></div>
        <el-table :data="rules" border size="small">
          <el-table-column prop="name" label="规则名称" min-width="160" />
          <el-table-column prop="deviceType" label="设备类型" width="100" />
          <el-table-column prop="metric" label="指标" width="100" />
          <el-table-column prop="operator" label="比较" width="80" />
          <el-table-column prop="threshold" label="阈值" width="80" align="right" />
          <el-table-column prop="durationSec" label="持续(s)" width="90" align="right" />
          <el-table-column prop="level" label="级别" width="70" align="center"><template #default="{ row }"><el-tag size="small" :type="row?.level === 'P1' ? 'danger' : 'warning'">{{ row?.level }}</el-tag></template></el-table-column>
          <el-table-column prop="dedupMinutes" label="去重(分钟)" width="100" align="right" />
          <el-table-column prop="enabled" label="启用" width="80" align="center"><template #default="{ row }">{{ row?.enabled ? '是' : '否' }}</template></el-table-column>
          <el-table-column label="操作" width="150">
            <template #default="{ row }"><el-button link type="primary" @click="openRule(row)">编辑</el-button><el-button link type="danger" @click="removeRule(row)">删除</el-button></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="报警记录" name="alarm">
        <div class="wms-toolbar">
          <el-select v-model="alarmQuery.status" placeholder="状态" clearable style="width: 130px">
            <el-option label="触发" value="TRIGGERED" /><el-option label="已确认" value="ACKED" /><el-option label="已关闭" value="CLOSED" />
          </el-select>
          <el-button type="primary" @click="loadAlarms">查询</el-button>
        </div>
        <el-table :data="alarms" border size="small">
          <el-table-column prop="ruleName" label="规则" width="160" />
          <el-table-column prop="deviceCode" label="设备" width="120" />
          <el-table-column prop="metric" label="指标" width="90" />
          <el-table-column prop="level" label="级别" width="70" align="center" />
          <el-table-column prop="triggerValue" label="触发值" width="90" align="right" />
          <el-table-column prop="message" label="描述" min-width="180" />
          <el-table-column prop="triggerTime" label="发生时间" width="160"><template #default="{ row }">{{ fmt(row.triggerTime) }}</template></el-table-column>
          <el-table-column prop="status" label="状态" width="90" align="center" />
          <el-table-column label="操作" width="160">
            <template #default="{ row }">
              <el-button v-if="row.status === 'TRIGGERED'" link type="primary" @click="ack(row)">确认</el-button>
              <el-button v-if="row.status !== 'CLOSED'" link type="warning" @click="close(row)">关闭</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="deviceVisible" :title="deviceForm.id ? '编辑设备' : '新增设备'" width="620px">
      <el-form :model="deviceForm" label-width="90px" class="grid2">
        <el-form-item label="设备编码"><el-input v-model="deviceForm.deviceCode" /></el-form-item>
        <el-form-item label="设备名称"><el-input v-model="deviceForm.deviceName" /></el-form-item>
        <el-form-item label="设备类型"><el-select v-model="deviceForm.deviceType" style="width:100%"><el-option label="温湿度" value="ENV" /><el-option label="PDA" value="PDA" /><el-option label="电子标签" value="ESL" /><el-option label="摄像头" value="CAMERA" /></el-select></el-form-item>
        <el-form-item label="协议"><el-input v-model="deviceForm.protocol" placeholder="MQTT" /></el-form-item>
        <el-form-item label="库区"><el-input v-model="deviceForm.areaName" /></el-form-item>
        <el-form-item label="库位"><el-input v-model="deviceForm.locationCode" /></el-form-item>
        <el-form-item label="备注" class="span2"><el-input v-model="deviceForm.remark" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="deviceVisible=false">取消</el-button><el-button type="primary" @click="saveDevice">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="ruleVisible" :title="ruleForm.id ? '编辑规则' : '新增规则'" width="560px">
      <el-form :model="ruleForm" label-width="100px">
        <el-form-item label="名称"><el-input v-model="ruleForm.name" /></el-form-item>
        <el-form-item label="设备类型"><el-input v-model="ruleForm.deviceType" placeholder="ENV" /></el-form-item>
        <el-form-item label="指标"><el-input v-model="ruleForm.metric" placeholder="temp / humidity / heartbeat" /></el-form-item>
        <el-form-item label="比较"><el-select v-model="ruleForm.operator" style="width:100%"><el-option label="大于" value="gt" /><el-option label="大于等于" value="gte" /><el-option label="小于" value="lt" /><el-option label="小于等于" value="lte" /></el-select></el-form-item>
        <el-form-item label="阈值"><el-input-number v-model="ruleForm.threshold" :controls="false" style="width:100%" /></el-form-item>
        <el-form-item label="持续秒数"><el-input-number v-model="ruleForm.durationSec" :min="0" style="width:100%" /></el-form-item>
        <el-form-item label="级别"><el-select v-model="ruleForm.level" style="width:100%"><el-option label="P1" value="P1" /><el-option label="P2" value="P2" /></el-select></el-form-item>
        <el-form-item label="去重分钟"><el-input-number v-model="ruleForm.dedupMinutes" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="ruleForm.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="ruleVisible=false">取消</el-button><el-button type="primary" @click="saveRule">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="mockVisible" title="模拟设备上报" width="480px">
      <el-form :model="mockForm" label-width="90px">
        <el-form-item label="设备编码"><el-input v-model="mockForm.deviceCode" /></el-form-item>
        <el-form-item label="指标"><el-input v-model="mockForm.metric" placeholder="temp" /></el-form-item>
        <el-form-item label="数值"><el-input-number v-model="mockForm.value" :controls="false" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="mockVisible=false">取消</el-button><el-button type="primary" @click="sendMock">发送</el-button></template>
    </el-dialog>

    <el-dialog v-model="metricsVisible" title="设备指标" width="720px">
      <div class="wms-toolbar">
        <el-input v-model="metricsQuery.metric" placeholder="指标，留空全部" style="width: 160px" />
        <el-input v-model="metricsQuery.range" placeholder="时间范围" style="width: 120px" />
        <el-button type="primary" @click="loadMetrics">查询</el-button>
      </div>
      <el-table :data="metricsRows" border size="small" max-height="420">
        <el-table-column v-for="key in metricKeys" :key="key" :prop="key" :label="key" min-width="120" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request_1'

defineOptions({ name: 'IotManage' })
const tab = ref('device')
const overview = ref<any>({})
const devices = ref<any[]>([])
const rules = ref<any[]>([])
const alarms = ref<any[]>([])
const deviceQuery = reactive<any>({ like_deviceCode: '' })
const alarmQuery = reactive<any>({ status: '' })
const deviceVisible = ref(false)
const ruleVisible = ref(false)
const mockVisible = ref(false)
const metricsVisible = ref(false)
const deviceForm = reactive<any>({})
const ruleForm = reactive<any>({})
const mockForm = reactive<any>({ deviceCode: 'ENV-0001', metric: 'temp', value: 9.2 })
const currentDevice = ref<any>({})
const metricsQuery = reactive<any>({ metric: '', range: '24 hours' })
const metricsRows = ref<any[]>([])
const metricKeys = ref<string[]>([])
const fmt = (v?: string) => (v || '').replace('T', ' ').slice(0, 19)

async function loadOverview() { const r: any = await request({ url: '/iot/overview', method: 'get' }); overview.value = r.data || {} }
async function loadDevices() {
  const r: any = await request({ url: '/iot/device/page', method: 'get', params: { current: 1, size: 100, ...deviceQuery } })
  devices.value = r.data?.records || []
}
async function loadRules() { const r: any = await request({ url: '/iot/alarm/rule', method: 'get' }); rules.value = r.data || [] }
async function loadAlarms() {
  const r: any = await request({ url: '/iot/alarm/page', method: 'get', params: { current: 1, size: 100, ...alarmQuery } })
  alarms.value = r.data?.records || []
}
function openDevice(row?: any) {
  Object.keys(deviceForm).forEach(k => delete deviceForm[k])
  Object.assign(deviceForm, row ? { ...row } : { deviceCode: '', deviceName: '', deviceType: 'ENV_SENSOR', protocol: 'MQTT', status: 0 })
  deviceVisible.value = true
}
async function saveDevice() {
  await request({ url: '/iot/device', method: deviceForm.id ? 'put' : 'post', data: deviceForm })
  ElMessage.success('设备已保存'); deviceVisible.value = false; loadDevices(); loadOverview()
}
async function removeDevice(row: any) {
  await ElMessageBox.confirm(`确认删除设备「${row.deviceCode}」？`, '删除', { type: 'warning' })
  await request({ url: '/iot/device', method: 'delete', params: { id: row.id } })
  ElMessage.success('已删除'); loadDevices()
}
function openRule(row?: any) {
  Object.keys(ruleForm).forEach(k => delete ruleForm[k])
  Object.assign(ruleForm, row ? { ...row } : { name: '', deviceType: 'ENV_SENSOR', metric: 'temp', operator: 'gt', threshold: 8, durationSec: 0, level: 'P1', dedupMinutes: 10, enabled: 1 })
  ruleVisible.value = true
}
async function saveRule() {
  await request({ url: '/iot/alarm/rule', method: ruleForm.id ? 'put' : 'post', data: ruleForm })
  ElMessage.success('规则已保存'); ruleVisible.value = false; loadRules(); loadOverview()
}
async function removeRule(row: any) {
  await ElMessageBox.confirm(`确认删除规则「${row.name}」？`, '删除', { type: 'warning' })
  await request({ url: '/iot/alarm/rule', method: 'delete', params: { id: row.id } })
  ElMessage.success('已删除'); loadRules()
}
async function ack(row: any) {
  await request({ url: '/iot/alarm/ack', method: 'post', data: { id: row.id } })
  ElMessage.success('已确认'); loadAlarms(); loadOverview()
}
async function close(row: any) {
  const { value } = await ElMessageBox.prompt('关闭原因', '关闭报警', { inputValue: '人工处理完成' })
  await request({ url: '/iot/alarm/close', method: 'post', data: { id: row.id, reason: value } })
  ElMessage.success('已关闭'); loadAlarms(); loadOverview()
}
async function sendMock() {
  await request({ url: '/iot/mock/telemetry', method: 'post',
    data: { deviceCode: mockForm.deviceCode, metrics: { [mockForm.metric]: mockForm.value } } })
  ElMessage.success('上报成功'); mockVisible.value = false; loadOverview(); loadAlarms()
}
async function openMetrics(row: any) {
  currentDevice.value = row
  metricsVisible.value = true
  loadMetrics()
}
async function loadMetrics() {
  const r: any = await request({ url: `/iot/device/${currentDevice.value.id}/metrics`, method: 'get', params: { ...metricsQuery } })
  metricsRows.value = r.data || []
  metricKeys.value = metricsRows.value.length ? Object.keys(metricsRows.value[0]) : []
}
onMounted(() => { loadOverview(); loadDevices(); loadRules(); loadAlarms() })
</script>

<style scoped>
.overview { display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); gap: 12px; }
.stat { display: flex; flex-direction: column; gap: 6px; padding: 14px; border: 1px solid var(--wms-border); border-radius: 4px; }
.stat span { font-size: 12px; color: #909399; }
.stat b { font-size: 22px; }
.warn { color: #e6a23c; }
.danger { color: #f56c6c; }
.grid2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.span2 { grid-column: span 2; }
</style>

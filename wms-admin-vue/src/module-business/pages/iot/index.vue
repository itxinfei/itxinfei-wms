<template>
  <div class="wms-page">
    <section class="wms-panel health">
      <div class="health-main">
        <div class="health-head">
          <span class="health-label">设备在线</span>
          <el-tag size="small" effect="plain" :type="overviewLoading ? 'info' : overview.mqttEnabled ? 'success' : 'warning'">
            {{ overviewLoading ? '统计加载中' : overview.mqttEnabled ? 'MQTT 已接入' : 'MQTT 未启用' }}
          </el-tag>
        </div>
        <div class="health-value">
          <b class="wms-num">{{ overviewLoading ? '—' : (overview.deviceOnline ?? 0) }}</b>
          <span class="health-total">/ {{ overviewLoading ? '—' : (overview.deviceTotal ?? 0) }} 台</span>
          <span class="health-rate wms-num">{{ overviewLoading ? '—' : (overview.onlineRate ?? 0) }}%</span>
        </div>
        <div class="health-meter">
          <span class="health-fill" :class="{ 'is-low': Number(overview.onlineRate || 0) < 50 }" :style="{ width: overviewLoading ? '0%' : rateWidth }"></span>
        </div>
      </div>

      <div class="health-grid">
        <div class="health-stat">
          <span class="health-stat-label">活动报警</span>
          <b class="health-stat-value wms-num" :class="{ 'is-warn': Number(overview.activeAlarm || 0) > 0 }">{{ overviewLoading ? '—' : (overview.activeAlarm ?? 0) }}</b>
        </div>
        <div class="health-stat">
          <span class="health-stat-label">P1 报警</span>
          <b class="health-stat-value wms-num" :class="{ 'is-danger': Number(overview.p1Alarm || 0) > 0 }">{{ overviewLoading ? '—' : (overview.p1Alarm ?? 0) }}</b>
        </div>
        <div class="health-stat">
          <span class="health-stat-label">24h 数据点</span>
          <b class="health-stat-value wms-num">{{ overviewLoading ? '—' : formatCount(overview.reportedPoints24h) }}</b>
        </div>
        <div class="health-stat">
          <span class="health-stat-label">设备总数</span>
          <b class="health-stat-value wms-num">{{ overviewLoading ? '—' : (overview.deviceTotal ?? 0) }}</b>
        </div>
      </div>
    </section>

    <section v-if="!overviewLoading && (Number(overview.p1Alarm || 0) > 0 || Number(overview.activeAlarm || 0) > 0)" class="wms-panel alarm-strip" :class="{ 'is-p1': Number(overview.p1Alarm || 0) > 0 }">
      <el-icon class="alarm-icon"><WarningFilled /></el-icon>
      <div class="alarm-text">
        <b>{{ Number(overview.p1Alarm || 0) > 0 ? 'P1 报警待处理' : '有活动报警' }}</b>
        <span>
          P1 {{ overview.p1Alarm ?? 0 }} 条，全部 {{ overview.activeAlarm ?? 0 }} 条。先确认影响温控和作业的告警。
        </span>
      </div>
      <el-button :type="Number(overview.p1Alarm || 0) > 0 ? 'danger' : 'warning'" plain @click="tab = 'alarm'">查看报警</el-button>
    </section>

    <section class="wms-panel">
      <el-tabs v-model="tab">
        <el-tab-pane label="设备" name="device">
          <div class="wms-toolbar tab-toolbar">
            <el-input v-model="deviceQuery.like_deviceCode" placeholder="设备编码" clearable class="filter-md" @keyup.enter="loadDevices" />
            <el-select v-model="deviceQuery.status" placeholder="状态" clearable class="filter-sm" @change="loadDevices">
              <el-option label="在线" :value="1" />
              <el-option label="离线" :value="0" />
              <el-option label="停用" :value="2" />
              <el-option label="报修" :value="3" />
            </el-select>
            <el-button type="primary" @click="loadDevices">查询</el-button>
            <div class="wms-toolbar-right">
              <el-button @click="mockVisible = true">模拟上报</el-button>
              <el-button type="primary" @click="openDevice()">新增设备</el-button>
            </div>
          </div>
          <el-table v-loading="deviceLoading" :data="devices" border size="small" row-key="id">
            <el-table-column prop="deviceCode" label="编码" width="120" show-overflow-tooltip />
            <el-table-column prop="deviceName" label="名称" min-width="130" show-overflow-tooltip />
            <el-table-column label="类型" width="110">
              <template #default="{ row }">{{ deviceTypeText(row.deviceType) }}</template>
            </el-table-column>
            <el-table-column label="库区" width="95" show-overflow-tooltip>
              <template #default="{ row }">{{ row.areaName || '—' }}</template>
            </el-table-column>
            <el-table-column label="库位" width="95" show-overflow-tooltip>
              <template #default="{ row }">{{ row.locationCode || '—' }}</template>
            </el-table-column>
            <el-table-column prop="protocol" label="协议" width="80" />
            <el-table-column prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="deviceStatusType(row?.status)">{{ deviceStatusText(row?.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="lastHeartbeat" label="最后心跳" width="140">
              <template #default="{ row }">{{ fmt(row.lastHeartbeat) || '—' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <el-button link type="primary" @click="openMetrics(row)">曲线</el-button>
                <el-button link type="primary" @click="openDevice(row)">编辑</el-button>
                <el-button link type="danger" @click="removeDevice(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="还没有接入设备，先新增一台温湿度或 PDA 设备" :image-size="72" />
            </template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="报警规则" name="rule">
          <div class="wms-toolbar tab-toolbar">
            <span class="wms-muted">规则命中后按去重分钟合并，避免同一设备持续刷屏</span>
            <div class="wms-toolbar-right">
              <el-button type="primary" @click="openRule()">新增规则</el-button>
            </div>
          </div>
          <el-table v-loading="ruleLoading" :data="rules" border size="small" row-key="id">
            <el-table-column prop="name" label="规则名称" min-width="160" show-overflow-tooltip />
            <el-table-column label="设备类型" width="110">
              <template #default="{ row }">{{ deviceTypeText(row.deviceType) }}</template>
            </el-table-column>
            <el-table-column prop="metric" label="指标" width="100" />
            <el-table-column prop="operator" label="比较" width="80" />
            <el-table-column prop="threshold" label="阈值" width="80" align="right" />
            <el-table-column prop="durationSec" label="持续(s)" width="90" align="right" />
            <el-table-column prop="level" label="级别" width="70" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="row?.level === 'P1' ? 'danger' : 'warning'">{{ row?.level }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="dedupMinutes" label="去重(分钟)" width="100" align="right" />
            <el-table-column prop="enabled" label="启用" width="80" align="center">
              <template #default="{ row }">{{ row?.enabled ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button link type="primary" @click="openRule(row)">编辑</el-button>
                <el-button link type="danger" @click="removeRule(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="还没有报警规则，新增规则后设备数据才会触发告警" :image-size="72" />
            </template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="报警记录" name="alarm">
          <div class="wms-toolbar tab-toolbar">
            <el-select v-model="alarmQuery.status" placeholder="状态" clearable class="filter-sm" @change="searchAlarms">
              <el-option label="触发" value="TRIGGERED" />
              <el-option label="已确认" value="ACKED" />
              <el-option label="已恢复" value="RECOVERED" />
              <el-option label="已关闭" value="CLOSED" />
            </el-select>
            <el-button type="primary" @click="searchAlarms">查询</el-button>
            <el-button :loading="exporting" @click="exportAlarms">导出</el-button>
            <span class="wms-muted">确认表示已知晓，关闭表示已处理完成</span>
          </div>
          <el-table v-loading="alarmLoading" :data="alarms" border size="small" row-key="id">
            <el-table-column prop="ruleName" label="规则" width="140" show-overflow-tooltip />
            <el-table-column prop="deviceCode" label="设备" width="100" />
            <el-table-column prop="metric" label="指标" width="86" />
            <el-table-column prop="level" label="级别" width="72" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="row?.level === 'P1' ? 'danger' : 'warning'">{{ row?.level }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="triggerValue" label="触发值" width="80" align="right" />
            <el-table-column prop="message" label="描述" min-width="145" show-overflow-tooltip />
            <el-table-column prop="triggerTime" label="发生时间" width="145">
              <template #default="{ row }">{{ fmt(row.triggerTime) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="alarmStatusType(row.status)">{{ alarmStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button v-if="row.status === 'TRIGGERED'" link type="primary" @click="ack(row)">确认</el-button>
                <el-button v-if="row.status !== 'CLOSED'" link type="warning" @click="close(row)">关闭</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="当前没有报警记录" :image-size="72" />
            </template>
          </el-table>
          <el-pagination
            v-if="alarmPage.total > 0"
            v-model:current-page="alarmPage.current"
            v-model:page-size="alarmPage.size"
            :page-sizes="[20, 50, 100]"
            :total="alarmPage.total"
            layout="total, sizes, prev, pager, next"
            class="tab-pagination"
            @current-change="loadAlarms"
            @size-change="resetAlarmPage"
          />
        </el-tab-pane>
      </el-tabs>
    </section>

    <el-dialog v-model="deviceVisible" :title="deviceForm.id ? '编辑设备' : '新增设备'" width="620px">
      <el-form :model="deviceForm" label-width="90px" class="form-grid">
        <el-form-item label="设备编码"><el-input v-model="deviceForm.deviceCode" /></el-form-item>
        <el-form-item label="设备名称"><el-input v-model="deviceForm.deviceName" /></el-form-item>
        <el-form-item label="设备类型">
          <el-select v-model="deviceForm.deviceType" class="w-full">
            <el-option label="环境传感器" value="ENV_SENSOR" />
            <el-option label="PDA" value="PDA" />
            <el-option label="电子标签" value="ESL" />
            <el-option label="摄像头" value="CAMERA" />
          </el-select>
        </el-form-item>
        <el-form-item label="协议"><el-input v-model="deviceForm.protocol" placeholder="MQTT" /></el-form-item>
        <el-form-item label="库区"><el-input v-model="deviceForm.areaName" /></el-form-item>
        <el-form-item label="库位"><el-input v-model="deviceForm.locationCode" /></el-form-item>
        <el-form-item label="备注" class="span-2"><el-input v-model="deviceForm.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deviceVisible = false">取消</el-button>
        <el-button type="primary" @click="saveDevice">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="ruleVisible" :title="ruleForm.id ? '编辑规则' : '新增规则'" width="560px">
      <el-form :model="ruleForm" label-width="100px">
        <el-form-item label="名称"><el-input v-model="ruleForm.name" /></el-form-item>
        <el-form-item label="设备类型">
          <el-select v-model="ruleForm.deviceType" class="w-full">
            <el-option label="环境传感器" value="ENV_SENSOR" />
            <el-option label="PDA" value="PDA" />
            <el-option label="电子标签" value="ESL" />
            <el-option label="摄像头" value="CAMERA" />
          </el-select>
        </el-form-item>
        <el-form-item label="指标"><el-input v-model="ruleForm.metric" placeholder="temp / humidity / heartbeat" /></el-form-item>
        <el-form-item label="比较">
          <el-select v-model="ruleForm.operator" class="w-full">
            <el-option label="大于" value="gt" />
            <el-option label="大于等于" value="gte" />
            <el-option label="小于" value="lt" />
            <el-option label="小于等于" value="lte" />
          </el-select>
        </el-form-item>
        <el-form-item label="阈值"><el-input-number v-model="ruleForm.threshold" :controls="false" class="w-full" /></el-form-item>
        <el-form-item label="持续秒数"><el-input-number v-model="ruleForm.durationSec" :min="0" class="w-full" /></el-form-item>
        <el-form-item label="级别">
          <el-select v-model="ruleForm.level" class="w-full">
            <el-option label="P1" value="P1" />
            <el-option label="P2" value="P2" />
          </el-select>
        </el-form-item>
        <el-form-item label="去重分钟"><el-input-number v-model="ruleForm.dedupMinutes" :min="1" class="w-full" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="ruleForm.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRule">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="mockVisible" title="模拟设备上报" width="480px">
      <el-form :model="mockForm" label-width="90px">
        <el-form-item label="设备编码"><el-input v-model="mockForm.deviceCode" /></el-form-item>
        <el-form-item label="指标"><el-input v-model="mockForm.metric" placeholder="temp" /></el-form-item>
        <el-form-item label="数值"><el-input-number v-model="mockForm.value" :controls="false" class="w-full" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="mockVisible = false">取消</el-button>
        <el-button type="primary" @click="sendMock">发送</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="metricsVisible" title="设备指标" width="720px">
      <div class="wms-toolbar dialog-toolbar">
        <el-input v-model="metricsQuery.metric" placeholder="指标，留空全部" class="filter-md" />
        <el-input v-model="metricsQuery.range" placeholder="时间范围" class="filter-sm" />
        <el-button type="primary" @click="loadMetrics">查询</el-button>
      </div>
      <el-table v-loading="metricsLoading" :data="metricsRows" border size="small" max-height="420">
        <el-table-column v-for="key in metricKeys" :key="key" :prop="key" :label="key" min-width="120" />
        <template #empty>
          <el-empty :description="metricsLoading ? '正在查询指标' : '选择时间范围后没有查到指标'" :image-size="64" />
        </template>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { WarningFilled } from '@element-plus/icons-vue'
import request from '@/utils/request_1'
import { confirmDialog, promptDialog } from '@/utils/dialog'

defineOptions({ name: 'IotManage' })
const route = useRoute()
const tab = ref('device')
const overview = ref<any>({})
const overviewLoading = ref(false)
const devices = ref<any[]>([])
const rules = ref<any[]>([])
const alarms = ref<any[]>([])
const deviceLoading = ref(false)
const ruleLoading = ref(false)
const alarmLoading = ref(false)
const exporting = ref(false)
const deviceQuery = reactive<any>({ like_deviceCode: '', status: '' })
const alarmQuery = reactive<any>({ status: '' })
const alarmPage = reactive({ current: 1, size: 20, total: 0 })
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
const metricsLoading = ref(false)
const fmt = (v?: string) => (v || '').replace('T', ' ').slice(0, 16)
const deviceTypeMap: Record<string, string> = { PDA: 'PDA', ENV_SENSOR: '环境传感器', ENV: '环境传感器', ESL: '电子标签', CAMERA: '摄像头' }
const deviceTypeText = (v?: string) => deviceTypeMap[v || ''] || v || '—'
const deviceStatusMap: Record<number, { text: string; type: 'success' | 'warning' | 'danger' | 'info' }> = {
  0: { text: '离线', type: 'info' },
  1: { text: '在线', type: 'success' },
  2: { text: '停用', type: 'info' },
  3: { text: '报修', type: 'warning' }
}
const deviceStatusText = (v?: number) => deviceStatusMap[Number(v)]?.text || '未知'
const deviceStatusType = (v?: number) => deviceStatusMap[Number(v)]?.type || 'info'
const alarmStatusMap: Record<string, { text: string; type: 'success' | 'warning' | 'danger' | 'info' }> = {
  TRIGGERED: { text: '触发', type: 'danger' },
  ACKED: { text: '已确认', type: 'warning' },
  RECOVERED: { text: '已恢复', type: 'success' },
  CLOSED: { text: '已关闭', type: 'info' }
}
const alarmStatusText = (v?: string) => alarmStatusMap[v || '']?.text || v || '—'
const alarmStatusType = (v?: string) => alarmStatusMap[v || '']?.type || 'info'

const rateWidth = computed(() => `${Math.min(Math.max(Number(overview.value.onlineRate || 0), 0), 100)}%`)

function formatCount(value: any) {
  return Number(value || 0).toLocaleString('zh-CN')
}

async function loadOverview() {
  overviewLoading.value = true
  try {
    const r: any = await request({ url: '/iot/overview', method: 'get' })
    overview.value = r.data || {}
  } finally {
    overviewLoading.value = false
  }
}

async function loadDevices() {
  deviceLoading.value = true
  try {
    const r: any = await request({ url: '/iot/device/page', method: 'get', params: { current: 1, size: 100, ...deviceQuery } })
    devices.value = r.data?.records || []
  } finally {
    deviceLoading.value = false
  }
}

async function loadRules() {
  ruleLoading.value = true
  try {
    const r: any = await request({ url: '/iot/alarm/rule', method: 'get' })
    rules.value = r.data || []
  } finally {
    ruleLoading.value = false
  }
}

function searchAlarms() {
  alarmPage.current = 1
  loadAlarms()
}

function resetAlarmPage() {
  alarmPage.current = 1
  loadAlarms()
}

async function loadAlarms() {
  alarmLoading.value = true
  try {
    const r: any = await request({ url: '/iot/alarm/page', method: 'get', params: { current: alarmPage.current, size: alarmPage.size, ...alarmQuery } })
    alarms.value = r.data?.records || []
    alarmPage.total = Number(r.data?.total || 0)
  } finally {
    alarmLoading.value = false
  }
}

function openDevice(row?: any) {
  Object.keys(deviceForm).forEach(k => delete deviceForm[k])
  Object.assign(
    deviceForm,
    row
      ? {
          id: row.id,
          deviceCode: row.deviceCode || '',
          deviceName: row.deviceName || '',
          deviceType: row.deviceType || 'ENV_SENSOR',
          protocol: row.protocol || 'MQTT',
          areaName: row.areaName || '',
          locationCode: row.locationCode || '',
          remark: row.remark || ''
        }
      : { deviceCode: '', deviceName: '', deviceType: 'ENV_SENSOR', protocol: 'MQTT', status: 0 }
  )
  deviceVisible.value = true
}

async function saveDevice() {
  await request({ url: '/iot/device', method: deviceForm.id ? 'put' : 'post', data: deviceForm })
  ElMessage.success('设备已保存')
  deviceVisible.value = false
  loadDevices()
  loadOverview()
}

async function removeDevice(row: any) {
  if (!(await confirmDialog(`确认删除设备「${row.deviceCode}」？`, '删除设备'))) {
    return
  }
  await request({ url: '/iot/device', method: 'delete', params: { id: row.id } })
  ElMessage.success('已删除')
  loadDevices()
  loadOverview()
}

function openRule(row?: any) {
  Object.keys(ruleForm).forEach(k => delete ruleForm[k])
  Object.assign(
    ruleForm,
    row
      ? {
          id: row.id,
          name: row.name || '',
          deviceType: row.deviceType || 'ENV_SENSOR',
          metric: row.metric || '',
          operator: row.operator || 'gt',
          threshold: row.threshold ?? 0,
          durationSec: row.durationSec ?? 0,
          level: row.level || 'P1',
          dedupMinutes: row.dedupMinutes ?? 10,
          enabled: row.enabled ?? 1
        }
      : { name: '', deviceType: 'ENV_SENSOR', metric: 'temp', operator: 'gt', threshold: 8, durationSec: 0, level: 'P1', dedupMinutes: 10, enabled: 1 }
  )
  ruleVisible.value = true
}

async function saveRule() {
  await request({ url: '/iot/alarm/rule', method: ruleForm.id ? 'put' : 'post', data: ruleForm })
  ElMessage.success('规则已保存')
  ruleVisible.value = false
  loadRules()
  loadOverview()
}

async function removeRule(row: any) {
  if (!(await confirmDialog(`确认删除规则「${row.name}」？`, '删除规则'))) {
    return
  }
  await request({ url: '/iot/alarm/rule', method: 'delete', params: { id: row.id } })
  ElMessage.success('已删除')
  loadRules()
}

async function ack(row: any) {
  await request({ url: '/iot/alarm/ack', method: 'post', data: { id: row.id } })
  ElMessage.success('已确认')
  loadAlarms()
  loadOverview()
}

async function close(row: any) {
  const value = await promptDialog('关闭原因', '关闭报警', { inputValue: '人工处理完成' })
  if (value === null) {
    return
  }
  await request({ url: '/iot/alarm/close', method: 'post', data: { id: row.id, reason: value } })
  ElMessage.success('已关闭')
  loadAlarms()
  loadOverview()
}

async function exportAlarms() {
  exporting.value = true
  try {
    const blob: any = await request({
      url: '/iot/alarm/export',
      method: 'get',
      params: { ...alarmQuery },
      responseType: 'blob'
    })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `iot-alarms-${new Date().toISOString().slice(0, 10)}.csv`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
  } finally {
    exporting.value = false
  }
}

async function sendMock() {
  await request({
    url: '/iot/mock/telemetry',
    method: 'post',
    data: { deviceCode: mockForm.deviceCode, metrics: { [mockForm.metric]: mockForm.value } }
  })
  ElMessage.success('上报成功')
  mockVisible.value = false
  loadDevices()
  loadOverview()
  loadAlarms()
}

async function openMetrics(row: any) {
  currentDevice.value = row
  metricsRows.value = []
  metricKeys.value = []
  metricsVisible.value = true
  loadMetrics()
}

async function loadMetrics() {
  metricsLoading.value = true
  try {
    const r: any = await request({
      url: `/iot/device/${currentDevice.value.id}/metrics`,
      method: 'get',
      params: { ...metricsQuery }
    })
    metricsRows.value = r.data || []
    metricKeys.value = metricsRows.value.length ? Object.keys(metricsRows.value[0]) : []
  } finally {
    metricsLoading.value = false
  }
}

onMounted(() => {
  const tabParam = typeof route.query.tab === 'string' ? route.query.tab : ''
  if (['device', 'rule', 'alarm'].includes(tabParam)) {
    tab.value = tabParam
  }
  loadOverview()
  loadDevices()
  loadRules()
  loadAlarms()
})
</script>

<style scoped>
.health {
  display: grid;
  grid-template-columns: minmax(220px, 1.2fr) minmax(0, 2fr);
  gap: var(--space-5);
  align-items: center;
}

.health-main {
  min-width: 0;
}

.health-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
}

.health-label {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.health-value {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
  margin: var(--space-1) 0 var(--space-2);
}

.health-value b {
  font-size: 24px;
  line-height: 32px;
  font-weight: 600;
}

.health-total {
  color: var(--wms-text-secondary);
  font-size: var(--font-13);
}

.health-rate {
  margin-left: auto;
  color: var(--wms-text-secondary);
  font-size: var(--font-13);
}

.health-meter {
  height: 6px;
  border-radius: 3px;
  background: var(--wms-border);
  overflow: hidden;
}

.health-fill {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: var(--wms-success);
}

.health-fill.is-low {
  background: var(--wms-warning);
}

.health-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
}

.health-stat {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-left: var(--space-4);
  border-left: 1px solid var(--wms-border);
}

.health-stat-label {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: 18px;
}

.health-stat-value {
  font-size: 20px;
  line-height: 28px;
  font-weight: 600;
}

.health-stat-value.is-warn {
  color: var(--wms-warning);
}

.health-stat-value.is-danger {
  color: var(--wms-danger);
}

.alarm-strip {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  border-color: var(--wms-warning);
  background: var(--wms-warning-light);
}

.alarm-strip.is-p1 {
  border-color: var(--wms-danger);
  background: var(--wms-danger-light);
}

.alarm-icon {
  font-size: 20px;
  color: var(--wms-warning);
}

.alarm-strip.is-p1 .alarm-icon {
  color: var(--wms-danger);
}

.alarm-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  flex: 1;
}

.alarm-text b {
  font-size: var(--font-13);
  line-height: 18px;
}

.alarm-text span {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: 18px;
}

.tab-toolbar {
  margin-bottom: var(--space-3);
}

.tab-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: var(--space-3);
}

.filter-md {
  width: 160px;
}

.filter-sm {
  width: 130px;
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

.dialog-toolbar {
  margin-bottom: var(--space-3);
}

@media (max-width: 1100px) {
  .health {
    grid-template-columns: minmax(0, 1fr);
  }
  .health-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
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

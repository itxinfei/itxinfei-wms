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
              <el-button @click="openImport">导入密钥</el-button>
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
                <el-button link type="primary" @click="openDetail(row)">详情</el-button>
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

    <el-dialog v-model="importVisible" title="批量导入设备密钥" width="min(720px, 94%)">
      <div class="import-hint">
        <p>CSV 表头：设备编码、设备名称、设备类型、密钥、库区、库位、协议、备注。设备不存在则新建，已存在则更新非空字段；新建设备密钥留空会生成随机密钥。</p>
        <div class="import-tools">
          <el-button @click="pickImportFile">选择 CSV</el-button>
          <el-button link @click="downloadImportTemplate">下载模板</el-button>
          <span class="wms-muted">{{ importParsed.rows.length }} 行</span>
        </div>
      </div>
      <input ref="importFile" type="file" accept=".csv,.txt" class="import-file" @change="readImportFile" />
      <el-input
        v-model="importText"
        type="textarea"
        :rows="9"
        placeholder="设备编码,设备名称,设备类型,密钥,库区,库位,协议,备注"
      />
      <el-alert v-if="importParsed.error" :title="importParsed.error" type="error" :closable="false" show-icon class="import-alert" />
      <div v-if="importResult" class="import-result">
        <el-alert
          :title="`共 ${importResult.total} 行，新增 ${importResult.created}，更新 ${importResult.updated}，失败 ${importResult.failed}`"
          :type="importResult.failed ? 'warning' : 'success'"
          :closable="false"
          show-icon
        />
        <ul v-if="importResult.failed" class="import-error-list">
          <li v-for="item in importResult.errors" :key="`${item.row}-${item.deviceCode}`">
            <span class="import-error-row">数据行 {{ item.row }}</span>
            <span class="import-error-code">{{ item.deviceCode || '—' }}</span>
            <span class="import-error-reason">{{ item.reason }}</span>
          </li>
        </ul>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importLoading" @click="submitImport">开始导入</el-button>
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

    <el-drawer v-model="detail.visible" :title="detailTitle" size="min(780px, 94%)" destroy-on-close class="device-drawer">
      <div class="detail-body">
        <section class="detail-hero">
          <div class="detail-hero-main">
            <div class="detail-title">
              <el-tag size="small" effect="plain" :type="deviceStatusType(detail.row.status)">{{ deviceStatusText(detail.row.status) }}</el-tag>
              <b>{{ detail.row.deviceName || detail.row.deviceCode || '设备详情' }}</b>
              <span class="detail-code">{{ detail.row.deviceCode || '—' }}</span>
            </div>
            <p class="detail-note">
              {{ deviceTypeText(detail.row.deviceType) }} · {{ detail.row.protocol || 'MQTT' }} · {{ detail.row.areaName || '未绑定库区' }}
            </p>
          </div>
          <div class="detail-heart">
            <span>最后心跳</span>
            <b>{{ fmt(detail.row.lastHeartbeat) || '从未上报' }}</b>
          </div>
        </section>

        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="设备编码">{{ detail.row.deviceCode || '—' }}</el-descriptions-item>
          <el-descriptions-item label="设备名称">{{ detail.row.deviceName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="所属仓库">{{ detail.row.warehouseName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="库区 / 库位">{{ detail.row.areaName || '—' }} / {{ detail.row.locationCode || '—' }}</el-descriptions-item>
          <el-descriptions-item label="固件版本">{{ detail.row.firmware || '未上报' }}</el-descriptions-item>
          <el-descriptions-item label="备注">{{ detail.row.remark || '—' }}</el-descriptions-item>
        </el-descriptions>

        <section class="detail-section">
          <div class="detail-section-head">
            <div>
              <b>指标趋势</b>
              <span class="detail-section-note">{{ detail.metricsLoading && !detail.metric ? '查询中' : detail.metric ? metricLabel(detail.metric) : '暂无指标' }}</span>
            </div>
            <el-radio-group v-model="detail.range" size="small" @change="loadDetailMetrics">
              <el-radio-button value="1 hour">1h</el-radio-button>
              <el-radio-button value="24 hours">24h</el-radio-button>
              <el-radio-button value="7 days">7d</el-radio-button>
            </el-radio-group>
          </div>

          <div v-if="metricOptions.length" class="detail-metrics">
            <button
              v-for="item in metricOptions"
              :key="item.metric"
              type="button"
              class="metric-cell"
              :class="{ 'is-active': item.metric === detail.metric }"
              @click="detail.metric = item.metric"
            >
              <span>{{ metricLabel(item.metric) }}</span>
              <b class="wms-num">{{ item.last }}</b>
            </button>
          </div>

          <div v-if="chart.points" class="detail-chart">
            <div class="chart-meta">
              <span>{{ metricLabel(detail.metric) }} 走势</span>
              <span class="wms-num">最低 {{ chart.min }} · 最高 {{ chart.max }}</span>
            </div>
            <svg class="chart-svg" viewBox="0 0 640 180" preserveAspectRatio="none" role="img" :aria-label="`${metricLabel(detail.metric)} 走势`">
              <line v-for="line in chart.grid" :key="line" x1="20" :y1="line" x2="620" :y2="line" class="chart-grid" />
              <polyline :points="chart.points" class="chart-line" />
            </svg>
            <div class="chart-axis">
              <span>{{ chart.start }}</span>
              <span>{{ chart.end }}</span>
            </div>
          </div>
          <el-empty v-else :description="detail.metricsLoading ? '正在查询指标' : '这个时段没有上报数据'" :image-size="64" />
        </section>

        <section class="detail-section">
          <div class="detail-section-head">
            <b>报警历史</b>
            <span class="detail-section-note">最近 10 条</span>
          </div>
          <el-table :data="detail.alarms" border size="small" max-height="260">
            <el-table-column prop="triggerTime" label="发生时间" width="136">
              <template #default="{ row }">{{ fmt(row.triggerTime) }}</template>
            </el-table-column>
            <el-table-column label="规则" min-width="100">
              <template #default="{ row }">
                <div class="rule-cell">
                  <span class="rule-level" :class="{ 'is-p1': row.level === 'P1' }">{{ row.level }}</span>
                  <span class="rule-name" :title="row.ruleName">{{ row.ruleName || '—' }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="70" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="alarmStatusType(row.status)">{{ alarmStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="这台设备还没有报警记录" :image-size="56" />
            </template>
          </el-table>
        </section>

        <section class="detail-section">
          <div class="detail-section-head">
            <b>指令记录</b>
            <span class="detail-section-note">{{ detail.commands.length }} 条</span>
          </div>
          <div class="command-form">
            <el-select v-model="commandForm.command" size="small" class="command-select">
              <el-option label="重启" value="restart" />
              <el-option label="校准" value="calibrate" />
              <el-option label="取配置" value="config" />
            </el-select>
            <el-input v-model="commandForm.payload" size="small" placeholder="可选参数" class="command-input" />
            <el-button size="small" :loading="commandLoading" @click="sendDeviceCommand">下发</el-button>
          </div>
          <p v-if="!overview.mqttEnabled" class="command-hint">MQTT 未启用：下发只记录“未发送”，不会触达设备。</p>
          <ul v-if="detail.commands.length" class="command-list">
            <li v-for="item in detail.commands" :key="item.id">
              <span class="command-time">{{ fmt(item.createTime) }}</span>
              <span class="command-name">{{ commandText(item.command) }}</span>
              <el-tag size="small" effect="plain" :type="commandStatusType(item.status)">{{ commandStatusText(item.status) }}</el-tag>
              <span class="command-note">{{ item.errorMessage || (item.status === 'ACKED' ? '设备已回执' : '—') }}</span>
            </li>
          </ul>
          <div v-else class="detail-placeholder">
            <span>还没有指令记录。MQTT 未启用时，下发会留下“未发送”审计记录。</span>
          </div>
        </section>
      </div>
      <template #footer>
        <el-button @click="detail.visible = false">关闭</el-button>
      </template>
    </el-drawer>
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
const importVisible = ref(false)
const importLoading = ref(false)
const importText = ref('')
const importResult = ref<any>(null)
const importFile = ref<HTMLInputElement>()
const deviceForm = reactive<any>({})
const ruleForm = reactive<any>({})
const mockForm = reactive<any>({ deviceCode: 'ENV-0001', metric: 'temp', value: 9.2 })
const commandForm = reactive({ command: 'restart', payload: '' })
const commandLoading = ref(false)
const detail = reactive<any>({
  visible: false,
  metricsLoading: false,
  row: {},
  metrics: [],
  metric: '',
  range: '24 hours',
  alarms: [],
  commands: []
})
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
const commandStatusMap: Record<string, { text: string; type: 'success' | 'warning' | 'danger' | 'info' }> = {
  PENDING: { text: '发送中', type: 'warning' },
  SENT: { text: '已发送', type: 'success' },
  ACKED: { text: '已回执', type: 'success' },
  FAILED: { text: '失败', type: 'danger' },
  SKIPPED: { text: '未发送', type: 'info' }
}
const commandStatusText = (v?: string) => commandStatusMap[v || '']?.text || v || '—'
const commandStatusType = (v?: string) => commandStatusMap[v || '']?.type || 'info'
const commandTextMap: Record<string, string> = { restart: '重启', calibrate: '校准', config: '取配置' }
const commandText = (v?: string) => commandTextMap[v || ''] || v || '—'

const rateWidth = computed(() => `${Math.min(Math.max(Number(overview.value.onlineRate || 0), 0), 100)}%`)
const metricLabelMap: Record<string, string> = {
  temp: '温度',
  humidity: '湿度',
  heartbeat: '心跳',
  battery: '电量',
  rssi: '信号'
}
const metricLabel = (name?: string) => metricLabelMap[name || ''] || name || '指标'
const detailTitle = computed(() => detail.row?.deviceName ? `${detail.row.deviceName} 详情` : detail.row?.deviceCode ? `${detail.row.deviceCode} 详情` : '设备详情')

const importHeaderMap: Record<string, string> = {
  设备编码: 'deviceCode',
  devicecode: 'deviceCode',
  设备名称: 'deviceName',
  devicename: 'deviceName',
  设备类型: 'deviceType',
  devicetype: 'deviceType',
  密钥: 'secret',
  secret: 'secret',
  库区: 'areaName',
  areaname: 'areaName',
  库位: 'locationCode',
  locationcode: 'locationCode',
  协议: 'protocol',
  protocol: 'protocol',
  备注: 'remark',
  remark: 'remark'
}
const importDeviceTypeMap: Record<string, string> = {
  环境传感器: 'ENV_SENSOR',
  温度传感器: 'ENV_SENSOR',
  温湿度: 'ENV_SENSOR',
  env_sensor: 'ENV_SENSOR',
  pda: 'PDA',
  电子标签: 'ESL',
  esl: 'ESL',
  摄像头: 'CAMERA',
  camera: 'CAMERA',
  网关: 'GATEWAY',
  gateway: 'GATEWAY',
  打印机: 'PRINTER',
  printer: 'PRINTER',
  其他: 'OTHER',
  other: 'OTHER'
}

function normalizeImportHeader(value: string) {
  return value.replace(/^\uFEFF/, '').trim().toLowerCase().replace(/[\s_-]/g, '')
}

function normalizeImportDeviceType(value: string) {
  const raw = value.trim()
  const key = raw.toLowerCase().replace(/\s+/g, '_')
  return importDeviceTypeMap[raw] || importDeviceTypeMap[key] || raw
}

function parseImportCsv(text: string): { rows: any[]; error: string } {
  if (!text.trim()) {
    return { rows: [], error: '' }
  }
  const table: string[][] = []
  let row: string[] = []
  let field = ''
  let quoted = false
  for (let i = 0; i < text.length; i++) {
    const ch = text[i]
    if (quoted) {
      if (ch === '"') {
        if (text[i + 1] === '"') {
          field += '"'
          i++
        } else {
          quoted = false
        }
      } else {
        field += ch
      }
    } else if (ch === '"') {
      quoted = true
    } else if (ch === ',') {
      row.push(field)
      field = ''
    } else if (ch === '\n') {
      row.push(field)
      table.push(row)
      row = []
      field = ''
    } else if (ch !== '\r') {
      field += ch
    }
  }
  if (quoted) {
    return { rows: [], error: 'CSV 引号未闭合，请检查文件' }
  }
  row.push(field)
  table.push(row)
  const lines = table.filter(line => line.some(cell => cell.trim()))
  if (!lines.length) {
    return { rows: [], error: '' }
  }
  const headers = lines[0].map(normalizeImportHeader)
  const mapped = headers.map(header => importHeaderMap[header] || '')
  if (!mapped.some(Boolean)) {
    return { rows: [], error: '未识别表头，请使用设备编码、密钥等列名' }
  }
  const rows = lines.slice(1).map(line => {
    const item: Record<string, string> = {}
    mapped.forEach((key, index) => {
      if (key) {
        item[key] = (line[index] || '').trim()
      }
    })
    if (item.deviceType) {
      item.deviceType = normalizeImportDeviceType(item.deviceType)
    }
    return item
  })
  return { rows, error: '' }
}

const importParsed = computed(() => parseImportCsv(importText.value))

function fmtNum(value: any) {
  const n = Number(value)
  if (!Number.isFinite(n)) {
    return '—'
  }
  return n.toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

const metricOptions = computed(() => {
  const latest = new Map<string, number>()
  detail.metrics.forEach((row: any) => {
    if (row?.metric) {
      latest.set(row.metric, Number(row.value))
    }
  })
  return Array.from(latest, ([metric, value]) => ({ metric, last: fmtNum(value) }))
})

function formatChartTime(value: any) {
  const raw = String(value || '')
  if (!raw) return '—'
  const iso = /Z|[+-]\d\d:\d\d$/.test(raw) ? raw : `${raw}Z`
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) {
    return raw.replace('T', ' ').slice(5, 16)
  }
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  return `${month}-${day} ${hour}:${minute}`
}

const chart = computed(() => {
  const series = detail.metrics.filter((row: any) => row?.metric === detail.metric && Number.isFinite(Number(row.value)))
  if (!series.length) {
    return { points: '', grid: [], min: '—', max: '—', start: '—', end: '—' }
  }
  const values = series.map((row: any) => Number(row.value))
  const minValue = Math.min(...values)
  const maxValue = Math.max(...values)
  const span = Math.max(maxValue - minValue, 0.000001)
  const points = series.map((row: any, index: number) => {
    const x = series.length === 1 ? 320 : 20 + (index / (series.length - 1)) * 600
    const y = 160 - ((Number(row.value) - minValue) / span) * 140
    return `${x.toFixed(1)},${y.toFixed(1)}`
  }).join(' ')
  return {
    points,
    grid: [40, 80, 120, 160],
    min: fmtNum(minValue),
    max: fmtNum(maxValue),
    start: formatChartTime(series[0].time),
    end: formatChartTime(series[series.length - 1].time),
  }
})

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

function openImport() {
  importText.value = ''
  importResult.value = null
  importVisible.value = true
}

function pickImportFile() {
  importFile.value?.click()
}

async function readImportFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) {
    return
  }
  if (file.size > 1024 * 1024) {
    ElMessage.error('CSV 文件不能超过 1MB')
    return
  }
  importText.value = await file.text()
  importResult.value = null
}

function downloadImportTemplate() {
  const csv = '\uFEFF设备编码,设备名称,设备类型,密钥,库区,库位,协议,备注\n'
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'device-import-template.csv'
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

async function submitImport() {
  if (importParsed.value.error) {
    ElMessage.error(importParsed.value.error)
    return
  }
  if (!importParsed.value.rows.length) {
    ElMessage.warning('没有可导入的数据')
    return
  }
  importLoading.value = true
  try {
    const r: any = await request({ url: '/iot/device/import', method: 'post', data: { rows: importParsed.value.rows } })
    importResult.value = r.data
    if (Number(r.data?.failed || 0) > 0) {
      ElMessage.warning(`导入完成，失败 ${r.data.failed} 行`)
    } else {
      ElMessage.success(`导入完成：新增 ${r.data?.created || 0}，更新 ${r.data?.updated || 0}`)
    }
    if (Number(r.data?.created || 0) + Number(r.data?.updated || 0) > 0) {
      await Promise.all([loadDevices(), loadOverview()])
    }
  } finally {
    importLoading.value = false
  }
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

async function openDetail(row: any) {
  Object.assign(detail, {
    visible: true,
    metricsLoading: true,
    row,
    metrics: [],
    metric: '',
    range: '24 hours',
    alarms: [],
    commands: []
  })
  commandForm.payload = ''
  await Promise.allSettled([loadDetailMetrics(), loadDetailAlarms(), loadDetailCommands()])
}

async function loadDetailMetrics() {
  if (!detail.row?.id) {
    return
  }
  detail.metricsLoading = true
  try {
    const r: any = await request({
      url: `/iot/device/${detail.row.id}/metrics`,
      method: 'get',
      params: { range: detail.range, step: 300 }
    })
    detail.metrics = r.data || []
    const metrics = Array.from(new Set<string>(detail.metrics.map((item: any) => item.metric).filter(Boolean)))
    if (!detail.metric || !metrics.includes(detail.metric)) {
      detail.metric = metrics[0] || ''
    }
  } catch {
    detail.metrics = []
    detail.metric = ''
  } finally {
    detail.metricsLoading = false
  }
}

async function loadDetailAlarms() {
  if (!detail.row?.id) {
    return
  }
  try {
    const r: any = await request({
      url: '/iot/alarm/page',
      method: 'get',
      params: { current: 1, size: 10, deviceId: detail.row.id, descs: 'triggerTime' }
    })
    detail.alarms = r.data?.records || []
  } catch {
    detail.alarms = []
  }
}

async function loadDetailCommands() {
  if (!detail.row?.id) {
    return
  }
  try {
    const r: any = await request({
      url: `/iot/device/${detail.row.id}/commands`,
      method: 'get'
    })
    detail.commands = r.data || []
  } catch {
    detail.commands = []
  }
}

async function sendDeviceCommand() {
  if (!detail.row?.id) {
    return
  }
  commandLoading.value = true
  try {
    const r: any = await request({
      url: `/iot/device/${detail.row.id}/command`,
      method: 'post',
      data: { command: commandForm.command, payload: commandForm.payload }
    })
    const record = r.data
    if (record?.status === 'SKIPPED') {
      ElMessage.warning(record.errorMessage || '指令未发送')
    } else if (record?.status === 'FAILED') {
      ElMessage.error(record.errorMessage || '指令发送失败')
    } else {
      ElMessage.success('指令已发送')
    }
    commandForm.payload = ''
    await loadDetailCommands()
  } finally {
    commandLoading.value = false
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

.detail-body {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.detail-hero {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--wms-border);
}

.detail-hero-main {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}

.detail-title {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}

.detail-title b {
  font-size: var(--font-18);
  line-height: var(--line-24);
}

.detail-code {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.detail-note {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.detail-heart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  flex-shrink: 0;
  text-align: right;
}

.detail-heart span {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.detail-heart b {
  font-size: var(--font-13);
  font-weight: 500;
}

.detail-section {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding-top: var(--space-4);
  border-top: 1px solid var(--wms-border);
}

.detail-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}

.detail-section-head b {
  font-size: var(--font-14);
}

.detail-section-note {
  margin-left: var(--space-2);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.detail-metrics {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: var(--space-2);
}

.metric-cell {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: var(--space-1);
  min-width: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--wms-text);
  font: inherit;
  text-align: left;
  cursor: pointer;
}

.metric-cell:hover {
  border-color: var(--wms-border-strong);
}

.metric-cell.is-active {
  border-color: var(--wms-primary);
  background: var(--wms-primary-light);
}

.metric-cell span {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.metric-cell b {
  font-size: var(--font-14);
  line-height: var(--line-20);
  font-weight: 600;
}

.detail-chart {
  padding: var(--space-3);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
}

.chart-meta,
.chart-axis {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.chart-svg {
  display: block;
  width: 100%;
  height: 180px;
}

.chart-grid {
  stroke: var(--wms-border);
  stroke-width: 1;
}

.chart-line {
  fill: none;
  stroke: var(--wms-primary);
  stroke-width: 2;
  vector-effect: non-scaling-stroke;
}

.detail-placeholder {
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  background: var(--wms-panel-alt);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.command-form {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-bottom: var(--space-2);
}

.command-select {
  width: 112px;
  flex: none;
}

.command-input {
  flex: 1 1 140px;
  min-width: 0;
}

.command-hint {
  margin: 0 0 var(--space-2);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.command-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  margin: 0;
  padding: 0;
  list-style: none;
}

.command-list li {
  display: grid;
  grid-template-columns: 96px 72px 62px minmax(0, 1fr);
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  background: var(--wms-panel-alt);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.command-list li span {
  min-width: 0;
  overflow-wrap: anywhere;
}

.command-time,
.command-note {
  color: var(--wms-text-secondary);
}

.command-name {
  color: var(--wms-text);
}

.import-hint p {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.import-tools {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-2);
}

.import-file {
  display: none;
}

.import-alert {
  margin-top: var(--space-3);
}

.import-result {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin-top: var(--space-3);
}

.import-error-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  margin: 0;
  padding: 0;
  list-style: none;
}

.import-error-list li {
  display: grid;
  grid-template-columns: 72px minmax(100px, 0.6fr) minmax(0, 1.4fr);
  gap: var(--space-2);
  padding: var(--space-2);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  background: var(--wms-panel-alt);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.import-error-list li span {
  min-width: 0;
  overflow-wrap: anywhere;
}

.import-error-code {
  color: var(--wms-text);
}

.import-error-reason {
  color: var(--wms-warning-strong);
}

.rule-cell {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
}

.rule-level {
  flex-shrink: 0;
  color: var(--wms-warning-strong);
  font-size: var(--font-12);
  font-weight: 600;
}

.rule-level.is-p1 {
  color: var(--wms-danger-strong);
}

.rule-name {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 700px) {
  .detail-hero {
    flex-direction: column;
  }
  .detail-heart {
    text-align: left;
  }
  .command-list li {
    grid-template-columns: 96px 1fr auto;
  }
  .command-note {
    grid-column: 1 / -1;
  }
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

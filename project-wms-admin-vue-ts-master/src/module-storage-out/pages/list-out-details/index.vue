<template>
  <div class="divWarehouse outDetails">
    <el-collapse
      v-model="activeNames"
      @change="handleChange"
    >
      <el-collapse-item
        title="基础信息"
        name="1"
      >
        <div class="main">
          <div class="divSteps">
            <el-steps
              :active="baseData.status-1"
              finish-status="success"
            >
              <el-step
                v-for="(item,i) in statusData"
                :key="i"
                :title="item.label"
                :description="item.time"
              >
              </el-step>
            </el-steps>
          </div>
          <div class="baseInfo">
            <el-row :gutter="30">
              <el-col :span="6">
                <p>出库单号</p>
                <p>{{baseData.code}}</p>
              </el-col>
              <el-col :span="6">
                <p>创建时间</p>
                <p>{{baseData.createTime}}</p>
              </el-col>
              <el-col :span="6">
                <p>计划到达时间</p>
                <p>{{baseData.code}}</p>
              </el-col>
              <el-col :span="6">
                <p>出库类型</p>
                <p v-if="baseData.type==='0'">B2B出库</p>
              </el-col>
            </el-row>
            <el-row
              :gutter="30"
              style="padding-top:20px"
            >
              <el-col :span="6">
                <p>仓库名称</p>
                <p>{{baseData.warehouseName}}</p>
              </el-col>
              <el-col :span="6">
                <p>库区名称</p>
                <p>{{baseData.areaName}}</p>
              </el-col>
            </el-row>
          </div>
        </div>
      </el-collapse-item>
      <el-collapse-item
        title="货主信息"
        name="2"
      >
        <div class="main">
          <div class="baseInfo">
            <el-row :gutter="30">
              <el-col :span="6">
                <p>货主编号</p>
                <p>{{baseData.ownerCode}}</p>
              </el-col>
              <el-col :span="6">
                <p>货主名称</p>
                <p>{{baseData.ownerName}}</p>
              </el-col>
              <el-col :span="6">
                <p>联系人</p>
                <p>{{ownerData.personName}}</p>
              </el-col>
              <el-col :span="6">
                <p>联系电话</p>
                <p>{{ownerData.phone}}</p>
              </el-col>
            </el-row>
          </div>
        </div>
      </el-collapse-item>
      <el-collapse-item
        title="货品信息"
        name="3"
      >
        <div class="">
          <!-- 表格数据 -->
          <div v-if="listData.length>0">
            <div class="infoTip" v-if="baseData.goodsTotal>0&&baseData.volumeTotal>0">总计：{{baseData.goodsTotal}}个 总体积 {{baseData.volumeTotal}}m³</div>
            <el-table
              :data="listData"
              stripe
              border
              style="width: 100%"
              v-loading="loading"
            >
              <el-table-column
                type="index"
                align="center"
                label="序号"
                width="68"
              />
              <el-table-column
                prop="goodsCode"
                align="center"
                label="货品编号"
                width="160"
              />
              <el-table-column
                prop="goodsBarCode"
                align="center"
                label="货品条码"
                width="160"
              />
              <el-table-column
                prop="goodsName"
                align="center"
                label="货品名称"
                width="160"
              />
              <el-table-column
                prop="goodsTypeName"
                align="center"
                label="货品类型"
                width="160"
              />
              <el-table-column
                prop="ownerName"
                align="center"
                label="货主名称"
                width="160"
              />
              <el-table-column
                prop="stockTotal"
                align="center"
                label="货品数量"
                width="160"
              />
              <el-table-column
                prop="goodsVolume"
                align="center"
                label="体积(m³)"
                sortable
                width="160"
              />
              <el-table-column
                prop="goodsUnit"
                align="center"
                label="单位"
                sortable
                width="180"
              />
              <el-table-column
                prop="stockFree"
                align="center"
                label="可用库存"
                width="160"
              />
              <el-table-column
                prop="outboundNum"
                align="center"
                label="发货数量"
                width="160"
              />
            </el-table>
            <!-- end -->
            <!-- 分页 -->
            <base-pagination
              :total="total"
              :limit="search.size"
              @current-change="handleCurrentChange"
              @size-change="handleSizeChange"
            ></base-pagination>
            <!-- end -->
          </div>
          <div
            v-else
            class="emptyTip"
          >
            <span class="imgIcon"></span>
            <p>暂无出库单</p>
          </div>
        </div>
      </el-collapse-item>
      <el-collapse-item
        title="运输信息"
        name="4"
      >
        <div class="main">
          <div class="baseInfo">
            <el-row :gutter="30">
              <el-col :span="6">
                <p>运单编号</p>
                <p>{{baseData.billCode}}</p>
              </el-col>
              <el-col :span="6">
                <p>承运商</p>
                <p>{{baseData.carrierName}}</p>
              </el-col>
              <el-col :span="6">
                <p>计划出库时间</p>
                <p>{{baseData.planOutTime}}</p>
              </el-col>
              <el-col :span="6">
                <p>司机名称</p>
                <p>{{baseData.driverName}}</p>
              </el-col>
            </el-row>
            <el-row
              :gutter="30"
              style="padding-top:20px"
            >
              <el-col :span="6">
                <p>司机电话</p>
                <p>{{baseData.driverPhone}}</p>
              </el-col>
              <el-col :span="6">
                <p>收货人名称</p>
                <p>{{baseData.receiverName}}</p>
              </el-col>
            </el-row>
          </div>
        </div>
      </el-collapse-item>
      <el-collapse-item
      v-if="handoverEntityData!==null || pickingEntityData!==null"
        title="任务信息"
        name="5"
      >
        <div class="" >
          <div v-if="pickingEntityData!==null">
          <div class="infoTip">拣货任务</div>
          <div
            class="baseInfo"
          >
            <el-row :gutter="30">
              <el-col :span="6">
                <p>任务编号</p>
                <p>{{pickingEntityData.code}}</p>
              </el-col>
              <el-col :span="6">
                <p>任务状态</p>
                <p><span v-if="pickingEntityData.status===1">待分配</span><span v-if="pickingEntityData.status===2">拣货中</span><span v-if="pickingEntityData.status===3">拣货完成</span></p>
              </el-col>
              <el-col :span="6">
                <p>拣货人</p>
                <p>{{pickingEntityData.personName}}</p>
              </el-col>
              <el-col :span="6">
                <p>开始时间</p>
                <p>{{pickingEntityData.createTime}}</p>
              </el-col>
            </el-row>
            <el-row
              :gutter="30"
              style="padding-top:20px"
            >
              <el-col :span="6">
                <p>完成时间</p>
                <p>{{pickingEntityData.updateTime}}</p>
              </el-col>
            </el-row>
          </div>

          </div>
          <div v-if="handoverEntityData!==null">
                      <div class="infoTip">交接任务</div>
          <div
            class="baseInfo"
          >
            <el-row :gutter="30">
              <el-col :span="6">
                <p>任务编号</p>
                <p>{{handoverEntityData.billCode}}</p>
              </el-col>
              <el-col :span="6">
                <p>任务状态</p>
                <p><span v-if="handoverEntityData.status===1">新建</span><span v-if="handoverEntityData.status===2">交接中</span><span v-if="handoverEntityData.status===3">交接完成</span></p>
              </el-col>
              <el-col :span="6">
                <p>交接人</p>
                <p>{{handoverEntityData.handoverName}}</p>
              </el-col>
              <el-col :span="6">
                <p>开始时间</p>
                <p>{{handoverEntityData.createTime}}</p>
              </el-col>
            </el-row>
            <el-row
              :gutter="30"
              style="padding-top:20px"
            >
              <el-col :span="6">
                <p>完成时间</p>
                <p>{{handoverEntityData.updateTime}}</p>
              </el-col>
            </el-row>
          </div>
          </div>
        </div>
      </el-collapse-item>
    </el-collapse>
  </div>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator'
// 公用组件
// 分页
import BasePagination from '@/components/base-pagination/index.vue'
// 基础数据
import {
  storageInStepCancleOptions,
  storageOutStatus
} from '@/utils/common-select-data'
// api数据接口
import { getDetails, getOutboundDetailList } from '@/module-storage-out/api/out'

@Component({
  name: 'ListOutDetails',
  components: {
    BasePagination
  }
})
export default class extends Vue {
  private activeNames = ['1']
  private baseData = {}
  private statusData = []
  private listData = []
  private activeStep = 0
  private total = 0
  private storageOutStatusData = {}
  private ownerData = {}
  private pickingEntityData = {}
  private handoverEntityData = {}
  private loading = false
  private search = {
    id: '', // id
    size: 10, // 每页显示10条
    current: 1 // 当前页
  }

  created() {
    this.getDitails()
    this.storageOutStatusData = storageOutStatus
    this.getList()
  }

  // 功能
  private async getList() {
    const params = {
      ...this.search,
      masterId: this.$route.params.id
    }
    const { data } = await getOutboundDetailList(params)
    this.listData = data.records
    this.total = parseInt(data.total, 10)
  }

  private async getDitails() {
    const id = this.$route.params.id
    if (id !== '') {
      const { data } = await getDetails(id)
      this.baseData = data
      this.ownerData = data.owner
      this.pickingEntityData = data.pickingEntity
      this.handoverEntityData = data.handoverEntity
      const dataArr: any = []
      let stepOptions = storageOutStatus
      if (data.status === 3) {
        stepOptions = storageInStepCancleOptions
      }
      stepOptions.forEach((item:any, i: number) => {
        const obj = { label: item.label } as any
        ;(this.baseData as any).timeArray.forEach((val: any, n: any) => {
          if (i === n) {
            obj.time = val
          }
        })
        dataArr.push(obj)
      })
      this.statusData = dataArr
      console.log(this.baseData, 123)
    }
  }

  // ui
  handleChange(val: any) {
    console.log(val)
  }

  // 当前页
  private handleCurrentChange(page: number) {
    this.search.current = page
    this.getList()
  }

  // 每页条数
  private handleSizeChange(page: number) {
    this.search.size = page
    this.search.current = 1
    this.getList()
  }
}
</script>

<style scoped>
.divSteps {
  width: 70%;
  margin: 22px auto 37px;
}
</style>

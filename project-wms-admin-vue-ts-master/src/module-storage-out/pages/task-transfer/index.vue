<template>
  <div class="divWarehouse">
    <!-- 搜索 -->
    <div class="box divHead">
      <div class="serchForm">
        <el-form
          ref="ruleForm"
          :inline="true"
          :model="search"
        >
          <el-row :gutter="30">
            <el-col :span="8">
              <el-form-item
                label="交接编号"
                prop="code"
              >
                <el-input
                  v-model="search.code"
                  placeholder="请输入"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item
                label="出库单号"
                prop="outboundCode"
              >
                <el-input
                  v-model="search.outboundCode"
                  placeholder="请输入"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item
                label="承运商"
                prop="carrierName"
              >
                <el-input
                  v-model="search.carrierName"
                  placeholder="请输入"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>
      <div class="textRight">
        <base-button
          class="minorImportantButton btnSearch"
          @click="handleSearch"
        >搜索</base-button>
        <base-button
          class="unimportanceButton"
          @click="handleReset"
        >重置</base-button>
      </div>
    </div>
    <!-- end -->
    <!-- 表格数据 -->
    <div class="box">
      <div v-if="listData.length>0">
        <el-table
          :data="listData"
          stripe
          border
          style="width: 100%"
          v-loading="loading"
        >
          <el-table-column
            type="index"
            label="序号"
            width="68"
          />
          <el-table-column
            prop="code"
            label="交接编号"
            width="160"
          />
          <el-table-column
            prop="outboundCode"
            label="出库单号"
            width="160"
          />
          <el-table-column
            prop="createTime"
            label="创建时间"
            sortable
            width="200"
          />
          <el-table-column
            prop="createName"
            label="创建人"
            width="160"
          />
          <el-table-column
            prop="carrierName"
            label="承运商"
            width="160"
          />
          <el-table-column
            prop="billCode"
            label="运单号"
            width="160"
          />
          <el-table-column
            prop="status"
            label="交接状态"
            width="180"
            :filters="[{text: '新建', value: 1}, {text: '交接中', value: 2},{text: '交接完成', value: 3}]"
            :filter-method="filterHandler"
          >
            <template slot-scope="{row}">
              <span v-if="row.status===1">新建</span>
              <span v-if="row.status===2">交接中</span>
              <span v-if="row.status===3">交接完成</span>
            </template>
          </el-table-column>
          <el-table-column
            prop="handoverName"
            label="交接员"
            width="160"
          />
          <el-table-column
            prop="completionTime"
            label="交接完成时间"
            sortable
            width="200"
          />
          <el-table-column
            prop="driverName"
            label="交接司机"
            width="160"
          />
          <el-table-column
            prop="driverPhone"
            label="交接司机电话"
            width="160"
          />
          <el-table-column
            fixed="right"
            label="操作"
            width="160"
          >
            <template slot-scope="{ row }">
              <span v-if="row.status===1">
                <base-button
                  class="fontOperateButton"
                  @click="handleAllocation(row.id)"
                >分配</base-button>
              </span>
              <base-button
                v-if="row.status===2"
                class="fontOperateButton"
                @click="handleConnect(row.id)"
              >交接完成</base-button>
              <!-- <base-button
              v-if="row.status===3"
              class="fontOperateButton"
            >已完成</base-button> -->
            </template>
          </el-table-column>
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
        <p>暂无交货任务</p>
      </div>
    </div>
    <!-- 分配 -->
    <distribute-user-dialog
      :visible="dialogData.visible"
      @handlesubmit="handleAllocationSubmit"
      @getlist="getList"
      @handleclose="handleClose"
    ></distribute-user-dialog>
    <!-- end -->
    <!-- 交接完成 -->
    <dialog-connect
      :dialogData="dialogData"
      @handlesubmit="handleSubmit"
      @handleclose="handleCloseCnnect"
    ></dialog-connect>
    <!-- end -->
  </div>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator'
// 公用组件
// 按钮
import BaseButton from '@/components/base-button/index.vue'
// 分页
import BasePagination from '@/components/base-pagination/index.vue'
// 本模块组件
import DistributeUserDialog from '@/components/base-allocation/index.vue'
import DialogConnect from './components/connect.vue'
// interface接口
import { ICommonReturn } from '@/utils/common-interface'
import { ITastTableData } from '@/module-storage-out/interface/task-transfer'
// api数据接口
import {
  getTaskTransferList,
  pickingConnect,
  pickingDistribute
} from '@/module-storage-out/api/task-transfer'
@Component({
  name: 'ListTransfer',
  components: {
    BaseButton,
    BasePagination,
    DistributeUserDialog,
    DialogConnect
  }
})
export default class extends Vue {
  private listData: ITastTableData[] = []
  private total = 0
  private ref: any = this.$refs
  private loading = false
  private search = {
    id: '', // id
    code: '', // 单号
    outboundCode: '', // 出库单号
    carrierName: '', // 承运商
    size: 10, // 每页显示10条
    current: 1 // 当前页
  }

  private dialogData = {
    ids: [] as any,
    msg: '',
    dialogTitle: '',
    tip: '',
    listData: [],
    classTip: '',
    visible: false,
    iSvisible: false
  }

  private distributeUserDialogData = {
    id: '',
    name: ''
  }

  private personName = ''
  created() {
    this.getList()
  }

  // 功能
  private handleSearch() {
    this.getList()
  }

  // 获取数据
  private async getList() {
    this.loading = true
    const { data } = await getTaskTransferList(this.search)
    if (data) {
      this.loading = false
      this.listData = data.records
      this.total = parseInt(data.total, 10)
    }
  }

  // 确认交接
  private async handleSubmit() {
    this.dialogData.iSvisible = false
    const data: any = ((await pickingConnect(
      this.dialogData.ids
    )) as unknown) as ICommonReturn
    if (data.code === 0) {
      if (data.data.results.length > 0) {
        this.$message.success('交接成功')
        this.getList()
      }
      if (data.data.errors.length > 0) {
        this.$message.error(data.data.errors[0])
      }
      // if (data.data.errors.length > 0) {

      // } else {
      //   this.dialogData.iSvisible = false
      //   this.getList()
      //   this.$message.success('操作成功')
      // }
    } else {
      this.$message.error(data.msg)
    }
  }

  // 分配
  private async handleAllocationSubmit() {
    const params = {
      id: this.distributeUserDialogData.id,
      handoverName: this.distributeUserDialogData.name
    }
    const data = ((await pickingDistribute(params)) as unknown) as ICommonReturn
    if (data.code === 0) {
      this.dialogData.visible = false
      this.getList()
      this.$message.success('分配成功')
    } else {
      this.$message.error('分配失败')
    }
  }

  // 交接完成
  handleConnect(id: any) {
    this.dialogData.ids = [id]
    this.dialogData.iSvisible = true
    this.dialogData.dialogTitle = '交接完成'
    this.dialogData.msg = '确认交接完成么？'
  }

  // ui
  // 分配
  handleAllocation(id: string) {
    this.dialogData.visible = true
    this.distributeUserDialogData.id = id
  }

  // 重置
  handleReset() {
    this.ref.ruleForm.resetFields()
    this.getList()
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

  // 弹层关闭
  handleClose() {
    this.dialogData.visible = false
    this.getList()
  }

  handleCloseCnnect() {
    this.dialogData.iSvisible = false
    this.dialogData.listData = []
    this.dialogData.classTip = ''
    this.getList()
  }

  // 筛选交接状态
  filterHandler(value: any, row: any, column: any) {
    const property = column.property
    return row[property] === value
  }
}
</script>

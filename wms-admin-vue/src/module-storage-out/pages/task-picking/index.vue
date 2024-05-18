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
                label="拣货编号"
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
                label="货主名称"
                prop="ownerName"
              >
                <el-input
                  v-model="search.ownerName"
                  placeholder="请输入"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item
                label="拣货状态"
                prop="status"
              >
                <el-select
                  v-model="search.status"
                  clearable
                  placeholder="请选择"
                >
                  <el-option
                    v-for="item in pickingStatusData"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  ></el-option>
                </el-select>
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
    <div class="box divContent">
      <div class="tableInfo">
        <base-button
          class="importantButton"
          @click="handleAccomplish()"
        >拣货完成</base-button>
      </div>
      <!-- 表格数据 -->
      <div v-if="listData.length>0">
        <el-table
          ref="table"
          :data="listData"
          stripe
          border
          style="width: 100%"
          v-loading="loading"
          @selection-change="handleSelectionChange"
        >
          <el-table-column
            type="selection"
            align="center"
            width="65"
          />
          <el-table-column
            type="index"
            label="序号"
            width="68"
          />
          <el-table-column
            prop="code"
            label="拣货单号"
            width="160"
          />
          <el-table-column
            prop="outboundCode"
            label="出库单号"
            width="160"
          />
          <!-- <el-table-column
            prop="waveCode"
            label="波次单号"
            width="160"
          /> -->
          <el-table-column
            prop="createTime"
            label="创建时间"
            sortable
            width="200"
          />
          <el-table-column
            prop="ownerName"
            label="货主名称"
            width="280"
          />
          <el-table-column
            prop="warehouseName"
            label="仓库名称"
            width="280"
          />
          <el-table-column
            prop="areaName"
            label="库区名称"
            width="350"
          />
          <el-table-column
            prop="pickingNum"
            label="拣货数量"
            width="180"
          />
          <el-table-column
            prop="status"
            label="拣货状态"
            width="180"
            :filters="[{text: '待分配', value: 1}, {text: '拣货中', value: 2}, {text: '拣货完成', value: 3}]"
            :filter-method="filterHandler"
          >
            <template slot-scope="{row}">
              <span v-if="row.status===1">待分配</span>
              <span v-if="row.status===2">拣货中</span>
              <span v-if="row.status===3">拣货完成</span>
            </template>
          </el-table-column>
          <el-table-column
            prop="personName"
            label="负责人"
          />
          <el-table-column
            prop="realNum"
            label="实拣数量"
            sortable
            width="180"
          />
          <el-table-column
            prop="completionTime"
            label="完成时间"
            sortable
            width="200"
          />
          <el-table-column
            fixed="right"
            label="操作"
            width="180"
          >
            <template slot-scope="{ row }">
              <span>
                <base-button
                  v-if="row.status===1"
                  class="fontOperateButton"
                  @click="handleAllocation(row.id)"
                >分配</base-button>
                <span v-if="row.status===2">
                  <base-button
                    class="fontOperateButton"
                    @click="handleEntering(row.masterId)"
                  >拣选录入</base-button>
                  <base-button
                    class="fontOperateButton"
                    @click="handleAccomplish(row)"
                  >拣货完成</base-button>
                </span>
                <base-button
                  v-if="row.status===3"
                  class="fontOperateButton"
                  @click="handleDetails(row.masterId,'detail')"
                >查看详情</base-button>
              </span>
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
        <p>暂无拣货任务</p>
      </div>
      <!-- 分配 -->
      <distribute-user-dialog
        :visible="dialogData.visible"
        @handlesubmit="handleAllocationSubmit"
        @getlist="getList"
        @handleclose="handleClose"
      ></distribute-user-dialog>
      <!-- end -->
      <!-- 拣货完成 -->
      <dialog-accomplish
        :dialogData="dialogData"
        @handleclose="handleCloseAccomplish"
      ></dialog-accomplish>
    <base-list-dialog :visible="batchDialogData.visible"
                        :title="batchDialogData.title"
                        :subTitle="batchDialogData.subTitle"
                        :msg="batchDialogData.msg"
                        :itemList="batchDialogData.itemList"
                        :msgFailure="batchDialogData.msgFailure"
                        :itemListFailure="batchDialogData.itemListFailure"
                        @btn-sure-click="batchDialogData.visible = false"
                        >
      </base-list-dialog>
      <!-- end -->
    </div>
  </div>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator'
// 公用组件
import BaseListDialog from '@/components/base-dialog/index1.vue'

// 按钮
import BaseButton from '@/components/base-button/index.vue'
// 分页
import BasePagination from '@/components/base-pagination/index.vue'
// 基础数据
import { outPickingStatus } from '@/utils/common-select-data'
// 本模块组件
import DistributeUserDialog from '@/components/base-allocation/index.vue'
import DialogAccomplish from './components/accomplish.vue'
// interface接口
import { ICommonReturn, ICommonSelectOptions } from '@/utils/common-interface'
import { IPickingTableData } from '@/module-storage-out/interface/task-picking'
// api数据接口
import {
  getPickingList,
  pickingComplete,
  pickingDistribute
} from '@/module-storage-out/api/task-picking'
@Component({
  name: 'TaskListOut',
  components: {
    BaseButton,
    BasePagination,
    DistributeUserDialog,
    DialogAccomplish,
    BaseListDialog
  }
})
export default class extends Vue {
  private listData: IPickingTableData[] = []
  private total = 0
  private ref: any = this.$refs
  private loading = false
  private pickingStatusData: ICommonSelectOptions[] = []
  private accomplishData = []
  private search = {
    id: '', // id
    code: '', // 拣货编号
    ownerName: '', // 货主名称
    status: undefined,
    size: 10, // 每页显示10条
    current: 1 // 当前页
  }

  private dialogData = {
    msg: '',
    dialogTitle: '',
    listData: [],
    visible: false,
    iSvisible: false,
    classTip: '',
    ids: [] as any
  }

  private distributeUserDialogData = {
    id: '',
    name: ''
  }

  private batchDialogData={
    ids: [] as number[],
    title: '生成收货完成',
    subTitle: '',
    msg: '',
    itemList: [] as string[],
    visible: false,
    msgFailure: '',
    itemListFailure: [] as string[]
  }

  created() {
    this.getList()
    this.pickingStatusData = outPickingStatus
  }

  // 功能
  private handleSearch() {
    this.getList()
  }

  // 获取数据
  private async getList() {
    this.loading = true
    const params = {
      ...this.search
    }
    if (this.search.status === -1) {
      delete params.status
    }
    const { data } = await getPickingList(params)
    if (data) {
      this.loading = false
      this.listData = data.records
      this.total = parseInt(data.total, 10)
    }
  }

  // 拣货完成
  private async handleAccomplish(row: any) {
    if (row !== undefined) {
      const ids = [row.id]
      if (ids.length > 0) {
        this.dialogData.ids = ids
        this.ref.table.toggleRowSelection(row, true)
      }
    } else {
      if (this.accomplishData.length === 0) {
        this.$message({
          message: '请选择要拣货的数据',
          type: 'warning'
        })
        return false
      }
      this.accomplishData.forEach((val: any) => {
        this.dialogData.ids.push(val.id)
      })
    }
    this.batchDialogData = {
      ids: this.dialogData.ids,
      title: '拣货完成',
      subTitle: '',
      msg: '',
      itemList: [] as string[],
      visible: false,
      msgFailure: '',
      itemListFailure: [] as string[]
    }
    const data: any = ((await pickingComplete(
      this.dialogData.ids
    )) as unknown) as ICommonReturn
    this.batchDialogData.visible = true
    if (data.code === 0) {
      if (data.data.results.length > 0) {
        this.batchDialogData.msg = '交接任务编号如下，请在交接任务中查看'
        this.batchDialogData.itemList = data.data.results
        this.batchDialogData.subTitle = data.data.results.length + '个交接任务生成完成！'
        // this.dialogData.msg =
        //   '拣货完成，已生成交接任务！交接任务编号如下，请在交接任务中查看'
        // this.dialogData.listData = data.data.results
      }
      if (data.data.errors.length > 0) {
        // this.dialogData.msg = '拣货任务完成失败！'
        // this.dialogData.listData = data.data.errors
        // this.dialogData.classTip = 'errorTip'
        this.batchDialogData.msgFailure = '交接任务生成失败原因如下'
        this.batchDialogData.itemListFailure = data.data.errors
        this.batchDialogData.subTitle += (data.data.errors.length + '个交接任务生成失败！')
      }
      this.batchDialogData.visible = true
    }
    // (this.$refs.table as any).clearSelection()
    this.getList()
    this.clearSelection()
  }

  // 分配
  private async handleAllocationSubmit() {
    const params = {
      id: this.distributeUserDialogData.id,
      personName: this.distributeUserDialogData.name
    }
    const data = ((await pickingDistribute(params)) as unknown) as ICommonReturn
    if (data.code === 0) {
      this.dialogData.visible = false
      this.getList()
      this.$message.success('分配成功')
    } else {
      this.$message.error(data.msg)
    }
  }

  // ui
  // 拣货完成
  handleSelectionChange(value: any) {
    this.accomplishData = value
  }

  // 查看详情
  private handleDetails(id: string, val: any) {
    this.$router.push({ path: `task-picking/sure/${id}/${val}` })
  }

  // 分配
  private handleAllocation(id: string) {
    this.dialogData.visible = true
    this.distributeUserDialogData.id = id
  }

  // 拣选录入
  private handleEntering(masterId: string) {
    this.$router.push({ path: `task-picking/sure/${masterId}` })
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
  private handleClose() {
    this.dialogData.visible = false
    this.getList()
  }

  private handleCloseAccomplish() {
    this.dialogData.iSvisible = false
    this.dialogData.ids = []
    this.getList()
    this.clearSelection()
  }

  clearSelection() {
    this.ref.table.clearSelection()
  }

  // 筛选拣货状态
  private filterHandler(value: any, row: any, column: any) {
    const property = column.property
    return row[property] === value
  }
}
</script>

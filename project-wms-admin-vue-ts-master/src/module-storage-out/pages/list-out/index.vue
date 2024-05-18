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
                label="出库单号"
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
                label="运单编号"
                prop="billCode"
              >
                <el-input
                  v-model="search.billCode"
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
          @click="handleAdd"
        >新增出库单</base-button>
      </div>
      <!-- 表格数据 -->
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
          label="出库单号"
          width="160"
        />
        <el-table-column
          prop="billCode"
          label="货主运单编号"
          width="160"
        />
        <el-table-column
          prop="type"
          label="出库类型"
          width="160"
        >
          <template slot-scope="{row}">
            <span v-if="row.type==='0'">B2B出库</span>
          </template>
        </el-table-column>
        <el-table-column
          prop="ownerName"
          label="货主名称"
          width="160"
        />
        <el-table-column
          prop="warehouseName"
          label="出库仓库"
          width="280"
        />
        <el-table-column
          prop="areaName"
          label="出库库区"
          width="280"
        />
        <el-table-column
          prop="planOutTime"
          label="计划出库时间"
          sortable
          width="200"
        />
        <el-table-column
          prop="goodsNum"
          label="货品数量"
          sortable
          width="180"
        />
        <el-table-column
          prop="status"
          column-key="status"
          label="出库单状态"
          width="180"
          :filters="[{text: '新建', value: 1}, {text: '拣货中', value: 2}, {text: '已取消', value: 3}, {text: '拣货完成', value: 4}, {text: '交接中', value: 5}, {text: '交接完成', value: 6}]"
          :filter-method="filterHandler"
        >
          <template slot-scope="{row}">
            <span v-if="row.status===1">新建</span>
            <span v-if="row.status===2">拣货中</span>
            <span v-if="row.status===3">已取消</span>
            <span v-if="row.status===4">拣货完成</span>
            <span v-if="row.status===5">交接中</span>
            <span v-if="row.status===6">交接完成</span>
          </template>
        </el-table-column>
        <el-table-column
          prop="createName"
          label="创建人"
          width="180"
        />
        <el-table-column
          prop="createTime"
          label="创建时间"
          width="200"
        />
        <el-table-column
          fixed="right"
          label="操作"
          width="240"
        >
          <template slot-scope="{ row }">
            <span v-if="row.status===1">
              <base-button
                class="fontOperateButton"
                @click="handleEdit(row.id)"
              >修改详情</base-button>
              <base-button
                class="fontOperateButton"
                @click="handleCreate(row.id)"
              >生成拣货任务</base-button>
              <base-button
                class="fontOperateButton"
                @click="handleCancel(row)"
              >取消</base-button>
            </span>
            <span v-else>
              <base-button
                class="fontOperateButton"
                @click="handleDetails(row.id)"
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
        <p>暂无出库单</p>
      </div>
      <!-- 取消 -->
      <dialog-base
        :dialogData="dialogData"
        @handlesubmit="handleSubmit"
        @handleclose="handleClose"
      ></dialog-base>
      <!-- end -->
      <!-- 生成波次 -->
      <dialog-task
        :dialogData="dialogData"
        @handleclose="handleCloseHint"
      ></dialog-task>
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
// 按钮
import BaseButton from '@/components/base-button/index.vue'
import BaseListDialog from '@/components/base-dialog/index1.vue'
// 分页
import BasePagination from '@/components/base-pagination/index.vue'
// 本模块组件
import DialogBase from './components/dialog.vue'
import DialogTask from './components/create-task.vue'
// interface接口
import { ICommonReturn } from '@/utils/common-interface'
import { IOutboundTableData } from '@/module-storage-out/interface/out'
// api数据接口
import {
  getOutboundList,
  cancelOutbound,
  pickingOutbound
} from '@/module-storage-out/api/out'
@Component({
  name: 'ListOut',
  components: {
    BaseButton,
    BasePagination,
    DialogBase,
    DialogTask,
    BaseListDialog
  }
})
export default class extends Vue {
  private listData: IOutboundTableData[] = []
  private total = 0
  private ref: any = this.$refs
  private loading = false
  private search = {
    id: '', // id
    code: '', // 出库单号
    billCode: '', // 运单编号
    ownerName: '', // 货主名称
    size: 10, // 每页显示10条
    current: 1 // 当前页
  }

  private dialogData = {
    id: '',
    msg: '',
    dialogTitle: '',
    status: '',
    listData: [],
    classTip: '',
    visible: false,
    visibleTask: false
  }

  private batchDialogData = {
    ids: [] as number[],
    title: '',
    subTitle: '',
    msg: '',
    itemList: [] as string[],
    visible: false,
    msgFailure: '',
    itemListFailure: [] as string[]
  }

  created() {
    this.getList()
  }

  // 功能
  private handleSearch() {
    this.getList()
  }

  // 获取数据
  private async getList() {
    // this.loading = true
    const { data } = await getOutboundList(this.search)
    // this.loading = false
    this.listData = data.records
    this.total = parseInt(data.total, 10)
  }

  // 取消
  handleCancel(val: any) {
    this.dialogData.visible = true
    this.dialogData.msg = `确认取消出库单${val.code} 吗？`
    this.dialogData.id = val.id
    this.dialogData.status = val.status
    this.dialogData.dialogTitle = '取消确认'
  }

  // 确定取消
  private async handleSubmit() {
    const params = {
      id: this.dialogData.id,
      status: 3
    }
    const data = ((await cancelOutbound(params)) as unknown) as ICommonReturn
    if (data.code === 0) {
      this.dialogData.visible = false
      this.$message.success('取消成功')
      this.getList()
    } else {
      this.$message.error(data.msg)
    }
  }

  // 拣货任务
  private async handleCreate(id: string) {
    const ids = [id]
    const data: any = await pickingOutbound(ids)
    this.batchDialogData = {
      ids: [] as number[],
      title: '生成拣货任务',
      subTitle: '',
      msg: '',
      itemList: [] as string[],
      visible: false,
      msgFailure: '',
      itemListFailure: [] as string[]
    }
    // this.dialogData.dialogTitle = '生成拣货任务'
    // this.dialogData.visibleTask = true
    if (data.code === 0) {
      if (data.data.results.length > 0) {
        // this.dialogData.msg =
        //   '拣货任务执行成功！拣货任务已生成，拣货任务编号：请在拣货任务中查看'
        // this.dialogData.listData = data.data.results
        this.batchDialogData.msg = '拣货任务编号如下，请在拣货任务中查看'
        this.batchDialogData.itemList = data.data.results
        this.batchDialogData.subTitle = data.data.results.length + '个拣货任务生成成功！'
        this.getList()
      }
      if (data.data.errors.length > 0) {
        // this.dialogData.msg = '拣货任务执行失败！'
        // this.dialogData.listData = data.data.errors
        // this.dialogData.classTip = 'errorTip'
        this.batchDialogData.msgFailure = '拣货任务生成失败原因如下'
        this.batchDialogData.itemListFailure = data.data.errors
        this.batchDialogData.subTitle += (data.data.errors.length + '个拣货任务生成失败！')
      }
      this.batchDialogData.visible = true
    }
  }

  // ui
  // 添加出库单
  private handleAdd() {
    this.$router.push({ path: 'list-out/details/null' })
  }

  // 编辑出库单
  private handleEdit(id: string) {
    this.$router.push({ path: `list-out/details/${id}` })
  }

  // 查看详情
  private handleDetails(id: string) {
    this.$router.push({ path: `list-out/list-detail/${id}` })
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

  private handleCloseHint() {
    this.dialogData.visibleTask = false
    this.getList()
  }

  //
  private filterHandler(value: any, row: any) {
    // console.log(typeof value)
    // this.search.status = value
    // this.getList()
    // console.log(value)
    // this.search.status = String(value)
    // console.log(this.listData)
    // this.listData = this.listData.filter((obj) => (obj.status === value))
    // this.listData = this.listData.filter((obj) => {
    //   console.log(obj.status)
    //   // console.log(value)
    //   // if (obj.status === value) {
    //   //   return obj
    //   // }
    // })
    // console.log(this.listData)
    // let objArr = [] as any
    // this.listData.forEach((val: any) => {
    //   console.log(val.status)
    //   if (value === val.status) {
    //     objArr.push(val)
    //   }
    // })
    // console.log(objArr)
    // this.listData = []
    // this.listData = objArr
    // this.getList()
    return row.status === value
  }

  // handleCurrentTable(val: any) {
  //   console.log(val)
  // }
}
</script>

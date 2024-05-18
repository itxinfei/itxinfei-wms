<template>
  <div class="goodsBox">
    <div class="tableInfo">
      <base-button
        class="importantButton"
        @click="handleAdd"
      >添加货品</base-button>
      <base-button
        class="unimportanceButton"
        @click="batchDelete"
      >删除货品</base-button>
    </div>
    <div v-if="tableData.length>0">
      <div class="infoTip marginLeft">合计： <span>{{totalData.goodsTotal}} 个</span> 货品 总体积 <span>{{totalData.volumeTotal}} m³</span></div>
      <el-table
        ref="table"
        :data="tableData"
        stripe
        border
        style="width: 100%"
        v-loading="loading"
        @selection-change="handleSelectionChange"
      >
        <el-table-column
          type="selection"
          width="65"
        />
        <el-table-column
          type="index"
          label="序号"
          width="68"
        />
        <el-table-column
          prop="goodsCode"
          label="货品编号"
          width="160"
        />
        <el-table-column
          prop="goodsBarCode"
          label="货品条码"
          width="150"
        />
        <el-table-column
          prop="goodsName"
          label="货品名称"
          width="160"
        >
        </el-table-column>
        <el-table-column
          prop="goodsTypeName"
          label="货品类型"
          width="160"
        />
        <el-table-column
          prop="ownerName"
          label="货主名称"
          width="160"
        />
        <el-table-column
          prop="stockTotal"
          label="货品数量"
          width="160"
        >
        </el-table-column>
        <el-table-column
          prop="goodsVolume"
          label="体积(m³)"
          width="160"
        />
        <el-table-column
          prop="goodsUnit"
          label="单位"
          width="160"
        />
        <el-table-column
          prop="stockFree"
          label="可用库存"
          width="160"
        />
        <el-table-column
          prop="outboundNum"
          label="发货数量"
          width="160"
        >
            <template slot-scope="{ row }">
              <span v-if="!row.isEdit"><span v-if="row.outboundNum===null">0</span><span v-else>{{row.outboundNum}}</span></span>
              <el-input
                v-else
                v-model="row.outboundNum"
                placeholder="请输入"
                class="editInput"
              ></el-input>
              <span>
                <span
                  v-if="!row.isEdit"
                  class="imagesIcon imgEdit"
                  @click="handleEdit(row)"
                ></span>
                <span
                  v-if="row.isEdit"
                  class="imagesIcon imgSave"
                  @click="handleSave(row)"
                ></span>
              </span>
            </template>
        </el-table-column>
        <el-table-column
          label="操作"
          width="200"
          fixed="right"
        >
          <template slot-scope="{row}">
            <base-button
              class="fontOperateButton"
              @click="handleDelete(row)"
            >删除</base-button>
          </template>
        </el-table-column>
      </el-table>
      <!-- 分页 -->
      <base-pagination
        :total="total"
        :limit="search.size"
        @current-change="handleCurrentChange"
        @size-change="handleSizeChange"
      ></base-pagination>
    </div>
    <div
      v-else
      class="emptyTip"
    >
      <span class="imgIcon"></span>
      <p>暂无货品</p>
    </div>
    <goods-add
      ref="goodList"
      :visible="dialogVisible"
      :masterId="masterId"
      :formData="formData"
      @handleclose="handleCloseAdd"
    ></goods-add>
    <!-- 删除 -->
    <dialog-delete
      :dialogData="dialogData"
      @delete="deleteButton"
      @batchdelete="batchDelete"
      @clearselection="clearSelection"
      @handleclose="handleClose"
    ></dialog-delete>
    <!-- end -->
  </div>
</template>

<script lang="ts">
import { Component, Vue, Prop, Watch } from 'vue-property-decorator'
// 公用组件
// 分页
import BasePagination from '@/components/base-pagination/index.vue'
// 按钮
import BaseButton from '@/components/base-button/index.vue'
import GoodsAdd from './components/goods-add.vue'
import DialogDelete from './components/delete.vue'
// interface接口
import { ICommonReturn } from '@/utils/common-interface'
import { IGoodsTableData } from '@/module-storage-out/interface/out'
// api数据接口
import {
  getOutboundDetailList,
  updateOutboundList,
  deleteOutboundList,
  getOutboundListTotal,
  deletegoodIdMasterId
} from '@/module-storage-out/api/out'
import { mixins } from 'vue-class-component'
import SinglePage from '@/mixin/single-page'

@Component({
  name: 'ComponentCheckList',
  components: {
    BaseButton,
    BasePagination,
    GoodsAdd,
    DialogDelete
  }
})
export default class extends mixins(SinglePage) {
  @Prop({ default: null }) private ownerId!: string
  @Prop() private formData!: object
  @Prop() private masterId!: string

  private tableData: IGoodsTableData[] = []
  private loading = false
  private dialogVisible = false
  private el: any = this.$refs
  private googsNumber = ''
  private total = 0
  private cancelData = []
  private totalData = {}
  private dialogData = {
    id: '',
    msg: '',
    dialogTitle: '',
    visible: false
  }

  private search = {
    size: 10, // 每页显示10条
    current: 1 // 当前页
  }

  @Watch('masterId', { immediate: true })
  getRoleid() {
    // this.masterId && this.getList(this.masterId)
    new Promise(resolve => {
      this.deleteList(resolve)
    }).then(() => {
      this.masterId && this.getList(this.masterId)
      this.masterId && this.getTotal(this.masterId)
    })
  }

  created() {
    // this.initData()
  }

  // 功能
  // 获取基础信息
  initData() {
    new Promise(resolve => {
      this.deleteList(resolve)
    }).then(() => {
      this.getList(this.masterId)
      this.getTotal(this.masterId)
    })
  }

  // 根据选择不同的货主删除货品清单
  private async deleteList(resolve: Function) {
    const parent = this.$parent as any
    const map: Map<string, string> = parent.map
    if (map.size > 1) {
      await deletegoodIdMasterId({ masterId: this.masterId })
      map.clear()
      map.set(this.ownerId, this.ownerId)
      parent.map = map
    }
    resolve()
  }

  // 获取添加货品列表
  private async getList(val: string) {
    this.loading = true
    const params = {
      ...this.search,
      masterId: val
    }
    const { data } = await getOutboundDetailList(params)
    this.loading = false
    this.total = parseInt(data.total, 10)
    this.tableData = data.records.map((item: IGoodsTableData) => {
      return { ...item, isEdit: false }
    })
  }

  // 查询合计信息
  private async getTotal(val: string) {
    const { data } = await getOutboundListTotal(val)
    this.totalData = data
  }

  // 发货数量保存
  private async handleSave(row: any) {
    const params = {
      id: row.id,
      outboundNum: row.outboundNum
    }
    if (row.outboundNum || row.outboundNum === 0) {
      const data = ((await updateOutboundList(
        params
      )) as unknown) as ICommonReturn
      if (data.code === 0) {
        this.$set(row, 'isEdit', false)
        this.clearSelection()
        this.getTotal(this.masterId)
        this.getList(this.masterId)
        this.$message.success('操作成功')
      } else {
        this.$message.error(data.msg)
      }
    } else {
      this.$message.error('请输入实盘数量')
    }
  }

  // 删除
  private async deleteButton() {
    const ids: any[] = []
    this.cancelData.forEach((value: any) => {
      ids.push(value.id)
    })
    const data = ((await deleteOutboundList({
      ids: ids
    })) as unknown) as ICommonReturn
    if (data.code === 0) {
      this.cancelData = []
      this.getList(this.masterId)
      this.$message.success('操作成功')
    } else {
      this.$message.error(data.msg)
    }
    this.dialogData.visible = false
  }

  // ui
  handleAdd() {
    this.dialogVisible = true
    this.el.goodList.getAllList()
  }

  handleEdit(row: any) {
    this.el.table.toggleRowSelection(row, true)
    this.$set(row, 'isEdit', true)
  }

  // 单个删除
  handleDelete(row: any) {
    if (this.confirmMsg()) {
      return
    }
    this.el.table.toggleRowSelection(row, true)
    this.dialogData.visible = true
    this.dialogData.msg = `确认删除货品${row.goodsName} 吗？`
    this.dialogData.dialogTitle = '删除确认'
  }

  // 批量删除
  batchDelete() {
    if (this.confirmMsg()) {
      return
    }
    // this.cancelData = []
    if (this.cancelData.length > 0) {
      this.dialogData.visible = true
      this.dialogData.msg = '确定要删除吗？'
      this.dialogData.dialogTitle = '删除确认'
    } else {
      this.$message({
        message: '请选择要删除的数据',
        type: 'warning'
      })
      return false
    }
  }

  // 获取删除的数据
  handleSelectionChange(value: any) {
    this.cancelData = value
  }

  // 关闭弹层
  handleClose() {
    this.dialogData.visible = false
    this.getList(this.masterId)
  }

  handleCloseAdd() {
    this.dialogVisible = false
    this.getList(this.masterId)
  }

  // 当前页
  handleCurrentChange(page: number) {
    this.search.current = page
    this.getList(this.masterId)
  }

  // 每页条数
  handleSizeChange(page: number) {
    this.search.size = page
    this.search.current = 1
    this.getList(this.masterId)
  }

  // 返回
  handleSubmit() {
    // 进行是否有编辑状态数据的校验
    let flag = true
    this.tableData.forEach((item: any) => {
      if (item.isEdit) {
        flag = false
      }
    })
    if (flag) {
      this.$emit('handle-close')
    } else {
      this.$message.error('任务有未填写项，不能完成')
    }
  }

  //
  clearSelection() {
    this.el.table.clearSelection()
  }
}
</script>
<style lang="scss" scoped>
.goodsBox {
  margin-left: -30px;
  margin-right: -30px;
}
</style>

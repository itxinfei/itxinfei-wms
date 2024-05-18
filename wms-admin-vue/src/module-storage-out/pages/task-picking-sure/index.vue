<template>
  <div class="divWarehouse">
    <div class="box divContent">
      <!-- 表格数据 -->
      <div v-if="listData.length>0">
        <div class="tableInfo">
          <div class="infoTip">计划数量：<span>{{totalData.goodsTotal}}</span> 实拣：<span>{{totalData.pickingTotal}}</span></div>
        </div>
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
            prop="goodsCode"
            label="货品编码"
            width="160"
          />
          <el-table-column
            prop="goodsBarCode"
            label="货品条码"
          />
          <el-table-column
            prop="goodsName"
            label="货品名称"
            width="180"
          />
          <el-table-column
            prop="goodsTypeName"
            label="货品类型"
            width="150"
          />
          <el-table-column
            prop="areaName"
            label="库区"
            width="180"
          />
          <el-table-column
            prop="locationName"
            label="库位"
            width="180"
          />
          <el-table-column
            prop="outboundNum"
            label="拣货数量"
            width="100"
          />
          <el-table-column
            prop="pickingNum"
            label="实拣数量"
            width="130"
          >
            <template slot-scope="{ row }">
              <span v-if="!row.isEdit"><span v-if="row.pickingNum===null">0</span><span v-else>{{row.pickingNum}}</span></span>
              <el-input
                v-else
                v-model="row.pickingNum"
                placeholder="请输入"
                class="editInput"
              ></el-input>
              <span v-if="isDetails===undefined">
                <span
                  v-if="!row.isEdit"
                  class="imagesIcon imgEdit"
                  @click="row.isEdit = true"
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
            prop="differenceNum"
            label="差异数"
            width="160"
          >
            <template slot-scope="{ row }">
              <span>{{row.outboundNum-row.pickingNum}}</span>
            </template>
          </el-table-column>
        </el-table>
        <!-- end -->
        <!-- 分页 -->
        <base-pagination
          :total="total"
          :limit="pages.size"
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
        <p>暂无拣货单</p>
      </div>
      <div
        class="buttonBox"
        style="padding-bottom:25px;margin-left:0;margin-right:0"
        v-if="listData.length>0"
      >
        <base-button
          class="unimportanceButton"
          @click="handleReturn"
        >返回</base-button>
        <base-button
          v-if="isDetails===undefined"
          class="minorImportantButton"
          @click="handleSubmit"
        >提交</base-button>
      </div>
    </div>
  </div>
</template>

<script lang="ts">
import { Component } from 'vue-property-decorator'
import SinglePage from '@/mixin/single-page'
import { mixins } from 'vue-class-component'
// 公用组件
// 按钮
import BaseButton from '@/components/base-button/index.vue'
// 分页
import BasePagination from '@/components/base-pagination/index.vue'
// interface接口
import { ICommonReturn } from '@/utils/common-interface'
import { IPickingTableData } from '@/module-storage-out/interface/task-picking'
// api数据接口
import {
  getOutboundDetailList,
  getOutboundListTotal,
  updateOutboundList
} from '@/module-storage-out/api/out'

@Component({
  name: 'TaskListOut',
  components: {
    BaseButton,
    BasePagination
  }
})
export default class extends mixins(SinglePage) {
  private listData: IPickingTableData[] = []
  private total = 0
  private ref: any = this.$refs
  private loading = false
  private isDetails = ''
  private totalData = {}
  private pages = {
    masterId: this.$route.params.id, // id
    size: 10, // 每页显示10条
    current: 1 // 当前页
  }

  created() {
    this.getList()
    this.getTotal(this.$route.params.id)
    this.isDetails = this.$route.params.detail
  }

  // 功能
  // 获取数据
  private async getList() {
    this.loading = true
    const { data } = await getOutboundDetailList(this.pages)
    if (data) {
      this.loading = false
      this.total = parseInt(data.total, 10)
      this.listData = data.records.map((item: IPickingTableData) => {
        return { ...item, isEdit: false }
      })
    }
  }

  // 查询合计信息
  private async getTotal(id: string) {
    const { data } = await getOutboundListTotal(id)
    this.totalData = data
  }

  // 发货数量保存
  private async handleSave(row: any) {
    const params = {
      id: row.id,
      pickingNum: row.pickingNum
    }
    if (row.pickingNum || row.pickingNum === 0) {
      const data = ((await updateOutboundList(
        params
      )) as unknown) as ICommonReturn
      if (data.code === 0) {
        this.getTotal(this.$route.params.id)
        this.$message.success('操作成功')
        this.$set(row, 'isEdit', false)
      } else {
        this.$message.error(data.msg)
      }
    } else {
      this.$message.error('请输入实盘数量')
    }
  }

  // ui
  handleEdit(row: any) {
    this.$set(row, 'isEdit', true)
  }

  // 当前页
  private handleCurrentChange(page: number) {
    this.pages.current = page
    this.getList()
  }

  // 每页条数
  private handleSizeChange(page: number) {
    this.pages.size = page
    this.pages.current = 1
    this.getList()
  }

  // 返回
  handleReturn() {
    this.closeWindow()
  }

  // 返回
  handleSubmit() {
    // 进行是否有编辑状态数据的校验
    let flag = true
    this.listData.forEach((item: any) => {
      if (item.isEdit) {
        flag = false
      }
    })
    if (flag) {
      this.closeWindow()
    } else {
      this.$message.error('任务有未填写项，不能完成')
    }
  }
}
</script>

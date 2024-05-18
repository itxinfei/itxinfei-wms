<template>
  <el-dialog
    title="添加发货货品"
    :visible.sync="visible"
    :before-close="handleClose"
  >
    <!-- 搜索 -->
    <div class="divWarehouse">
      <div class="divDialogHead">
        <div class="serchForm">
          <el-form
            ref="ruleForm"
            :inline="true"
            :model="search"
          >
            <el-row :gutter="30">
              <el-col :span="8">
                <el-form-item
                  label="货品"
                  prop="goods"
                >
                  <el-input
                    v-model="search.goods"
                    placeholder="请输入名称/编码/条码"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item
                  label="货主"
                  prop="owner"
                >
                  <el-input
                    v-model="search.owner"
                    placeholder="请输入名称/编码"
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
    </div>
    <!-- end -->
    <div class="">
      <!-- 表格数据 -->
      <div v-if="listData.length>0">
        <div
          class="infoTip"
          v-if="stockIds.length>0"
        >当前已选 <span>{{stockIds.length}} 个</span> 货品</div>
        <el-table
          ref="table"
          :data="listData"
          border
          style="width: 100%"
          v-loading="loading"
          @selection-change="handleSelectionChange"
        >
          <el-table-column
            type="selection"
            width="65"
            :selectable="selectEnable"
          />
          <el-table-column
            type="index"
            label="序号"
            width="68"
          />
          <el-table-column
            prop="warehouseName"
            label="仓库名称"
            width="120"
          />
          <el-table-column
            prop="areaName"
            label="库区名称"
            width="120"
          />
          <el-table-column
            prop="locationCode"
            label="库位编码"
            width="120"
          />
          <el-table-column
            prop="locationName"
            label="库位名称"
            width="120"
          />
          <el-table-column
            prop="goodsCode"
            label="货品编码"
            width="120"
          />
          <el-table-column
            prop="goodsName"
            label="货品名称"
            width="120"
          />
          <el-table-column
            prop="goodsTypeName"
            label="货品类型"
            width="120"
          />
          <el-table-column
            prop="goodsUnit"
            label="货品单位"
            width="120"
          />
          <el-table-column
            prop="free"
            label="可用库存"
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
        class="emptyTip"
        v-else
      >
        <span class="imgIcon"></span>
        <p>暂无货品</p>
      </div>
    </div>
    <div
      class="buttonBox"
      v-if="listData.length>0"
    >
      <base-button
        class="unimportanceButton btnCancle"
        @click="handleClose"
      >取 消</base-button>
      <base-button
        class="minorImportantButton btnSearch"
        type="primary"
        @click="handleSubmit"
      >确认添加</base-button>
    </div>
  </el-dialog>
</template>
<script lang="ts">
import { Component, Prop, Vue, Watch } from 'vue-property-decorator'
// 公用组件
// 按钮
import BaseButton from '@/components/base-button/index.vue'
// 分页
import BasePagination from '@/components/base-pagination/index.vue'
// interface接口
import { ICommonReturn } from '@/utils/common-interface'
import { IGoodsTableData } from '@/module-storage-out/interface/out'
// api数据接口
import {
  getGoodsDetailList,
  addOutboundList,
  getAllOutboundList
} from '@/module-storage-out/api/out'
@Component({
  name: 'ListOut',
  components: {
    BaseButton,
    BasePagination
  }
})
export default class extends Vue {
  @Prop() private visible!: boolean
  @Prop() private masterId!: any
  @Prop() private formData!:any
  private listData: IGoodsTableData[] = []
  private total = 0
  private ref: any = this.$refs
  private loading = false
  private stockIds = []
  private selectedIds = [] as any
  private search = {
    id: '', // id
    goods: '', // 货品名称/名称/条码
    owner: '', // 货主名称/编码
    size: 10, // 每页显示10条
    current: 1 // 当前页
  }

  @Watch('masterId', { immediate: true })
  private getIdChange() {
    this.getAllList()
  }

  created() {
    this.getList()
  }

  // 功能
  // 获取数据
  private async getList() {
    this.loading = true
    const params = {
      ...this.search,
      areaId: this.formData.areaId,
      ownerId: this.formData.ownerId
    }
    const { data } = await getGoodsDetailList(params)
    if (data) {
      this.loading = false
      this.listData = data.records
      this.total = parseInt(data.total, 10)
    }
  }

  // 获取出库清单关联的库位id集合
  private async getAllList() {
    const { data } = await getAllOutboundList({ masterId: this.masterId })
    this.selectedIds = data
  }

  // 确定添加货品
  private async handleSubmit() {
    const params = {
      masterId: this.masterId,
      stockIds: this.stockIds
    }
    const data = ((await addOutboundList(params)) as unknown) as ICommonReturn
    if (data.code === 0) {
      this.$emit('handleclose')
      this.getAllList()
      this.$message.success('添加成功')
      this.getList()
    } else {
      this.$message.error(data.msg)
    }
  }

  // ui
  // 获取取消的数据
  handleSelectionChange(value: any) {
    const ids = [] as any
    value.forEach((item: any) => {
      ids.push(item.id)
    })
    this.stockIds = ids
  }

  // 搜索
  private handleSearch() {
    this.getList()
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

  // 表单取消
  private handleClose() {
    if (this.ref.table !== undefined) {
      this.ref.table.clearSelection()
    }
    this.$emit('handleclose')
  }

  // 筛选已选货品
  private selectEnable(row: any) {
    let flag = true
    this.selectedIds.forEach((item: any) => {
      if (item === row.id) {
        flag = false
      }
    })
    return flag
  }
}
</script>

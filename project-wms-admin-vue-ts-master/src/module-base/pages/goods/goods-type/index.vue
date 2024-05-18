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
                label="类型编号"
                prop="like_code"
              >
                <el-input
                  v-model="search.like_code"
                  placeholder="请输入"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item
                label="类型名称"
                prop="like_name"
              >
                <el-input
                  v-model="search.like_name"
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
        >新增货品类型</base-button>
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
            label="货品类型编号"
          />
          <el-table-column
            prop="name"
            label="货品类型名称"
          />
          <el-table-column
            prop="updateTime"
            label="更新时间"
          />
          <el-table-column label="操作">
            <template slot-scope="{ row }">
              <base-button
                class="fontOperateButton"
                @click="handleEdit(row.id)"
              >编辑</base-button>
              <base-button
                class="fontOperateButton"
                @click="handleDelect(row)"
              >删除</base-button>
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
        <p>暂无货品类型</p>
      </div>
      <!-- 删除 -->
      <dialog-base
        :visible="dialogData.visible"
        :dialogData="dialogData"
        @handlesubmit="handleSubmit"
        @handleclose="handleClose"
      ></dialog-base>
      <!-- end -->
      <!-- 添加 -->
      <dialog-add
        :dialogData="dialogData"
        :formData="formData"
        @handleclose="handleCloseAdd"
      ></dialog-add>
      <!-- end -->
    </div>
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
import DialogBase from '../components/dialog.vue'
// 本模块组件
import DialogAdd from '../components/add.vue'
// interface接口
import { ICommonReturn } from '@/utils/common-interface'
import { GoodsTabaleData } from '@/module-base/interface/goods'
import { mixins } from 'vue-class-component'
import SinglePage from '@/mixin/single-page'
// api数据接口
import {
  getGoodsType,
  deleteGoodsType,
  getGoodsListTypeDetails
} from '@/module-base/api/goods'
@Component({
  name: 'GoodsTypeList',
  components: {
    BaseButton,
    BasePagination,
    DialogBase,
    DialogAdd
  }
})
export default class extends mixins(SinglePage) {
  private listData: GoodsTabaleData[] = [] // 数据列表
  private total = 0
  private ref: any = this.$refs
  private loading = false
  private delectData = []
  private deleData = {}
  private search = {
    id: '', // id
    like_code: '', // 编号
    like_name: '', // 货品名称
    size: 10, // 每页显示10条
    current: 1 // 当前页
  }

  private dialogData = {
    id: '',
    msg: '',
    dialogTitle: '',
    visible: false,
    addVisible: false
  }

  private formData = {
    code: '',
    name: ''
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
    this.loading = true
    const params = {
      ...this.search,
      descs: 'createTime'
    }
    const { data } = await getGoodsType(params)
    this.loading = false
    this.listData = data.records
    this.total = parseInt(data.total, 10)
  }

  private async getData(id: string) {
    const { data } = await getGoodsListTypeDetails(id)
    this.formData = data
  }

  // 删除数据
  // TODO可以删除，货品有库存不能删除
  handleDelect(val: any) {
    if (this.confirmMsg()) {
      return
    }
    this.dialogData.visible = true
    this.dialogData.msg = `确定要删除货品类型：${val.name} 吗？`
    this.dialogData.id = val.id
    this.dialogData.dialogTitle = '确认删除'
  }

  // 确定删除
  private async handleSubmit() {
    const ids = [this.dialogData.id]
    const data = ((await deleteGoodsType({
      ids: ids
    })) as unknown) as ICommonReturn
    if (data.code === 0) {
      this.dialogData.visible = false
      this.$message.success('删除成功')
      this.getList()
    } else {
      this.$message.error(data.msg)
    }
  }

  // ui
  // 添加货品类型
  private handleAdd() {
    this.dialogData.addVisible = true
    this.dialogData.dialogTitle = '添加'
  }

  // 编辑货品类型
  private handleEdit(id: string) {
    this.dialogData.addVisible = true
    this.dialogData.id = id
    this.getData(id)
    this.dialogData.dialogTitle = '修改'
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

  private handleCloseAdd() {
    this.dialogData.addVisible = false
    this.getList()
  }
}
</script>

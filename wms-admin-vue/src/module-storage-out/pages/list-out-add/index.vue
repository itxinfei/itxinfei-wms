<template>
  <div class="divCheckListAdd box contenBox">
    <div class="divSteps">
      <el-steps
        :active="activeStep"
        finish-status="success"
      >
        <el-step title="填写出库单基础信息"></el-step>
        <el-step title="填写承运商信息"></el-step>
        <el-step title="填写货品明细信息"></el-step>
      </el-steps>
    </div>
    <!-- 基础信息 -->
    <basic-information
      v-if="activeStep === 0"
      ref="baseInfo"
      :formData="formData"
      :ownerData="ownerData"
      :masterId="masterId"
      @get-owner-data="getOwnerData"
      @getfrom="getFromData"
      @get-active="getActive"
    ></basic-information>
    <!-- end -->
    <!-- 承运商信息 -->
    <component-carrier
      v-if="activeStep === 1"
      ref="carrier"
      :formData="formData"
      @getfrom="getFromData"
      @get-active="getActive"
    ></component-carrier>
    <!-- end -->
    <!-- 货品明细信息 -->
    <component-list
      v-if="activeStep === 2"
      ref="lists"
      :ownerId="formData.ownerId"
      :formData="formData"
      :masterId="masterId"
      @handle-close="handleClose"
    ></component-list>
    <!-- end -->
    <div class="buttonBox">
      <base-button
        v-if="activeStep === 0"
        class="unimportanceButton"
        @click="handleClose"
      >返回</base-button>
      <base-button
        v-if="activeStep === 1||activeStep === 2"
        class="unimportanceButton"
        @click="handlePrevStep"
      >上一步</base-button>
      <base-button
        v-if="activeStep === 0||activeStep === 1"
        class="minorImportantButton"
        @click="handleNextStep"
      >下一步</base-button>
      <base-button
        v-if="activeStep === 2"
        class="minorImportantButton"
        @click="handleSubmit"
      >提交</base-button>
    </div>
  </div>
</template>

<script lang="ts">
import { Component } from 'vue-property-decorator'
import { mixins } from 'vue-class-component'
import { generateWarehouseCode } from '@/api/common-api'
// 关闭窗口
import SinglePage from '@/mixin/single-page'
// 公用组件
// 按钮
import BaseButton from '@/components/base-button/index.vue'
// 本模块组件
import ComponentList from './components/detailList.vue'
import ComponentCarrier from './components/carrier.vue'
import basicInformation from './components/basicInformation.vue'
// interface接口
import { ICommonReturn } from '@/utils/common-interface'
import { Owner } from '@/module-storage-out/interface/out'
// api数据接口
import {
  addOutbound,
  updateOutbound,
  getListDetails,
  deletegoodIdMasterId
} from '@/module-storage-out/api/out'
import { getAllOwner } from '@/module-business/api/owner'

@Component({
  name: 'outListAdd',
  components: {
    BaseButton,
    ComponentList,
    ComponentCarrier,
    basicInformation
  }
})
export default class extends mixins(SinglePage) {
  private formData = {
    id: '',
    code: '',
    warehouseId: '',
    areaId: '',
    ownerId: '',
    type: '',
    remark: '',
    billCode: '',
    carrierId: '',
    planOutTime: '',
    driverName: '',
    driverPhone: '',
    license: '',
    receiverName: '',
    status: 1
  }

  private ref: any = this.$refs
  private texNum = 0
  private activeStep = 0 // 2表示流程结束
  private loading = false
  private masterId = ''
  private ownerData: Owner[] = []
  private map: Map<string, string> = new Map()
  created() {
    this.initData()
  }

  // 功能
  // private async initData() {
  //   this.formData.id = this.$route.params.id
  //   this.getListDetails()
  //   // 获取出库单号
  //   const { data } = await generateWarehouseCode('CKD')
  //   if (this.formData.code === '') {
  //     this.formData.code = data
  //   }
  // }
  private async initData() {
    const id = (this.formData.id = this.$route.params.id)
    if (id === 'null') {
      // 新增
      Promise.all([
        getAllOwner({ params: '' }),
        generateWarehouseCode('HP')
      ]).then(res => {
        this.ownerData = res[0].data
        this.formData.code = res[1].data
      })
    } else {
      // 编辑
      Promise.all([getAllOwner({ params: '' }), getListDetails(id)]).then(
        res => {
          this.ownerData = res[0].data
          const data = res[1].data
          const ownerName = this.ownerData.filter(
            (item: any) => item.id === data.ownerId
          )[0].name
          this.formData = {
            ...data,
            ownerName
          }
        }
      )
    }
  }

  // 获取详情
  private async getListDetails() {
    const id = this.formData.id
    if (id !== 'null') {
      this.masterId = id
      const { data } = await getListDetails(id)
      this.formData = data
    }
  }

  // getWarehouseId() {
  //   this.warehouseId = this.formData.warehouseId
  // }

  private btnReturnClick() {
    this.$router.go(-1)
  }

  // 上一步
  private handlePrevStep() {
    if (this.activeStep-- > 2) {
      this.activeStep = 0
    }
  }

  // 获取子组件信息并且合并数据
  getFromData(val: any) {
    this.formData = Object.assign(this.formData, val)
  }

  // 获取当前步骤
  getActive(val: any) {
    this.activeStep = val
  }

  private async deleteList() {
    await deletegoodIdMasterId({ masterId: this.masterId })
  }

  private async handleNextStep() {
    if (this.activeStep === 0) {
      this.ref.baseInfo.handleSave()
      // this.activeStep = 1
    } else if (this.activeStep === 1) {
      this.ref.carrier.handleSave()
      let data: ICommonReturn
      if (this.formData.id === 'null' || this.formData.id === '') {
        // 新增操作
        data = ((await addOutbound(this.formData)) as unknown) as ICommonReturn
      } else {
        data = ((await updateOutbound(
          this.formData
        )) as unknown) as ICommonReturn
      }
      // this.activeStep = 2
      this.masterId = this.formData.id = (data.data as any).id
      this.map.set(this.formData.ownerId, this.formData.ownerId)
      if (data.code === 0) {
        this.$message({
          showClose: true,
          message: '恭喜你，提交成功！',
          type: 'success'
        })
      } else {
        this.$message({
          showClose: true,
          message: data.msg,
          type: 'error'
        })
      }
    }
  }

  //   获取货主数据
  private async getOwnerData(id: string) {
    const { data } = await getAllOwner({ areaId: id })
    this.ownerData = data
    this.map.set(this.formData.ownerId, this.formData.ownerId)
  }

  handleClose() {
    this.closeWindow()
  }

  private handleSubmit() {
    this.ref.lists.handleSubmit()
  }
}
</script>

<style lang="scss" scoped>
.divCheckListAdd {
  .divSteps {
    width: 600px;
    margin: 0 auto;
    height: 100px;
    margin-top: 56px;
  }
}
</style>

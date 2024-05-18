<template>
  <div class="divForm">
    <el-form
      :model="formData"
      :rules="rules"
      ref="ruleForm"
      class="demo-ruleForm"
      v-loading="loading"
    >
      <el-row :gutter="30">
        <el-col :span="8">
          <el-form-item
            label="出库单号"
            prop="code"
          >
            <el-input
              v-model="formData.code"
              autocomplete="off"
              disabled="disabled"
              placeholder="请输入"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item
            label="仓库名称"
            prop="warehouseId"
          >
            <el-select
              v-model="formData.warehouseId"
              clearable
              placeholder="请选择"
              style="width:100%"
              @change="handleWarehouse"
            >
              <el-option
                v-for="item in warehouseData"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item
            label="库区名称"
            prop="areaId"
          >
            <el-select
              v-model="formData.areaId"
              clearable
              placeholder="请选择"
              style="width:100%"
              @change="handleArrea"
            >
              <el-option
                v-for="item in areaData"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="30">
        <!-- <el-col :span="8">
          <el-form-item
            label="货主编号"
            prop="ownerId"
          >
            <el-select
              v-model="formData.ownerId"
              clearable
              placeholder="请选择"
              style="width:100%"
            >
              <el-option
                v-for="item in ownerData"
                :key="item.id"
                :label="item.code"
                :value="item.id"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col> -->
        <el-col :span="8">
          <el-form-item
            label="货主"
            prop="ownerName"
          >
            <!-- <el-select
              v-model="formData.ownerId"
              clearable
              placeholder="请选择"
              style="width:100%"
            >
              <el-option
                v-for="item in ownerData"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              ></el-option>
            </el-select> -->
            <el-autocomplete
              v-model="formData.ownerName"
              :fetch-suggestions="querySearchOwner"
              placeholder="请输入货主名称/编码"
              suffix-icon="el-icon-search"
              :trigger-on-focus="false"
              clearable
              @select="handleSelect"
              @change="hancleChange"
            ></el-autocomplete>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item
            label="出库类型"
            prop="type"
          >
            <el-select
              v-model="formData.type"
              clearable
              placeholder="请选择"
              style="width:100%"
            >
              <el-option
                v-for="item in typeData"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="备注">
            <el-input
              v-model="formData.remark"
              placeholder="请输入"
              maxlength="50"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <!-- <el-row :gutter="30">

      </el-row> -->
    </el-form>
  </div>
</template>

<script lang="ts">
import { Component, Vue, Prop, Watch } from 'vue-property-decorator'
import { ElForm } from 'element-ui/types/form'
// 公用组件
// 按钮
import BaseButton from '@/components/base-button/index.vue'
// interface接口
import { ICommonSelectOptionsString } from '@/utils/common-interface'
// api数据接口
import { Owner } from '@/module-storage-out/interface/out'
import { getAllWarehouse } from '@/module-base/api/warehouse'
import { getAllAreaList } from '@/module-base/api/area'

// 基本数据
import { loutTypeOptions } from '@/utils/common-select-data'
@Component({
  name: 'basiInformation',
  components: {
    BaseButton
  }
})
export default class extends Vue {
  @Prop() private formData!: any
  @Prop() private ownerData!: any
  private loading = false

  private warehouseData: ICommonSelectOptionsString[] = []
  private areaData: ICommonSelectOptionsString[] = []
  private typeData: ICommonSelectOptionsString[] = []
  private timeID?: number = undefined
  private rules = {
    code: [{ required: true, message: '请选择仓库原因', trigger: 'blur' }],
    warehouseId: [
      { required: true, message: '请选择仓库原因', trigger: 'change' }
    ],
    areaId: [{ required: true, message: '请选择库区原因', trigger: 'change' }],
    ownerName: [
      { required: true, message: '请选择货主原因', trigger: 'change' }
    ],
    type: [{ required: true, message: '请选择类型原因', trigger: 'change' }]
  }

  created() {
    this.initData()
  }

  @Watch('formData')
  private getwarehouseId(value: any) {
    if (value.warehouseId !== '') {
      this.getAreaData(value.warehouseId)
    }
    // if (value.areaId !== '') {
    //   this.getOwnerData(value.areaId)
    // }
  }

  initData() {
    this.typeData = loutTypeOptions
    this.getWarehouseData()
    if (this.formData.warehouseId !== '') {
      this.getAreaData(this.formData.warehouseId)
    }
    // if (this.formData.areaId !== '') {
    //   this.getOwnerData(this.formData.areaId)
    // }
  }

  //   获取仓库数据
  private async getWarehouseData() {
    const { data } = await getAllWarehouse({ status: 1 })
    this.warehouseData = data
  }

  //   获取库区数据
  private async getAreaData(id: string) {
    const { data } = await getAllAreaList({ warehouseId: id })
    this.areaData = data
  }

  //   获取货主数据
  private async getOwnerData(id: string) {
    // const { data } = await getAllOwner({ areaId: id })
    // this.ownerData = data
    // this.map.set(this.formData.ownerId, this.formData.ownerId)
    this.$emit('get-owner-data', id)
  }

  //   通过仓库id获取库区数据
  private handleWarehouse(id: string) {
    this.getAreaData(id)
  }

  // 通过库区id获取库货主
  handleArrea(id: string) {
    this.getOwnerData(id)
  }

  // 获取货主类型id
  handleSelect(item: any) {
    this.formData.ownerId = item.id
  }

  private hancleChange(newValue: string) {
    if (!newValue) {
      this.formData.ownerId = ''
    }
    if (!this.formData.ownerId) {
      this.formData.ownerName = ''
    }
  }

  // 货主
  querySearchOwner(queryString: any, cb: any) {
    var restaurants = this.ownerData
    var results = queryString
      ? restaurants.filter(this.createStateFilter(queryString))
      : restaurants
    clearTimeout(this.timeID)
    this.timeID = window.setTimeout(() => {
      cb(
        results.map((item: Owner) => {
          return {
            value: item.name,
            id: item.id
          }
        })
      )
    }, 1000 * Math.random())
  }

  createStateFilter(queryString: any) {
    return (state: Owner) => {
      return (
        (state.name as any).toLowerCase().indexOf(queryString.toLowerCase()) >
        -1
      )
    }
  }

  handleSave() {
    (this.$refs.ruleForm as ElForm).validate((valid: boolean) => {
      if (valid) {
        this.$emit('getfrom', this.formData)
        this.$emit('get-active', 1)
      } else {
        return false
      }
    })
  }
}
</script>
<style lang="scss" scoped>
</style>

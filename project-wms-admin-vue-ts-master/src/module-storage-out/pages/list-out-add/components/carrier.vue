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
        <el-col :span="6">
          <el-form-item
            label="运单单号"
            prop="billCode"
          >
            <el-input
              v-model="formData.billCode"
              maxlength="50"
              placeholder="请输入"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item
            label="承运商"
            prop="carrierId"
          >
            <el-select
              v-model="formData.carrierId"
              clearable
              placeholder="请选择"
              style="width:100%"
            >
              <el-option
                v-for="item in operatorData"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item
            label="计划出库时间"
            prop="planOutTime"
          >
            <el-date-picker
              v-model="formData.planOutTime"
              type="date"
              value-format="yyyy-MM-dd HH:mm:ss"
              prefix-icon="el-icon-date"
              clearable
              style="width:100%"
              :picker-options="pickerOptions"
              placeholder="选择日期时间"
            >
            </el-date-picker>
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item
            label="司机姓名"
            prop="driverName"
          >
            <el-input
              v-model="formData.driverName"
              maxlength="10"
              placeholder="请输入"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="30">
        <el-col :span="6">
          <el-form-item
            label="司机电话"
            prop="driverPhone"
          >
            <el-input
              v-model="formData.driverPhone"
              maxlength="50"
              placeholder="请输入"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item
            label="车牌号"
            prop="license"
          >
            <el-input
              v-model="formData.license"
              maxlength="10"
              placeholder="请输入"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item
            label="收货人名称"
            prop="receiverName"
          >
            <el-input
              v-model="formData.receiverName"
              maxlength="10"
              placeholder="请输入"
            />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
  </div>
</template>

<script lang="ts">
import { Component, Vue, Prop } from 'vue-property-decorator'
import { ElForm } from 'element-ui/types/form'
import { validatePhone } from '@/utils/validate'
// 公用组件
// 按钮
import BaseButton from '@/components/base-button/index.vue'
// interface接口
import { ICommonSelectOptionsString } from '@/utils/common-interface'
// api数据接口
import { getAllOperator } from '@/module-business/api/operator'
@Component({
  name: 'ComponentCheckList',
  components: {
    BaseButton
  }
})
export default class extends Vue {
  @Prop() private formData!: any
  private loading = false
  private pickerOptions = {
    disabledDate(time:Date) {
      return time.getTime() < Date.now()
    }
  }

  private operatorData: ICommonSelectOptionsString[] = []
  private rules = {
    billCode: [{ required: true, message: '请输入运单单号', trigger: 'blur' }],
    carrierId: [{ required: true, message: '请选择运营商', trigger: 'change' }],
    planOutTime: [{ required: true, message: '请选择时间', trigger: 'blur' }],
    driverName: [
      { required: true, message: '请输入司机姓名', trigger: 'blur' }
    ],
    driverPhone: [
      { required: true, validator: validatePhone, trigger: 'blur' }
    ],
    license: [{ required: true, message: '请输入车牌号', trigger: 'blur' }],
    receiverName: [
      { required: true, message: '请输入收货人姓名', trigger: 'blur' }
    ]
  }

  created() {
    this.initData()
  }

  private async initData() {
    const { data } = await getAllOperator({})
    this.operatorData = data
  }

  handleSave() {
    (this.$refs.ruleForm as ElForm).validate((valid: boolean) => {
      if (valid) {
        this.$emit('getfrom', this.formData)
        this.$emit('get-active', 2)
      } else {
        return false
      }
    })
  }
}
</script>
<style lang="scss" scoped>
</style>

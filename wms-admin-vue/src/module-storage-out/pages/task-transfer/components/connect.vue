<template>
  <el-dialog
    :title="dialogData.dialogTitle"
    :visible.sync="dialogData.iSvisible"
    width="30%"
    :before-close="handleClose"
  >
    <p :class="dialogData.classTip">{{dialogData.msg}}</p>
    <div v-if="dialogData.listData.length>0">
      <p
        style="padding-top:10px"
        v-for="(item,index) in dialogData.listData"
        :key="index"
      >{{item}}</p>
    </div>
    <span
      v-if="dialogData.listData.length>0"
      slot="footer"
      class="dialog-footer"
    >
      <base-button
        class="unimportanceButton btnCancle"
        @click="handleClose"
      >取 消</base-button>
      <base-button
        class="minorImportantButton"
        type="primary"
        @click="handleClose"
      >确 定</base-button>
    </span>
    <!-- <div v-else> -->
    <span
      v-else
      slot="footer"
      class="dialog-footer"
    >
      <base-button
        class="unimportanceButton btnCancle"
        @click="handleClose"
      >取 消</base-button>
      <base-button
        class="minorImportantButton"
        type="primary"
        @click="handleSubmit"
      >确 定</base-button>
    </span>
    <!-- </div> -->
  </el-dialog>
</template>
<script lang="ts">
import { Component, Vue, Prop } from 'vue-property-decorator'
// 公用组件
// 按钮
import BaseButton from '@/components/base-button/index.vue'
@Component({
  name: 'Dialog',
  components: {
    BaseButton
  }
})
export default class extends Vue {
  @Prop() private dialogData!: any

  handleSubmit() {
    this.$emit('handlesubmit')
  }

  // 表单取消
  private handleClose() {
    this.$emit('handleclose')
  }
}
</script>
<style lang="scss">
</style>

<template>
  <div class="header-select">
    <el-popover placement="bottom" width="140" trigger="click">
      <el-checkbox-group v-model="value" @change="handleCheckedCitiesChange">
      <el-checkbox v-for="opt in options" :label="opt.value" :key="opt.value" :value="opt.value">{{opt.label}}</el-checkbox>
    </el-checkbox-group>
      <div slot="reference">
        <i class="el-icon-arrow-down"></i>
      </div>
      <el-button type='text' @click="getValueFn" :disabled="value.length === 0">筛选</el-button>
      <el-button class="reset" type='text' @click="resetFn">重置</el-button>
    </el-popover>
  </div>

</template>

<script lang="ts">
import { Component, Vue, Prop } from 'vue-property-decorator'

@Component
export default class CheckBoxTableHeader extends Vue {
  private value = []

  @Prop([String]) type !: string
  @Prop([String]) defaultValue !: string
  @Prop({ type: Array, default: () => [] }) options !: Function
  @Prop({ type: Object, default: () => ({ label: 'label', value: 'value' }) }) defaultProps !: object

  handleCheckedCitiesChange() {
    // TODO
    this.$emit('selectchange', this.value)
    this.value = []
  }

  getValueFn() {
    // TODO
    // eslint-disable-next-line vue/custom-event-name-casing
    // this.$emit('selectChange', this.value)
  }

  resetFn() {
    this.$emit('selectchange')
  }
}

</script>

<style lang="scss" scoped>
</style>

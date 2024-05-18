<template>
  <div class="tasks-item">
    <div class="icon" v-bind:style="{ background: primaryColor }">
      <i :class="['change', 'iconfont', icon]" />
    </div>
    <div class="title">{{ title }}</div>
  </div>
</template>

<script lang="ts">
import { Component, Prop, Vue } from 'vue-property-decorator'

@Component({
  name: 'backlogItem'
})
export default class extends Vue {
  @Prop({ default: '' }) private icon!: string
  @Prop({ default: '#0076FF' }) private primaryColor!: string
  @Prop({ default: '' }) private title!: string
}
</script>

<style lang="scss" scoped>
@import 'index';
</style>

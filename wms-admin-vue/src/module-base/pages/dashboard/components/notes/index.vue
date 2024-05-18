<template>
  <div class="notes">
    <div class="subject">通知/公告</div>

    <!-- 数据行 -->
    <div class="item">
      <div class="hr"></div>
      <div class="title">紧急盘点通知</div>
      <div class="time">2020.12.30 18:23:14</div>
    </div>

    <!-- 数据行 -->
    <div class="item">
      <div class="hr"></div>
      <div class="title">运维服务更新通知</div>
      <div class="time">2021.01.25 18:23:14</div>
    </div>

    <!-- 数据行 -->
    <div class="item">
      <div class="hr"></div>
      <div class="title">客户入库变更通知</div>
      <div class="time">2021.01.26 18:23:14</div>
    </div>

    <!-- 数据行 -->
    <div class="item">
      <div class="hr"></div>
      <div class="title">五一放假通知</div>
      <div class="time">2021.02.15 18:23:14</div>
    </div>

    <!-- 数据行 -->
    <div class="item">
      <div class="hr"></div>
      <div class="title">品达物流系统对接通知</div>
      <div class="time">2021.3.25 18:23:14</div>
    </div>
  </div>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator'

@Component({
  name: 'Notes'
})
export default class extends Vue {}
</script>

<style lang="scss" scoped>
@import 'index';
</style>

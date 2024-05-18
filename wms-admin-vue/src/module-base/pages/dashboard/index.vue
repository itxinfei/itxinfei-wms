<template>
  <div class="dashboard">
    <!-- Banner 待办信息 通知公告 -->
    <div class="divStatic">
      <div class="divLeft">
        <banner />
        <backlog />
      </div>
      <div class="divRight">
        <notes />
      </div>
    </div>

    <!-- 任务导航 -->
    <tasks />

    <!-- 入库 出库 -->
    <inout-charts />

    <!-- 库存、库区 -->
    <div class="libs">
      <use-charts />
      <libs-charts />
    </div>
  </div>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator'
import Banner from './components/banner/index.vue'
import Notes from './components/notes/index.vue'
import Backlog from './components/backlog/index.vue'
import Tasks from './components/tasks/index.vue'
import InoutCharts from './components/inout-charts/index.vue'
import UseCharts from './components/use-charts/index.vue'
import LibsCharts from './components/libs-charts/index.vue'

@Component({
  name: 'Dashboard',
  components: {
    Banner,
    Notes,
    Backlog,
    Tasks,
    InoutCharts,
    UseCharts,
    LibsCharts
  }
})
export default class extends Vue {}
</script>

<style lang="scss" scoped>
@import 'index';
</style>

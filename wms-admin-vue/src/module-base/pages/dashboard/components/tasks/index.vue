<template>
  <div class="tasks">
    <div class="subject">任务导航</div>

    <div class="item-list">
      <el-row :gutter="30">
        <el-col :span="5">
          <router-link :to="{name: 'ManageStorageInTaskReceive'}">
            <item icon="icon_db_shouhuo2x" title="收货任务" primaryColor="#0076FF" />
          </router-link>
        </el-col>
        <el-col :span="5">
          <router-link :to="{name: 'ManageStorageInTaskAdd'}">
            <item icon="icon_db_shangjia2x" title="上架任务" primaryColor="#52D4F3" />
          </router-link>
        </el-col>
        <el-col :span="5">
          <router-link :to="{name: 'CheckTask'}">
            <item icon="icon_db_renwu2x" title="盘点任务" primaryColor="#FF7100" />
          </router-link>
        </el-col>
        <el-col :span="5">
          <router-link :to="{name: 'ManageStorageOutTaskPicking'}">
          <item icon="icon_db_lianhuo2x" title="拣货任务" primaryColor="#FF609E" />
          </router-link>
        </el-col>
        <el-col :span="5">
          <router-link :to="{name: 'ManageStorageOutTaskTransfer'}">
            <item icon="icon_db_jiaojie2x" title="交接任务" primaryColor="#FFB200" />
          </router-link>
          </el-col>
      </el-row>
    </div>
  </div>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator'
import Item from './item/index.vue'

@Component({
  name: 'Notes',
  components: {
    Item
  }
})
export default class extends Vue {}
</script>

<style lang="scss" scoped>
@import 'index';
</style>

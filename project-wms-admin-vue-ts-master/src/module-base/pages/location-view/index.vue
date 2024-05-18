<template>
  <div class="divLocationView" v-loading="loading">
    <component-condition></component-condition>
    <div class="divDivision"></div>
    <component-view :areaId="areaId"></component-view>
  </div>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator'
import ComponentCondition from './components/component-condition.vue'
import ComponentView from './components/component-view.vue'

@Component({
  name: 'LocationView',
  components: {
    ComponentCondition, ComponentView
  }
})

export default class extends Vue {
  private areaId ?: string = ''

  private loading = true
}
</script>
<style lang="scss">
@import './index.scss';
</style>

<template>
  <div v-loading="true" class="redirect" />
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

defineOptions({ name: 'Redirect' })

const route = useRoute()
const router = useRouter()

onMounted(() => {
  const path = (route.params.path as string) || '/'
  const query = route.query
  router.replace({ path: `/${path}`, query })
})
</script>

<style scoped>
.redirect {
  height: 100%;
}
</style>

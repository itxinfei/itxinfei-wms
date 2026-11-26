<script setup lang="ts">
import { onLaunch } from '@dcloudio/uni-app'
import { flushQueue } from '@/utils/queue'
import { token } from '@/utils/request'
import { installScanKey } from '@/utils/scanKey'

onLaunch(() => {
  installScanKey()
  uni.onNetworkStatusChange(res => {
    if (res.isConnected && token()) {
      flushQueue().then(r => {
        if (r.ok || r.fail || r.conflict) {
          uni.showToast({ title: `待上传队列：成功 ${r.ok}，失败 ${r.fail}，冲突 ${r.conflict}`, icon: 'none', duration: 3000 })
        }
      }).catch(() => {})
    }
  })
})
</script>

<style>
page {
  background: #f3f6fa;
  color: #1f2937;
  font-size: 16px;
}
</style>

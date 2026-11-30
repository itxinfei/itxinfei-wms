<template>
  <el-dialog
    v-model="visible"
    title="打印条码"
    width="520px"
    destroy-on-close
    class="barcode-dialog"
  >
    <div class="preview-box">
      <div :class="['preview-label', `size-${form.size}`]">
        <div class="preview-head">{{ item?.title || '条码标签' }}</div>
        <div v-if="item?.subtitle" class="preview-sub">{{ item.subtitle }}</div>
        <div v-if="item?.meta?.length" class="preview-meta">
          <span v-for="line in item.meta" :key="line">{{ line }}</span>
        </div>
        <div class="preview-code" v-html="previewSvg" />
      </div>
    </div>
    <div v-if="previewError" class="preview-error">{{ previewError }}</div>

    <el-form label-width="84px" class="barcode-form">
      <el-form-item label="标签尺寸">
        <el-select v-model="form.size" @change="generatePreview">
          <el-option
            v-for="(size, key) in BARCODE_LABEL_SIZES"
            :key="key"
            :label="size.label"
            :value="key"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="打印份数">
        <el-input-number v-model="form.copies" :min="1" :max="50" :controls="false" class="w-full" />
      </el-form-item>
      <el-form-item label="条码内容">
        <el-input v-model="form.barcode" maxlength="80" @input="generatePreview" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="print">打印</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  BARCODE_LABEL_SIZES,
  buildBarcodeSvg,
  printBarcodeLabels,
  type BarcodeLabelItem,
  type BarcodeLabelSize
} from '@/utils/print-barcode'

defineOptions({ name: 'BarcodeLabelDialog' })

const visible = ref(false)
const item = ref<BarcodeLabelItem | null>(null)
const previewSvg = ref('')
const previewError = ref('')
const form = reactive<{ size: BarcodeLabelSize; copies: number; barcode: string }>({
  size: '60x40',
  copies: 1,
  barcode: ''
})

function generatePreview() {
  previewError.value = ''
  try {
    previewSvg.value = buildBarcodeSvg(form.barcode || item.value?.code || '').svg
  } catch (error: any) {
    previewSvg.value = ''
    previewError.value = error?.message || '条码生成失败'
  }
}

function open(value: BarcodeLabelItem) {
  item.value = value
  form.barcode = value.barcode || value.code
  form.size = '60x40'
  form.copies = 1
  visible.value = true
  generatePreview()
}

function print() {
  if (!item.value) {
    return
  }
  try {
    if (previewError.value) {
      ElMessage.error(previewError.value)
      return
    }
    printBarcodeLabels([{ ...item.value, barcode: form.barcode }], {
      size: form.size,
      copies: form.copies
    })
    visible.value = false
  } catch (error: any) {
    ElMessage.error(error?.message || '打印失败')
  }
}

defineExpose({ open })
</script>

<style scoped>
.preview-box {
  display: flex;
  justify-content: center;
  min-height: 176px;
  padding: var(--space-3);
  margin-bottom: var(--space-3);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-md);
  background: var(--wms-panel-alt);
}

.preview-label {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  flex: 0 1 auto;
  padding: var(--space-3);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  background: var(--wms-panel);
  color: var(--wms-text);
  overflow: hidden;
}

.preview-label.size-60x40 { width: 240px; height: 160px; }
.preview-label.size-50x30 { width: 240px; height: 144px; }
.preview-label.size-100x150 { width: 240px; height: 360px; }

.preview-head { font-size: var(--font-14); font-weight: 700; line-height: var(--line-18); word-break: break-all; }
.preview-sub { color: var(--wms-text-secondary); font-size: var(--font-12); line-height: var(--line-18); word-break: break-all; }
.preview-meta { display: flex; flex-wrap: wrap; gap: var(--space-1) var(--space-2); color: var(--wms-text-secondary); font-size: var(--font-12); line-height: var(--line-20); }
.preview-code { display: flex; align-items: center; justify-content: center; flex: 1; min-height: 0; padding-top: var(--space-2); }
.preview-code svg { display: block; width: 100%; height: auto; max-height: 100%; }
.preview-error { margin: calc(var(--space-2) * -1) 0 var(--space-3); color: var(--wms-danger); font-size: var(--font-12); }

.barcode-form .w-full { width: 100%; }
</style>

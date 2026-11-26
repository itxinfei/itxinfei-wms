import { ElMessageBox } from 'element-plus'
import type { ElMessageBoxOptions } from 'element-plus'

/**
 * 统一封装确认框：用户点取消/关闭时返回 false，而不是抛出一个无人处理的
 * Promise reject（Element Plus 会以字符串 'cancel' 拒绝），避免页面报
 * "Unhandled error during execution of native event handler"。
 */
export async function confirmDialog(
  message: string,
  title = '提示',
  options: ElMessageBoxOptions = {}
): Promise<boolean> {
  try {
    await ElMessageBox.confirm(message, title, { type: 'warning', ...options })
    return true
  } catch {
    return false
  }
}

/** 统一封装输入框：取消/关闭返回 null，调用方直接判空返回。 */
export async function promptDialog(
  message: string,
  title = '提示',
  options: ElMessageBoxOptions = {}
): Promise<string | null> {
  try {
    const { value } = await ElMessageBox.prompt(message, title, options)
    return value ?? ''
  } catch {
    return null
  }
}

/** 统一封装提示框：关闭按钮同样不会产生未处理拒绝。 */
export async function alertDialog(
  message: any,
  title = '提示',
  options: ElMessageBoxOptions = {}
): Promise<void> {
  try {
    await ElMessageBox.alert(message, title, options)
  } catch {
    // 用户主动关闭，不需要处理
  }
}

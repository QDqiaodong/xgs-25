// 应急事件状态与逐台结果的前端展示常量

export const EVENT_STATUS_MAP = {
  DRAFT: { text: '待启用', type: 'info' },
  ACTIVE: { text: '进行中', type: 'danger' },
  ROLLED_BACK: { text: '已回切', type: 'warning' },
  COMPLETED: { text: '已完成', type: 'success' }
}

export const TAKEOVER_RESULT_MAP = {
  TAKEN_OVER: { text: '已接管', type: 'danger' },
  NOT_TAKEN_OFFLINE: { text: '离线未接管', type: 'info' },
  RESTORED: { text: '已恢复', type: 'success' },
  CONFLICT_KEPT: { text: '冲突保留', type: 'warning' }
}

export const CHANGE_TYPE_MAP = {
  MANUAL: { text: '人工变更', type: 'info' },
  EMERGENCY_TAKEOVER: { text: '应急接管', type: 'danger' },
  EMERGENCY_ROLLBACK: { text: '应急回切', type: 'warning' }
}

export function statusText(status) {
  return EVENT_STATUS_MAP[status]?.text || status
}

export function resultText(result) {
  return TAKEOVER_RESULT_MAP[result]?.text || result
}

// 统一处理后端 Result：业务失败时弹出后端返回的中文原因
export async function handleResult(promise, successMessage) {
  const res = await promise
  if (res.data && res.data.code === 200) {
    if (successMessage !== false) {
      const { ElMessage } = await import('element-plus')
      ElMessage.success(successMessage || res.data.message || '操作成功')
    }
    return res.data.data
  }
  const { ElMessage } = await import('element-plus')
  ElMessage.error((res.data && res.data.message) || '操作失败')
  return null
}

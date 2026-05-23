import request from '@/utils/request'

/**
 * 工作量核定相关API
 */

// 分页查询需求列表
export function getWorkloadList(params) {
  return request({
    url: '/workload/list',
    method: 'get',
    params
  })
}

// 获取状态统计
export function getWorkloadStatistics() {
  return request({
    url: '/workload/statistics',
    method: 'get'
  })
}

// 发起催办
export function remindWorkload(id) {
  return request({
    url: `/workload/remind/${id}`,
    method: 'post'
  })
}

// 查询催办记录
export function getWorkloadReminders(demandId) {
  return request({
    url: `/workload/reminders/${demandId}`,
    method: 'get'
  })
}

// 下载导入模板（含示例数据）
export function downloadWorkloadTemplate() {
  return request({
    url: '/workload/template',
    method: 'get',
    responseType: 'blob'
  })
}

// 导出空模板（仅表头）
export function exportWorkloadEmptyTemplate() {
  return request({
    url: '/workload/exportTemplate',
    method: 'get',
    responseType: 'blob'
  })
}

// 查询当前产品经理的待填写需求列表
export function getPendingList(params) {
  return request({
    url: '/workload/pendingList',
    method: 'get',
    params
  })
}

// 提交最终核定工作量
export function fillFinalWorkload(id, finalWorkload) {
  return request({
    url: `/workload/fillFinal/${id}`,
    method: 'put',
    data: { finalWorkload }
  })
}

// 导出核算结果报表
export function exportWorkloadReport(params) {
  return request({
    url: '/workload/export',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

// 批量导入需求Excel
export function importWorkloadDemand(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/workload/import',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

// 获取所有产品经理列表
export function getProductManagers() {
  return request({
    url: '/workload/productManagers',
    method: 'get'
  })
}

// 获取所有归属系统列表
export function getSystemNames() {
  return request({
    url: '/workload/systemNames',
    method: 'get'
  })
}

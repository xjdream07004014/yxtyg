import request from '@/utils/request'

/**
 * 系统用户相关API
 */

// 分页查询用户列表
export function getSysUserList(params) {
  return request({
    url: '/sysUser/list',
    method: 'get',
    params
  })
}

// 获取用户详情
export function getSysUserById(id) {
  return request({
    url: `/sysUser/${id}`,
    method: 'get'
  })
}

// 新增用户
export function addSysUser(data) {
  return request({
    url: '/sysUser/add',
    method: 'post',
    data
  })
}

// 编辑用户
export function updateSysUser(data) {
  return request({
    url: '/sysUser/update',
    method: 'put',
    data
  })
}

// 删除用户
export function deleteSysUser(id) {
  return request({
    url: `/sysUser/delete/${id}`,
    method: 'delete'
  })
}

// 切换用户状态（启用/禁用）
export function toggleSysUserStatus(id) {
  return request({
    url: `/sysUser/toggleStatus/${id}`,
    method: 'put'
  })
}

// 获取当前登录用户信息
export function getCurrentUser() {
  return request({
    url: '/sysUser/current',
    method: 'get'
  })
}

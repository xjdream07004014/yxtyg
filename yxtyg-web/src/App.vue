<template>
  <div id="app">
    <el-container style="height: 100vh">
      <!-- 侧边栏 -->
      <el-aside width="200px" style="background-color: #304156" overflow-y="hidden">
        <div class="logo">
          <span>一线体验官</span>
        </div>
        <el-menu
          :default-active="activeMenu"
          background-color="#304156"
          text-color="#bfcbd9"
          active-text-color="#409EFF"
          router
        >

          <!-- 智能分单 -->
          <el-submenu index="smart">
            <template slot="title">
              <i class="el-icon-magic-stick"></i>
              <span>智能分单</span>
            </template>
            <el-menu-item index="/smart-recommend">
              <i class="el-icon-s-custom"></i>
              <span>智能推荐</span>
            </el-menu-item>
            <el-menu-item index="/vector-search">
              <i class="el-icon-search"></i>
              <span>向量搜索</span>
            </el-menu-item>
          </el-submenu>

          <!-- 数据看板 -->
          <el-submenu index="dashboard">
            <template slot="title">
              <i class="el-icon-data-board"></i>
              <span>数据看板</span>
            </template>
            <el-menu-item index="/dashboard">
              <i class="el-icon-s-marketing"></i>
              <span>月度看板</span>
            </el-menu-item>
          </el-submenu>

          <!-- 数据管理 -->
          <el-submenu index="data">
            <template slot="title">
              <i class="el-icon-s-management"></i>
              <span>数据管理</span>
            </template>
            <el-menu-item index="/workorder">
              <i class="el-icon-document"></i>
              <span>需求提单</span>
            </el-menu-item>
            <el-menu-item index="/review">
              <i class="el-icon-edit-outline"></i>
              <span>评审统计</span>
            </el-menu-item>
            <el-menu-item index="/training">
              <i class="el-icon-s-cooperation"></i>
              <span>转培上报</span>
            </el-menu-item>
            <el-menu-item index="/experimenter">
              <i class="el-icon-user"></i>
              <span>体验官管理</span>
            </el-menu-item>
            <el-menu-item index="/sys-user">
              <i class="el-icon-user-solid"></i>
              <span>用户管理</span>
            </el-menu-item>
          </el-submenu>

          <!-- 工作量核定 -->
          <el-submenu index="workload">
            <template slot="title">
              <i class="el-icon-s-order"></i>
              <span>工作量核定</span>
            </template>
            <el-menu-item index="/workload">
              <i class="el-icon-s-management"></i>
              <span>需求管理</span>
            </el-menu-item>
            <el-menu-item index="/workload/final-fill">
              <i class="el-icon-edit"></i>
              <span>最终工作量填写</span>
            </el-menu-item>
          </el-submenu>

          <!-- 模型设置 -->
          <el-submenu index="model">
            <template slot="title">
              <i class="el-icon-setting"></i>
              <span>模型设置</span>
            </template>
            <el-menu-item index="/model-config">
              <i class="el-icon-connection"></i>
              <span>大模型设置</span>
            </el-menu-item>
            <el-menu-item index="/embedding-config">
              <i class="el-icon-share"></i>
              <span>向量化模型</span>
            </el-menu-item>
            <el-menu-item index="/agent-config">
              <i class="el-icon-cpu"></i>
              <span>智能体参数</span>
            </el-menu-item>
          </el-submenu>
        </el-menu>
      </el-aside>

      <!-- 主内容区 -->
      <el-container>
        <!-- 顶部用户切换栏 -->
        <el-header style="height: 50px; line-height: 50px; background-color: #fff; border-bottom: 1px solid #e6e6e6; text-align: right; padding-right: 20px;">
          <span style="margin-right: 10px; color: #606266; font-size: 14px;">
            <i class="el-icon-user" style="margin-right: 5px;"></i>
            当前身份：
          </span>
          <el-select v-model="currentUser" size="mini" style="width: 200px;" @change="handleUserChange">
            <el-option
              v-for="user in mockUsers"
              :key="user.username"
              :label="`${user.realName} (${user.roleLabel})`"
              :value="`${user.username}|${user.role}`"
            />
          </el-select>
        </el-header>
        <el-main class="app-main">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script>
export default {
  name: 'App',
  data() {
    return {
      currentUser: '',
      mockUsers: [
        { username: '张三', realName: '张三', role: 'product_manager', roleLabel: '产品经理' },
        { username: '李四', realName: '李四', role: 'product_manager', roleLabel: '产品经理' },
        { username: '王五', realName: '王五', role: 'product_manager', roleLabel: '产品经理' },
        { username: 'dev_admin', realName: '开发管理员', role: 'dev_admin', roleLabel: '开发管理员' },
        { username: 'sys_admin', realName: '系统管理员', role: 'sys_admin', roleLabel: '系统管理员' }
      ]
    }
  },
  created() {
    // 初始化默认用户
    const savedUsername = localStorage.getItem('yxtyg_username')
    const savedRole = localStorage.getItem('yxtyg_role')
    if (savedUsername && savedRole) {
      this.currentUser = `${savedUsername}|${savedRole}`
    } else {
      this.currentUser = 'sys_admin|sys_admin'
      localStorage.setItem('yxtyg_username', 'sys_admin')
      localStorage.setItem('yxtyg_role', 'sys_admin')
    }
  },
  computed: {
    activeMenu() {
      return this.$route.path
    }
  },
  methods: {
    handleUserChange(val) {
      const [username, role] = val.split('|')
      localStorage.setItem('yxtyg_username', username)
      localStorage.setItem('yxtyg_role', role)
      this.$message.success(`已切换为：${username} (${role})`)
      // 刷新页面使新身份生效
      window.location.reload()
    }
  }
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

#app {
  font-family: 'Microsoft YaHei', 'Helvetica Neue', Helvetica, Arial, sans-serif;
}

.logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
  background-color: #263445;
}

.el-menu {
  border-right: none !important;
}

.el-menu-item {
  text-align: left;
}

.el-menu-item i {
  margin-right: 10px;
}

.el-submenu__title i {
  margin-right: 10px;
}

.el-submenu .el-menu-item {
  padding-left: 50px !important;
  min-width: auto;
}
</style>

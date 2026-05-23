<template>
  <div class="page-container">
    <!-- 状态统计卡片 -->
    <el-row :gutter="20" class="stat-cards">
      <el-col :span="8">
        <el-card class="stat-card stat-pending" shadow="hover" @click.native="handleStatClick('待填写')">
          <div class="stat-number">{{ statistics.pending }}</div>
          <div class="stat-label">待填写</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="stat-card stat-filled" shadow="hover" @click.native="handleStatClick('已填写')">
          <div class="stat-number">{{ statistics.filled }}</div>
          <div class="stat-label">已填写</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="stat-card stat-confirmed" shadow="hover" @click.native="handleStatClick('已核定')">
          <div class="stat-number">{{ statistics.confirmed }}</div>
          <div class="stat-label">已核定</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索筛选 -->
    <el-card class="search-card">
      <el-form :inline="true" :model="queryParams" size="small">
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" clearable placeholder="全部" style="width: 120px">
            <el-option label="待填写" value="待填写" />
            <el-option label="已填写" value="已填写" />
            <el-option label="已核定" value="已核定" />
          </el-select>
        </el-form-item>
        <el-form-item label="产品经理">
          <el-select v-model="queryParams.productManager" :disabled="isProductManager" clearable placeholder="全部" style="width: 150px">
            <el-option v-for="pm in productManagerOptions" :key="pm" :label="pm" :value="pm" />
          </el-select>
        </el-form-item>
        <el-form-item label="归属系统">
          <el-select v-model="queryParams.systemName" clearable placeholder="全部" style="width: 180px">
            <el-option v-for="sys in systemNameOptions" :key="sys" :label="sys" :value="sys" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="queryParams.keyword" placeholder="需求名称" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="handleSearch">搜索</el-button>
          <el-button icon="el-icon-refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 需求列表 -->
    <el-card class="table-card">
      <div class="table-header">
        <span class="table-title">需求列表</span>
        <div class="table-actions">
          <el-button type="success" size="small" icon="el-icon-download" :loading="exportLoading" @click="handleExport">
            {{ exportLoading ? '导出中...' : '导出报表' }}
          </el-button>
          <el-button type="primary" size="small" icon="el-icon-upload" @click="importDialogVisible = true">
            批量导入
          </el-button>
        </div>
      </div>

      <el-table :data="tableData" border stripe size="mini" v-loading="loading">
        <el-table-column prop="demandName" label="需求名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="productManager" label="产品经理" width="100" />
        <el-table-column prop="systemName" label="归属系统" width="150" show-overflow-tooltip />
        <el-table-column prop="initialWorkload" label="初核工作量" width="100" align="right">
          <template slot-scope="scope">{{ scope.row.initialWorkload }} 人天</template>
        </el-table-column>
        <el-table-column prop="initialAmount" label="初核金额" width="120" align="right">
          <template slot-scope="scope">{{ scope.row.initialAmount }} 元</template>
        </el-table-column>
        <el-table-column prop="finalWorkload" label="最终工作量" width="110" align="right">
          <template slot-scope="scope">{{ scope.row.finalWorkload || '-' }} 人天</template>
        </el-table-column>
        <el-table-column prop="reducedWorkload" label="核减工作量" width="110" align="right">
          <template slot-scope="scope">
            <span :class="getReducedClass(scope.row.reducedWorkload)">{{ scope.row.reducedWorkload || '-' }} 人天</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template slot-scope="scope">
            <el-tag :type="getStatusType(scope.row.status)" size="mini">
              {{ scope.row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="150">
          <template slot-scope="scope">{{ formatDateTime(scope.row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template slot-scope="scope">
            <el-button
              type="text"
              size="small"
              :disabled="scope.row.status !== '待填写'"
              @click="handleRemind(scope.row)"
            >催办</el-button>
            <el-button type="text" size="small" @click="handleViewReminders(scope.row)">
              催办记录
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        background
        layout="total, sizes, prev, pager, next"
        :total="total"
        :page-sizes="[10, 20, 50]"
        :page-size="queryParams.size"
        :current-page="queryParams.current"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </el-card>

    <!-- 批量导入弹窗 -->
    <el-dialog title="批量导入需求" :visible.sync="importDialogVisible" width="500px">
      <div class="import-dialog-content">
        <div class="template-actions">
          <el-button type="primary" size="small" icon="el-icon-download" @click="handleDownloadTemplate">
            下载导入模板（含示例）
          </el-button>
          <el-button size="small" icon="el-icon-document" @click="handleExportEmptyTemplate">
            导出空模板
          </el-button>
        </div>
        <el-divider />
        <el-upload
          ref="uploadRef"
          action="#"
          :auto-upload="false"
          :on-change="handleFileChange"
          :on-remove="handleFileRemove"
          :limit="1"
          accept=".xlsx,.xls"
        >
          <el-button slot="trigger" size="small" type="primary" icon="el-icon-upload">
            选择Excel文件
          </el-button>
          <el-button
            size="small"
            type="success"
            icon="el-icon-check"
            :disabled="!selectedFile"
            :loading="importLoading"
            @click="handleImport"
          >
            {{ importLoading ? '导入中...' : '开始导入' }}
          </el-button>
          <div slot="tip" class="el-upload__tip">
            仅支持 .xlsx / .xls 格式，文件大小不超过 5MB
          </div>
        </el-upload>
      </div>
    </el-dialog>

    <!-- 导入结果弹窗 -->
    <el-dialog title="导入结果" :visible.sync="resultVisible" width="600px">
      <div class="result-summary">
        <el-row :gutter="20">
          <el-col :span="8">
            <div class="result-item">
              <div class="result-label">总行数</div>
              <div class="result-value">{{ importResult.totalRows }}</div>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="result-item">
              <div class="result-label">成功</div>
              <div class="result-value success">{{ importResult.successCount }}</div>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="result-item">
              <div class="result-label">失败</div>
              <div class="result-value fail">{{ importResult.failCount }}</div>
            </div>
          </el-col>
        </el-row>
      </div>
      <el-divider v-if="importResult.failDetails && importResult.failDetails.length > 0" />
      <div v-if="importResult.failDetails && importResult.failDetails.length > 0">
        <h4>失败明细</h4>
        <el-table :data="importResult.failDetails" border size="mini" max-height="300">
          <el-table-column prop="rowIndex" label="行号" width="80" />
          <el-table-column prop="demandName" label="需求名称" width="150" />
          <el-table-column prop="reason" label="失败原因" />
        </el-table>
      </div>
      <div slot="footer">
        <el-button size="small" @click="resultVisible = false">关闭</el-button>
      </div>
    </el-dialog>

    <!-- 催办记录弹窗 -->
    <el-dialog title="催办记录" :visible.sync="reminderVisible" width="500px">
      <el-table :data="reminderList" border size="mini" v-loading="reminderLoading">
        <el-table-column prop="operator" label="催办人" width="100" />
        <el-table-column prop="productManager" label="被催办人" width="100" />
        <el-table-column prop="reminderTime" label="催办时间" width="160">
          <template slot-scope="scope">{{ formatDateTime(scope.row.reminderTime) }}</template>
        </el-table-column>
      </el-table>
      <div slot="footer">
        <el-button size="small" @click="reminderVisible = false">关闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  getWorkloadList,
  getWorkloadStatistics,
  remindWorkload,
  getWorkloadReminders,
  exportWorkloadReport,
  downloadWorkloadTemplate,
  exportWorkloadEmptyTemplate,
  importWorkloadDemand,
  getProductManagers,
  getSystemNames
} from '@/api/workload'

export default {
  name: 'Workload',
  data() {
    return {
      STATUS_TYPE_MAP: { '待填写': 'danger', '已填写': 'primary', '已核定': 'success' },
      loading: false,
      tableData: [],
      total: 0,
      statistics: {
        pending: 0,
        filled: 0,
        confirmed: 0
      },
      queryParams: {
        current: 1,
        size: 10,
        status: '',
        productManager: '',
        systemName: '',
        keyword: ''
      },
      productManagerOptions: [],
      systemNameOptions: [],
      currentRole: '',
      currentUsername: '',
      importDialogVisible: false,
      selectedFile: null,
      importLoading: false,
      exportLoading: false,
      resultVisible: false,
      importResult: {
        totalRows: 0,
        successCount: 0,
        failCount: 0,
        failDetails: []
      },
      reminderVisible: false,
      reminderLoading: false,
      reminderList: []
    }
  },
  created() {
    this.currentRole = localStorage.getItem('yxtyg_role') || 'sys_admin'
    this.currentUsername = localStorage.getItem('yxtyg_username') || 'system'
    // 产品经理角色：自动锁定筛选条件并过滤数据
    if (this.currentRole === 'product_manager') {
      this.queryParams.productManager = this.currentUsername
    }
    this.loadStatistics()
    this.loadData()
    this.loadFilterOptions()
  },
  computed: {
    isProductManager() {
      return this.currentRole === 'product_manager'
    }
  },
  methods: {
    loadStatistics() {
      getWorkloadStatistics().then(res => {
        if (res.code === 200 && res.data) {
          this.statistics = {
            pending: res.data.pending || 0,
            filled: res.data.filled || 0,
            confirmed: res.data.confirmed || 0
          }
        }
      }).catch(err => {
        console.error('加载统计信息失败', err)
      })
    },
    loadData() {
      this.loading = true
      getWorkloadList(this.queryParams).then(res => {
        if (res.code === 200) {
          this.tableData = res.data.records
          this.total = res.data.total
        } else {
          this.$message.error(res.message || '获取数据失败')
        }
      }).catch(() => {
        this.$message.error('获取数据失败')
      }).finally(() => {
        this.loading = false
      })
    },
    loadFilterOptions() {
      // 从全表聚合获取下拉选项，避免分页导致选项缺失
      getProductManagers().then(res => {
        if (res.code === 200) {
          this.productManagerOptions = res.data || []
        }
      }).catch(() => {})
      getSystemNames().then(res => {
        if (res.code === 200) {
          this.systemNameOptions = res.data || []
        }
      }).catch(() => {})
    },
    handleSearch() {
      this.queryParams.current = 1
      this.loadData()
    },
    handleReset() {
      this.queryParams = {
        current: 1,
        size: 10,
        status: '',
        productManager: this.isProductManager ? this.currentUsername : '',
        systemName: '',
        keyword: ''
      }
      this.loadData()
    },
    handleSizeChange(size) {
      this.queryParams.size = size
      this.loadData()
    },
    handleCurrentChange(current) {
      this.queryParams.current = current
      this.loadData()
    },
    handleStatClick(status) {
      this.queryParams.status = status
      this.queryParams.current = 1
      this.loadData()
    },
    getStatusType(status) {
      return this.STATUS_TYPE_MAP[status] || ''
    },
    getReducedClass(value) {
      if (value == null) return ''
      return parseFloat(value) > 0 ? 'text-danger' : ''
    },
    handleExport() {
      if (this.exportLoading) return
      this.exportLoading = true
      this.$message.info('正在导出，请稍候...')
      exportWorkloadReport(this.queryParams).then(res => {
        const date = new Date()
        const dateStr = date.getFullYear().toString() +
          String(date.getMonth() + 1).padStart(2, '0') +
          String(date.getDate()).padStart(2, '0') + '_' +
          String(date.getHours()).padStart(2, '0') +
          String(date.getMinutes()).padStart(2, '0') +
          String(date.getSeconds()).padStart(2, '0')
        this.downloadBlob(res.data, `工作量核算报表_${dateStr}.xlsx`)
        // 检查导出超限提示
        const notice = res.headers && res.headers['x-export-limit-notice']
        if (notice) {
          this.$message.warning(notice)
        } else {
          this.$message.success('导出成功')
        }
      }).catch(() => {
        this.$message.error('导出失败')
      }).finally(() => {
        this.exportLoading = false
      })
    },
    handleRemind(row) {
      if (row.status !== '待填写') {
        this.$message.warning('仅待填写状态的需求可发起催办')
        return
      }
      this.$confirm(`确定要向「${row.productManager}」催办需求「${row.demandName}」吗？`, '提示', {
        type: 'warning'
      }).then(() => {
        remindWorkload(row.id).then(res => {
          if (res.code === 200) {
            this.$message.success('催办成功')
            this.loadStatistics()
          } else {
            this.$message.error(res.message || '催办失败')
          }
        }).catch(() => {
          this.$message.error('催办失败')
        })
      }).catch(() => {})
    },
    handleViewReminders(row) {
      this.reminderVisible = true
      this.reminderLoading = true
      this.reminderList = []
      getWorkloadReminders(row.id).then(res => {
        if (res.code === 200) {
          this.reminderList = res.data || []
        }
      }).catch(() => {
        this.$message.error('获取催办记录失败')
      }).finally(() => {
        this.reminderLoading = false
      })
    },
    handleDownloadTemplate() {
      downloadWorkloadTemplate().then(res => {
        this.downloadBlob(res.data, '工作量核定需求导入模板.xlsx')
      }).catch(() => {
        this.$message.error('下载模板失败')
      })
    },
    handleExportEmptyTemplate() {
      exportWorkloadEmptyTemplate().then(res => {
        this.downloadBlob(res.data, '工作量核定需求导入模板（空）.xlsx')
      }).catch(() => {
        this.$message.error('导出模板失败')
      })
    },
    handleFileChange(file) {
      const isExcel = file.name.endsWith('.xlsx') || file.name.endsWith('.xls')
      const isLt5M = file.size / 1024 / 1024 < 5
      if (!isExcel) {
        this.$message.error('请上传 .xlsx 或 .xls 格式的 Excel 文件')
        this.$refs.uploadRef.clearFiles()
        this.selectedFile = null
        return false
      }
      if (!isLt5M) {
        this.$message.error('文件大小不能超过 5MB')
        this.$refs.uploadRef.clearFiles()
        this.selectedFile = null
        return false
      }
      this.selectedFile = file.raw
      return true
    },
    handleFileRemove() {
      this.selectedFile = null
    },
    handleImport() {
      if (!this.selectedFile) {
        this.$message.warning('请选择要导入的Excel文件')
        return
      }
      this.importLoading = true
      importWorkloadDemand(this.selectedFile).then(res => {
        // 成功（code=200）或部分失败（code=400 但携带失败明细）
        const resultData = res.data || { totalRows: 0, successCount: 0, failCount: 0, failDetails: [] }
        if (res.code === 200) {
          this.importResult = resultData
          this.resultVisible = true
          this.$message.success('导入成功')
          this.loadData()
          this.loadStatistics()
        } else if (resultData.failDetails && resultData.failDetails.length > 0) {
          // 部分失败：后端已回滚，展示失败明细
          this.importResult = resultData
          this.resultVisible = true
          this.$message.warning(res.message || '导入失败，请查看失败明细')
        } else {
          this.$message.error(res.message || '导入失败')
        }
      }).catch(err => {
        this.$message.error(err.message || '导入失败')
      }).finally(() => {
        this.importLoading = false
        this.$refs.uploadRef.clearFiles()
        this.selectedFile = null
      })
    },
    downloadBlob(blob, fileName) {
      const link = document.createElement('a')
      link.href = URL.createObjectURL(new Blob([blob]))
      link.download = fileName
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
    },
    formatDateTime(str) {
      if (!str) return ''
      return str.replace('T', ' ')
    }
  }
}
</script>

<style scoped>
.stat-cards {
  margin-bottom: 15px;
}
.stat-card {
  text-align: center;
  padding: 15px;
  cursor: pointer;
  transition: transform 0.2s;
}
.stat-card:hover {
  transform: translateY(-3px);
}
.stat-number {
  font-size: 32px;
  font-weight: bold;
  margin-bottom: 5px;
}
.stat-label {
  font-size: 14px;
  color: #606266;
}
.stat-pending .stat-number {
  color: #F56C6C;
}
.stat-filled .stat-number {
  color: #409EFF;
}
.stat-confirmed .stat-number {
  color: #67C23A;
}
.search-card {
  margin-bottom: 15px;
}
.table-card {
  margin-bottom: 15px;
}
.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}
.table-title {
  font-size: 16px;
  font-weight: bold;
}
.pagination {
  margin-top: 15px;
  text-align: right;
}
.import-dialog-content {
  padding: 10px 0;
}
.template-actions {
  margin-bottom: 15px;
}
.result-summary {
  padding: 10px 0;
}
.result-item {
  text-align: center;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}
.result-label {
  font-size: 14px;
  color: #606266;
  margin-bottom: 8px;
}
.result-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}
.result-value.success {
  color: #67C23A;
}
.result-value.fail {
  color: #F56C6C;
}
</style>

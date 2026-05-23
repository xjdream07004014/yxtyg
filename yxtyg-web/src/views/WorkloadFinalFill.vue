<template>
  <div class="page-container">
    <el-card class="page-card">
      <div class="page-card__header">
        <span class="page-card__title">最终核定工作量填写</span>
        <span class="page-card__subtitle">仅展示您负责的待填写需求</span>
      </div>

      <el-table :data="tableData" border stripe size="mini" v-loading="loading">
        <el-table-column prop="demandName" label="需求名称" min-width="200" show-overflow-tooltip />
        <el-table-column prop="systemName" label="归属系统" width="150" show-overflow-tooltip />
        <el-table-column prop="initialWorkload" label="初核工作量" width="110" align="right">
          <template slot-scope="scope">{{ scope.row.initialWorkload }} 人天</template>
        </el-table-column>
        <el-table-column prop="initialAmount" label="初核金额" width="120" align="right">
          <template slot-scope="scope">{{ scope.row.initialAmount }} 元</template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="150">
          <template slot-scope="scope">{{ formatDateTime(scope.row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template slot-scope="scope">
            <el-button type="primary" size="mini" icon="el-icon-edit" @click="handleOpenFill(scope.row)">
              填写
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        background
        layout="total, prev, pager, next"
        :total="total"
        :page-size="queryParams.size"
        :current-page="queryParams.current"
        @current-change="handleCurrentChange"
      />

      <el-empty v-if="!loading && tableData.length === 0" description="暂无待填写的需求" />
    </el-card>

    <!-- 填写弹窗 -->
    <el-dialog title="填写最终核定工作量" :visible.sync="fillVisible" width="450px" :close-on-click-modal="false">
      <el-form ref="fillForm" :model="fillForm" :rules="fillRules" label-width="140px" size="small">
        <el-form-item label="需求名称">
          <span>{{ currentRow.demandName }}</span>
        </el-form-item>
        <el-form-item label="初核工作量">
          <span>{{ currentRow.initialWorkload }} 人天</span>
        </el-form-item>
        <el-form-item label="最终核定工作量" prop="finalWorkload">
          <el-input-number
            v-model="fillForm.finalWorkload"
            :min="0.01"
            :precision="2"
            :step="0.5"
            controls-position="right"
            style="width: 180px"
          />
          <span class="input-unit">人天</span>
        </el-form-item>
        <el-form-item label="预计核减工作量">
          <span :class="reducedClass">{{ previewReduced }} 人天</span>
          <el-tooltip v-if="fillForm.finalWorkload != null" content="核减工作量 = 初核工作量 - 最终核定工作量，负数表示工作量追加">
            <i class="el-icon-question" style="margin-left: 5px; color: #909399;" />
          </el-tooltip>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button size="small" @click="fillVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="submitLoading" @click="handleSubmit">提交</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getPendingList, fillFinalWorkload } from '@/api/workload'

export default {
  name: 'WorkloadFinalFill',
  data() {
    return {
      loading: false,
      tableData: [],
      total: 0,
      queryParams: {
        current: 1,
        size: 10
      },
      fillVisible: false,
      submitLoading: false,
      currentRow: {},
      fillForm: {
        finalWorkload: undefined
      },
      fillRules: {
        finalWorkload: [
          { required: true, message: '最终核定工作量必填', trigger: 'blur' },
          {
            validator: (rule, value, callback) => {
              if (value === undefined || value === null) {
                callback(new Error('最终核定工作量必填'))
              } else if (value <= 0) {
                callback(new Error('最终核定工作量必须大于 0'))
              } else {
                callback()
              }
            },
            trigger: 'blur'
          }
        ]
      }
    }
  },
  computed: {
    previewReduced() {
      if (this.fillForm.finalWorkload == null || !this.currentRow.initialWorkload) {
        return '-'
      }
      const reduced = Math.round((parseFloat(this.currentRow.initialWorkload) - this.fillForm.finalWorkload) * 100) / 100
      return reduced.toFixed(2)
    },
    reducedClass() {
      if (this.fillForm.finalWorkload == null) return ''
      const reduced = Math.round((parseFloat(this.currentRow.initialWorkload) - this.fillForm.finalWorkload) * 100) / 100
      if (reduced > 0) return 'text-danger'
      if (reduced < 0) return 'text-success'
      return 'text-info'
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    loadData() {
      this.loading = true
      getPendingList(this.queryParams).then(res => {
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
    handleCurrentChange(current) {
      this.queryParams.current = current
      this.loadData()
    },
    handleOpenFill(row) {
      this.currentRow = row
      this.fillForm.finalWorkload = undefined
      this.fillVisible = true
      this.$nextTick(() => {
        this.$refs.fillForm && this.$refs.fillForm.clearValidate()
      })
    },
    handleSubmit() {
      this.$refs.fillForm.validate(valid => {
        if (!valid) return
        this.submitLoading = true
        fillFinalWorkload(this.currentRow.id, this.fillForm.finalWorkload).then(res => {
          if (res.code === 200) {
            this.$message.success('提交成功')
            this.fillVisible = false
            this.loadData()
          } else {
            this.$message.error(res.message || '提交失败')
          }
        }).catch(err => {
          this.$message.error(err.message || '提交失败')
        }).finally(() => {
          this.submitLoading = false
        })
      })
    },
    formatDateTime(str) {
      if (!str) return ''
      return str.replace('T', ' ')
    }
  }
}
</script>

<style scoped>
.page-card__subtitle {
  font-size: 13px;
  color: #909399;
  margin-left: 10px;
}
.pagination {
  margin-top: 15px;
  text-align: right;
}
.input-unit {
  margin-left: 8px;
  color: #606266;
}
.text-success {
  color: #67C23A;
}
.text-danger {
  color: #F56C6C;
}
.text-info {
  color: #909399;
}
</style>

<template>
  <div class="home">
    <div class="welcome">
      <h1>运维问题定位系统</h1>
      <p class="description">基于流程图的运维问题快速定位工具</p>
    </div>

    <div class="features">
      <a-row :gutter="16">
        <a-col :span="8">
          <a-card title="流程管理" hoverable @click="$router.push('/templates')">
            <p>创建、编辑和管理问题定位流程模板</p>
          </a-card>
        </a-col>
        <a-col :span="8">
          <a-card title="执行流程" hoverable @click="$router.push('/execution')">
            <p>选择流程并执行问题定位</p>
          </a-card>
        </a-col>
        <a-col :span="8">
          <a-card title="执行历史" hoverable @click="$router.push('/history')">
            <p>查看历史执行记录和结果</p>
          </a-card>
        </a-col>
      </a-row>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useTemplateStore } from '@/stores/template'

const templateStore = useTemplateStore()

onMounted(() => {
  templateStore.fetchTemplates()
})
</script>

<style scoped>
.home {
  padding: 40px;
}

.welcome {
  text-align: center;
  margin-bottom: 40px;
}

.welcome h1 {
  font-size: 32px;
  color: #1890ff;
  margin-bottom: 10px;
}

.description {
  font-size: 16px;
  color: #666;
}

.features {
  max-width: 1200px;
  margin: 0 auto;
}

.features .ant-card {
  cursor: pointer;
  text-align: center;
}

.features .ant-card:hover {
  border-color: #1890ff;
}
</style>

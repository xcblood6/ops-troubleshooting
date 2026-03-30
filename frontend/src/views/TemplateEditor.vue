<template>
  <div class="editor-page">
    <div class="toolbar">
      <a-input
        v-model:value="templateForm.name"
        placeholder="流程名称"
        style="width: 200px"
      />
      <a-select
        v-model:value="templateForm.category"
        placeholder="分类"
        style="width: 150px"
      >
        <a-select-option value="订单问题">订单问题</a-select-option>
        <a-select-option value="性能问题">性能问题</a-select-option>
        <a-select-option value="网络问题">网络问题</a-select-option>
        <a-select-option value="数据库问题">数据库问题</a-select-option>
      </a-select>
      <a-input
        v-model:value="templateForm.description"
        placeholder="流程描述"
        style="width: 300px"
      />
      <a-button type="primary" @click="handleSave">保存</a-button>
      <a-button @click="handleCancel">取消</a-button>
    </div>

    <div class="editor-main">
      <div class="node-panel">
        <h3>节点类型</h3>
        <div
          v-for="type in nodeTypes"
          :key="type.type"
          class="node-type-item"
          draggable="true"
          @dragstart="handleDragStart($event, type)"
        >
          <span class="node-icon" :style="{ color: type.color }">{{ type.icon }}</span>
          <span>{{ type.label }}</span>
        </div>

        <h3 style="margin-top: 20px">操作</h3>
        <a-button size="small" @click="addEdgeMode = !addEdgeMode" :type="addEdgeMode ? 'primary' : 'default'">
          {{ addEdgeMode ? '取消连线' : '添加连线' }}
        </a-button>
        <p class="hint" v-if="addEdgeMode">点击起始节点，再点击目标节点</p>
      </div>

      <div
        ref="canvasRef"
        class="flow-canvas"
        @dragover.prevent
        @drop="handleDrop"
        @click="handleCanvasClick"
      >
        <svg class="edges-layer" ref="svgRef">
          <defs>
            <marker id="arrowhead" markerWidth="10" markerHeight="7" refX="9" refY="3.5" orient="auto">
              <polygon points="0 0, 10 3.5, 0 7" fill="#999" />
            </marker>
          </defs>
          <g v-for="edge in edges" :key="edge.id">
            <line
              :x1="getNodeCenter(edge.source)?.x || 0"
              :y1="getNodeCenter(edge.source)?.y || 0"
              :x2="getNodeCenter(edge.target)?.x || 0"
              :y2="getNodeCenter(edge.target)?.y || 0"
              stroke="#999"
              stroke-width="2"
              marker-end="url(#arrowhead)"
            />
            <text
              v-if="edge.label"
              :x="(getNodeCenter(edge.source)?.x + getNodeCenter(edge.target)?.x) / 2"
              :y="(getNodeCenter(edge.source)?.y + getNodeCenter(edge.target)?.y) / 2 - 5"
              font-size="12"
              fill="#666"
            >{{ edge.label }}</text>
          </g>
        </svg>

        <div
          v-for="node in nodes"
          :key="node.id"
          class="flow-node"
          :class="[`node-${node.type.toLowerCase()}`, { selected: selectedNode?.id === node.id }]"
          :style="{ left: node.x + 'px', top: node.y + 'px' }"
          @click.stop="handleNodeClick(node)"
          @mousedown="startDrag($event, node)"
        >
          <div class="node-header" :style="{ backgroundColor: getNodeColor(node.type) }">
            <span class="node-type-icon">{{ getNodeIcon(node.type) }}</span>
            <span class="node-name">{{ node.name }}</span>
          </div>
          <div class="node-body" v-if="node.description">
            {{ node.description }}
          </div>
          <div class="delete-btn" @click.stop="deleteNode(node)">×</div>
        </div>
      </div>

      <div class="config-panel" v-if="selectedNode">
        <h3>节点配置 - {{ selectedNode.name }}</h3>
        <a-form layout="vertical">
          <a-form-item label="节点名称">
            <a-input v-model:value="selectedNode.name" />
          </a-form-item>
          <a-form-item label="节点描述">
            <a-input v-model:value="selectedNode.description" />
          </a-form-item>
          <a-form-item v-if="selectedNode.type === 'TASK'" label="数据源">
            <a-select v-model:value="selectedNode.dataSource">
              <a-select-option value="PROMETHEUS">Prometheus</a-select-option>
              <a-select-option value="LOG_SYSTEM">日志系统</a-select-option>
              <a-select-option value="CUSTOM">自定义API</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item v-if="selectedNode.type === 'TASK'" label="API配置">
            <a-textarea
              v-model:value="apiConfigStr"
              :rows="6"
              placeholder="JSON格式的API配置"
              @blur="updateApiConfig"
            />
          </a-form-item>
          <a-form-item v-if="selectedNode.type === 'CONDITION'" label="条件配置">
            <a-textarea
              v-model:value="conditionConfigStr"
              :rows="4"
              placeholder="JSON格式的条件配置"
              @blur="updateConditionConfig"
            />
          </a-form-item>
          <a-form-item label="定位经验">
            <a-textarea
              v-model:value="selectedNode.experience"
              :rows="4"
              placeholder="输入定位经验说明"
            />
          </a-form-item>
        </a-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { getTemplate, createTemplate, updateTemplate } from '@/api/template'

const route = useRoute()
const router = useRouter()

// Check if we're in create mode or edit mode
const templateId = route.name === 'template-create' ? null : route.params.id as string
const isEdit = !!templateId

const nodeTypes = [
  { type: 'START', label: '开始', color: '#52c41a', icon: '▶' },
  { type: 'END', label: '结束', color: '#ff4d4f', icon: '■' },
  { type: 'TASK', label: '任务', color: '#1890ff', icon: '☐' },
  { type: 'CONDITION', label: '条件', color: '#faad14', icon: '◇' }
]

const templateForm = reactive({
  name: '',
  category: '',
  description: '',
  problemSymptom: ''
})

const canvasRef = ref<HTMLElement | null>(null)
const svgRef = ref<SVGSVGElement | null>(null)
const selectedNode = ref<any>(null)
const nodes = ref<any[]>([])
const edges = ref<any[]>([])
const addEdgeMode = ref(false)
const edgeStartNode = ref<any>(null)
const apiConfigStr = ref('')
const conditionConfigStr = ref('')

// Dragging state
const draggingNode = ref<any>(null)
const dragOffset = ref({ x: 0, y: 0 })

const getNodeColor = (type: string) => {
  return nodeTypes.find(n => n.type === type)?.color || '#999'
}

const getNodeIcon = (type: string) => {
  return nodeTypes.find(n => n.type === type)?.icon || '○'
}

const getNodeCenter = (nodeId: string) => {
  const node = nodes.value.find(n => n.id === nodeId)
  if (!node) return null
  return {
    x: node.x + 60,
    y: node.y + 25
  }
}

const handleDragStart = (event: DragEvent, type: any) => {
  event.dataTransfer!.setData('nodeType', JSON.stringify(type))
}

const handleDrop = (event: DragEvent) => {
  const data = event.dataTransfer!.getData('nodeType')
  if (!data || !canvasRef.value) return

  const type = JSON.parse(data)
  const rect = canvasRef.value.getBoundingClientRect()
  const x = event.clientX - rect.left - 60
  const y = event.clientY - rect.top - 25

  const id = `node_${Date.now()}`
  const node = {
    id,
    type: type.type,
    name: type.label,
    x: Math.max(0, x),
    y: Math.max(0, y),
    description: '',
    dataSource: '',
    apiConfig: {},
    conditionConfig: {},
    experience: ''
  }
  nodes.value.push(node)
}

const handleNodeClick = (node: any) => {
  if (addEdgeMode.value) {
    if (!edgeStartNode.value) {
      edgeStartNode.value = node
      message.info('请点击目标节点完成连线')
    } else if (edgeStartNode.value.id !== node.id) {
      // Create edge
      const edge = {
        id: `edge_${Date.now()}`,
        source: edgeStartNode.value.id,
        target: node.id,
        label: ''
      }
      edges.value.push(edge)
      edgeStartNode.value = null
      message.success('连线已添加')
    }
  } else {
    selectedNode.value = node
    apiConfigStr.value = node.apiConfig ? JSON.stringify(node.apiConfig, null, 2) : ''
    conditionConfigStr.value = node.conditionConfig ? JSON.stringify(node.conditionConfig, null, 2) : ''
  }
}

const handleCanvasClick = () => {
  if (!addEdgeMode.value) {
    selectedNode.value = null
  }
}

const deleteNode = (node: any) => {
  // Remove node
  const nodeIndex = nodes.value.findIndex(n => n.id === node.id)
  if (nodeIndex > -1) {
    nodes.value.splice(nodeIndex, 1)
  }
  // Remove connected edges
  edges.value = edges.value.filter(e => e.source !== node.id && e.target !== node.id)
  if (selectedNode.value?.id === node.id) {
    selectedNode.value = null
  }
  message.success('节点已删除')
}

const startDrag = (event: MouseEvent, node: any) => {
  if (addEdgeMode.value) return

  draggingNode.value = node
  const rect = (event.target as HTMLElement).getBoundingClientRect()
  dragOffset.value = {
    x: event.clientX - rect.left,
    y: event.clientY - rect.top
  }

  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', stopDrag)
}

const onDrag = (event: MouseEvent) => {
  if (!draggingNode.value || !canvasRef.value) return

  const rect = canvasRef.value.getBoundingClientRect()
  const x = event.clientX - rect.left - dragOffset.value.x
  const y = event.clientY - rect.top - dragOffset.value.y

  draggingNode.value.x = Math.max(0, x)
  draggingNode.value.y = Math.max(0, y)
}

const stopDrag = () => {
  draggingNode.value = null
  document.removeEventListener('mousemove', onDrag)
  document.removeEventListener('mouseup', stopDrag)
}

const updateApiConfig = () => {
  if (selectedNode.value && apiConfigStr.value) {
    try {
      selectedNode.value.apiConfig = JSON.parse(apiConfigStr.value)
    } catch (e) {
      message.error('API配置JSON格式错误')
    }
  }
}

const updateConditionConfig = () => {
  if (selectedNode.value && conditionConfigStr.value) {
    try {
      selectedNode.value.conditionConfig = JSON.parse(conditionConfigStr.value)
    } catch (e) {
      message.error('条件配置JSON格式错误')
    }
  }
}

const loadTemplate = async () => {
  if (!isEdit || !templateId) return
  try {
    const response = await getTemplate(Number(templateId))
    const template = response.data
    templateForm.name = template.name
    templateForm.category = template.category || ''
    templateForm.description = template.description || ''
    templateForm.problemSymptom = template.problemSymptom || ''

    // Load nodes from graphData
    if (template.graphData) {
      nodes.value = template.graphData.nodes?.map((n: any) => ({
        id: n.id,
        type: n.type,
        name: n.name || '未命名',
        x: n.x || 100,
        y: n.y || 100,
        description: n.description || '',
        dataSource: n.dataSource || '',
        apiConfig: n.apiConfig || {},
        conditionConfig: n.conditionConfig || {},
        experience: n.experience || ''
      })) || []

      edges.value = template.graphData.edges?.map((e: any) => ({
        id: e.id,
        source: e.sourceNodeId,
        target: e.targetNodeId,
        label: e.text || ''
      })) || []
    }
  } catch (error) {
    message.error('加载流程失败')
    router.push('/templates')
  }
}

const handleSave = async () => {
  if (!templateForm.name) {
    message.error('请输入流程名称')
    return
  }

  const request = {
    name: templateForm.name,
    category: templateForm.category,
    description: templateForm.description,
    problemSymptom: templateForm.problemSymptom,
    graphData: {
      nodes: nodes.value.map(n => ({
        id: n.id,
        type: n.type,
        name: n.name,
        x: n.x,
        y: n.y,
        description: n.description,
        dataSource: n.dataSource,
        apiConfig: n.apiConfig,
        conditionConfig: n.conditionConfig,
        experience: n.experience
      })),
      edges: edges.value.map(e => ({
        id: e.id,
        sourceNodeId: e.source,
        targetNodeId: e.target,
        text: e.label
      }))
    },
    nodes: nodes.value.map(n => ({
      nodeKey: n.id,
      nodeType: n.type,
      name: n.name,
      description: n.description || '',
      dataSource: n.dataSource || '',
      apiConfig: n.apiConfig || {},
      conditionConfig: n.conditionConfig || {},
      experience: n.experience || '',
      positionX: n.x || 0,
      positionY: n.y || 1
    }))
  }

  try {
    if (isEdit) {
      await updateTemplate(Number(templateId), request)
      message.success('更新成功')
    } else {
      await createTemplate(request)
      message.success('创建成功')
    }
    router.push('/templates')
  } catch (error) {
    message.error('保存失败')
  }
}

const handleCancel = () => {
  router.push('/templates')
}

onMounted(() => {
  loadTemplate()
})
</script>

<style scoped>
.editor-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.toolbar {
  display: flex;
  gap: 16px;
  padding: 16px;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  align-items: center;
}

.editor-main {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.node-panel {
  width: 200px;
  padding: 16px;
  background: #fafafa;
  border-right: 1px solid #e8e8e8;
  overflow-y: auto;
}

.node-panel h3 {
  margin-bottom: 16px;
}

.node-type-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  margin-bottom: 8px;
  background: #fff;
  border: 1px solid #e8e8e8;
  border-radius: 4px;
  cursor: grab;
  transition: all 0.2s;
}

.node-type-item:hover {
  border-color: #1890ff;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.node-icon {
  font-size: 18px;
}

.hint {
  font-size: 12px;
  color: #999;
  margin-top: 8px;
}

.flow-canvas {
  flex: 1;
  background: #f5f5f5;
  background-image: radial-gradient(circle, #ddd 1px, transparent 1px);
  background-size: 20px 20px;
  position: relative;
  overflow: hidden;
}

.edges-layer {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}

.flow-node {
  position: absolute;
  width: 120px;
  background: #fff;
  border: 2px solid #d9d9d9;
  border-radius: 8px;
  cursor: move;
  box-shadow: 2px 2px 10px rgba(0,0,0,0.1);
  transition: box-shadow 0.2s;
}

.flow-node:hover {
  box-shadow: 2px 2px 15px rgba(0,0,0,0.2);
}

.flow-node.selected {
  border-color: #1890ff;
  box-shadow: 0 0 0 3px rgba(24, 144, 255, 0.3);
}

.node-header {
  padding: 8px 10px;
  border-radius: 6px 6px 0 0;
  color: #fff;
  font-size: 12px;
  font-weight: bold;
  display: flex;
  align-items: center;
  gap: 6px;
}

.node-type-icon {
  font-size: 14px;
}

.node-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.node-body {
  padding: 8px 10px;
  font-size: 11px;
  color: #666;
  max-height: 40px;
  overflow: hidden;
}

.node-start {
  border-color: #52c41a;
}

.node-end {
  border-color: #ff4d4f;
}

.node-task {
  border-color: #1890ff;
}

.node-condition {
  border-color: #faad14;
}

.delete-btn {
  position: absolute;
  top: -8px;
  right: -8px;
  width: 18px;
  height: 18px;
  background: #ff4d4f;
  color: #fff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.2s;
}

.flow-node:hover .delete-btn {
  opacity: 1;
}

.config-panel {
  width: 350px;
  padding: 16px;
  background: #fff;
  border-left: 1px solid #e8e8e8;
  overflow-y: auto;
}

.config-panel h3 {
  margin-bottom: 16px;
}
</style>

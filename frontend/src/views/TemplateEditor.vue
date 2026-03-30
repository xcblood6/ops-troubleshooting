<template>
  <div class="editor-page">
    <!-- Top Toolbar -->
    <div class="toolbar">
      <div class="toolbar-left">
        <a-input
          v-model:value="templateForm.name"
          placeholder="流程名称 *"
          style="width: 200px"
          :status="(!templateForm.name && showValidation) ? 'error' : undefined"
        />
        <a-select
          v-model:value="templateForm.category"
          placeholder="选择分类"
          style="width: 150px"
          allow-clear
        >
          <a-select-option value="订单问题">订单问题</a-select-option>
          <a-select-option value="性能问题">性能问题</a-select-option>
          <a-select-option value="网络问题">网络问题</a-select-option>
          <a-select-option value="数据库问题">数据库问题</a-select-option>
        </a-select>
        <a-input
          v-model:value="templateForm.description"
          placeholder="流程描述（可选）"
          style="width: 250px"
        />
        <a-input
          v-model:value="templateForm.problemSymptom"
          placeholder="问题现象（可选）"
          style="width: 200px"
        />
      </div>
      <div class="toolbar-right">
        <span class="save-status" v-if="saveStatus">{{ saveStatus }}</span>
        <a-button type="primary" @click="handleSave" :loading="saving">
          <template #icon><save-outlined /></template>
          保存
        </a-button>
        <a-button @click="handleCancel">取消</a-button>
      </div>
    </div>

    <div class="editor-main">
      <!-- Left Panel: Node Types -->
      <div class="node-panel">
        <h3><appstore-outlined /> 节点类型</h3>
        <p class="panel-hint">拖拽节点到右侧画布</p>
        <div
          v-for="type in nodeTypes"
          :key="type.type"
          class="node-type-item"
          :class="{ 'dragging': draggingType === type.type }"
          draggable="true"
          @dragstart="handleDragStart($event, type)"
          @dragend="draggingType = null"
        >
          <div class="node-preview" :style="{ backgroundColor: type.color }">
            <span class="preview-icon">{{ type.icon }}</span>
          </div>
          <div class="node-info">
            <span class="node-label">{{ type.label }}</span>
            <span class="node-desc">{{ type.description }}</span>
          </div>
        </div>

        <a-divider />

        <h3><api-outlined /> 操作</h3>
        <div class="action-buttons">
          <a-button block @click="clearCanvas" :disabled="nodes.length === 0">
            <template #icon><delete-outlined /></template>
            清空画布
          </a-button>
          <a-button block @click="autoLayout" :disabled="nodes.length === 0" style="margin-top: 8px">
            <template #icon><node-index-outlined /></template>
            自动排列
          </a-button>
        </div>

        <a-divider />

        <div class="shortcuts-hint">
          <h4><question-circle-outlined /> 快捷操作</h4>
          <ul>
            <li><kbd>点击节点</kbd> - 选中/配置</li>
            <li><kbd>拖拽节点</kbd> - 移动位置</li>
            <li><kbd>双击画布</kbd> - 取消选中</li>
            <li><kbd>Delete</kbd> - 删除选中节点</li>
          </ul>
        </div>
      </div>

      <!-- Canvas Area -->
      <div
        ref="canvasRef"
        class="flow-canvas"
        :class="{ 'edge-mode': edgeMode }"
        @dragover.prevent
        @drop="handleDrop"
        @click="handleCanvasClick"
        @dblclick="handleCanvasDblClick"
        @keydown="handleKeyDown"
        tabindex="0"
      >
        <!-- Drop indicator -->
        <div class="drop-hint" v-if="isDragOver">
          <plus-circle-outlined class="drop-icon" />
          <span>松开鼠标添加节点</span>
        </div>

        <!-- SVG Edges Layer -->
        <svg class="edges-layer" ref="svgRef">
          <defs>
            <marker id="arrowhead" markerWidth="10" markerHeight="7" refX="9" refY="3.5" orient="auto">
              <polygon points="0 0, 10 3.5, 0 7" fill="#1890ff" />
            </marker>
          </defs>
          <g v-for="edge in edges" :key="edge.id" class="edge-group" @click.stop="selectEdge(edge)">
            <line
              :x1="getNodeCenter(edge.source)?.x || 0"
              :y1="getNodeCenter(edge.source)?.y || 0"
              :x2="getNodeCenter(edge.target)?.x || 0"
              :y2="getNodeCenter(edge.target)?.y || 0"
              :stroke="selectedEdge?.id === edge.id ? '#1890ff' : '#999'"
              stroke-width="2"
              :marker-end="selectedEdge?.id === edge.id ? 'url(#arrowhead)' : ''"
              class="edge-line"
            />
          </g>
        </svg>

        <!-- Edge Creation Preview Line -->
        <svg class="edge-preview-layer" v-if="edgeMode && edgeStartNode">
          <line
            :x1="getNodeCenter(edgeStartNode.id)?.x || 0"
            :y1="getNodeCenter(edgeStartNode.id)?.y || 0"
            :x2="mousePos.x"
            :y2="mousePos.y"
            stroke="#1890ff"
            stroke-width="2"
            stroke-dasharray="5,5"
            marker-end="url(#arrowhead)"
          />
        </svg>

        <!-- Flow Nodes -->
        <div
          v-for="node in nodes"
          :key="node.id"
          class="flow-node"
          :class="[
            `node-${node.type.toLowerCase()}`,
            { selected: selectedNode?.id === node.id, 'edge-source': edgeStartNode?.id === node.id }
          ]"
          :style="{ left: node.x + 'px', top: node.y + 'px' }"
          @click.stop="handleNodeClick(node)"
          @mousedown="startDrag($event, node)"
        >
          <!-- Connection Points -->
          <div class="connection-point input-point" v-if="node.type !== 'START'" title="输入连接点"></div>
          <div class="connection-point output-point" v-if="node.type !== 'END'" title="输出连接点"></div>

          <div class="node-header" :style="{ backgroundColor: getNodeColor(node.type) }">
            <span class="node-type-icon">{{ getNodeIcon(node.type) }}</span>
            <span class="node-name">{{ node.name }}</span>
          </div>
          <div class="node-body" v-if="node.description">
            {{ node.description }}
          </div>
          <div class="delete-btn" @click.stop="deleteNode(node)" title="删除节点">
            <close-outlined />
          </div>
        </div>

        <!-- Empty State -->
        <div class="empty-state" v-if="nodes.length === 0">
          <inbox-outlined class="empty-icon" />
          <p>从左侧拖拽节点到这里开始创建流程</p>
        </div>

        <!-- Edge Mode Indicator -->
        <div class="edge-mode-indicator" v-if="edgeMode">
          <span v-if="!edgeStartNode">点击起始节点开始连线</span>
          <span v-else>点击目标节点完成连线，或按 <kbd>Esc</kbd> 取消</span>
        </div>
      </div>

      <!-- Right Panel: Node Configuration & Edge Tools -->
      <div class="config-panel" v-if="selectedNode || selectedEdge || !edgeMode">
        <!-- Node Configuration -->
        <template v-if="selectedNode">
          <div class="panel-header">
            <h3><setting-outlined /> 节点配置</h3>
            <a-tag :color="getNodeColor(selectedNode.type)">{{ getNodeTypeName(selectedNode.type) }}</a-tag>
          </div>

          <a-form layout="vertical" class="config-form">
            <a-form-item label="节点名称" required>
              <a-input v-model:value="selectedNode.name" placeholder="输入节点名称" />
            </a-form-item>

            <a-form-item label="节点描述">
              <a-textarea
                v-model:value="selectedNode.description"
                :rows="2"
                placeholder="描述此节点的作用"
              />
            </a-form-item>

            <a-form-item v-if="selectedNode.type === 'TASK'" label="数据源">
              <a-select v-model:value="selectedNode.dataSource" placeholder="选择数据源">
                <a-select-option value="PROMETHEUS">Prometheus (指标)</a-select-option>
                <a-select-option value="LOG_SYSTEM">日志系统</a-select-option>
                <a-select-option value="CUSTOM">自定义 API</a-select-option>
              </a-select>
            </a-form-item>

            <a-form-item v-if="selectedNode.type === 'TASK'" label="API 配置">
              <a-textarea
                v-model:value="apiConfigStr"
                :rows="6"
                placeholder='{"url": "http://api/example", "method": "GET"}'
                @blur="updateApiConfig"
                class="code-textarea"
              />
            </a-form-item>

            <a-form-item v-if="selectedNode.type === 'CONDITION'" label="条件配置">
              <a-textarea
                v-model:value="conditionConfigStr"
                :rows="4"
                placeholder='{"field": "value", "operator": ">", "threshold": 80}'
                @blur="updateConditionConfig"
                class="code-textarea"
              />
            </a-form-item>

            <a-form-item label="定位经验">
              <a-textarea
                v-model:value="selectedNode.experience"
                :rows="4"
                placeholder="输入问题定位的经验和注意事项"
              />
            </a-form-item>
          </a-form>
        </template>

        <!-- Edge Configuration -->
        <template v-else-if="selectedEdge">
          <div class="panel-header">
            <h3><swap-right-outlined /> 连线配置</h3>
          </div>

          <a-form layout="vertical" class="config-form">
            <a-form-item label="连线标签">
              <a-input
                v-model:value="selectedEdge.label"
                placeholder="可选：添加连线说明"
              />
            </a-form-item>
            <a-form-item>
              <a-button danger block @click="deleteEdge(selectedEdge)">
                <template #icon><delete-outlined /></template>
                删除连线
              </a-button>
            </a-form-item>
          </a-form>
        </template>

        <!-- Default Panel -->
        <template v-else>
          <div class="panel-header">
            <h3><info-circle-outlined /> 流程信息</h3>
          </div>

          <div class="flow-stats">
            <div class="stat-item">
              <span class="stat-label">节点数量</span>
              <span class="stat-value">{{ nodes.length }}</span>
            </div>
            <div class="stat-item">
              <span class="stat-label">连线数量</span>
              <span class="stat-value">{{ edges.length }}</span>
            </div>
          </div>

          <a-divider />

          <h4>添加连线</h4>
          <a-button
            block
            :type="edgeMode ? 'primary' : 'default'"
            @click="toggleEdgeMode"
          >
            <template #icon><swap-right-outlined /></template>
            {{ edgeMode ? '取消连线模式' : '开始连线' }}
          </a-button>
          <p class="hint" v-if="edgeMode">
            依次点击两个节点完成连线
          </p>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  SaveOutlined,
  DeleteOutlined,
  AppstoreOutlined,
  ApiOutlined,
  NodeIndexOutlined,
  SettingOutlined,
  InfoCircleOutlined,
  QuestionCircleOutlined,
  InboxOutlined,
  CloseOutlined,
  SwapRightOutlined,
  PlusCircleOutlined
} from '@ant-design/icons-vue'
import { getTemplate, createTemplate, updateTemplate } from '@/api/template'

const route = useRoute()
const router = useRouter()

const templateId = route.name === 'template-create' ? null : route.params.id as string
const isEdit = !!templateId

const nodeTypes = [
  { type: 'START', label: '开始', color: '#52c41a', icon: '▶', description: '流程起点' },
  { type: 'END', label: '结束', color: '#ff4d4f', icon: '■', description: '流程终点' },
  { type: 'TASK', label: '任务', color: '#1890ff', icon: '☐', description: '执行任务' },
  { type: 'CONDITION', label: '条件', color: '#faad14', icon: '◇', description: '条件判断' }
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
const selectedEdge = ref<any>(null)
const nodes = ref<any[]>([])
const edges = ref<any[]>([])
const edgeMode = ref(false)
const edgeStartNode = ref<any>(null)
const apiConfigStr = ref('')
const conditionConfigStr = ref('')
const draggingType = ref<string | null>(null)
const isDragOver = ref(false)
const mousePos = ref({ x: 0, y: 0 })
const saving = ref(false)
const saveStatus = ref('')
const showValidation = ref(false)

// Dragging state for nodes
const draggingNode = ref<any>(null)
const dragOffset = ref({ x: 0, y: 0 })

const getNodeColor = (type: string) => {
  return nodeTypes.find(n => n.type === type)?.color || '#999'
}

const getNodeIcon = (type: string) => {
  return nodeTypes.find(n => n.type === type)?.icon || '○'
}

const getNodeTypeName = (type: string) => {
  return nodeTypes.find(n => n.type === type)?.label || type
}

const getNodeCenter = (nodeId: string) => {
  const node = nodes.value.find(n => n.id === nodeId)
  if (!node) return null
  return {
    x: node.x + 60,
    y: node.y + 30
  }
}

const handleDragStart = (event: DragEvent, type: any) => {
  event.dataTransfer!.setData('nodeType', JSON.stringify(type))
  draggingType.value = type.type
}

const handleDrop = (event: DragEvent) => {
  isDragOver.value = false
  const data = event.dataTransfer!.getData('nodeType')
  if (!data || !canvasRef.value) return

  const type = JSON.parse(data)
  const rect = canvasRef.value.getBoundingClientRect()
  const x = event.clientX - rect.left - 60
  const y = event.clientY - rect.top - 30

  const id = `node_${Date.now()}`
  const node = {
    id,
    type: type.type,
    name: type.label,
    x: Math.max(20, Math.min(x, rect.width - 140)),
    y: Math.max(20, Math.min(y, rect.height - 80)),
    description: '',
    dataSource: '',
    apiConfig: {},
    conditionConfig: {},
    experience: ''
  }
  nodes.value.push(node)
  selectedNode.value = node
  selectedEdge.value = null
  apiConfigStr.value = ''
  conditionConfigStr.value = ''
}

const handleNodeClick = (node: any) => {
  if (edgeMode.value) {
    if (!edgeStartNode.value) {
      edgeStartNode.value = node
      message.info('请点击目标节点完成连线')
    } else if (edgeStartNode.value.id !== node.id) {
      // Check if edge already exists
      const exists = edges.value.some(e =>
        e.source === edgeStartNode.value.id && e.target === node.id
      )
      if (!exists) {
        const edge = {
          id: `edge_${Date.now()}`,
          source: edgeStartNode.value.id,
          target: node.id,
          label: ''
        }
        edges.value.push(edge)
        message.success('连线已添加')
      } else {
        message.warning('该连线已存在')
      }
      edgeStartNode.value = null
    }
  } else {
    selectedNode.value = node
    selectedEdge.value = null
    apiConfigStr.value = node.apiConfig ? JSON.stringify(node.apiConfig, null, 2) : ''
    conditionConfigStr.value = node.conditionConfig ? JSON.stringify(node.conditionConfig, null, 2) : ''
  }
}

const selectEdge = (edge: any) => {
  if (!edgeMode.value) {
    selectedEdge.value = edge
    selectedNode.value = null
  }
}

const handleCanvasClick = () => {
  if (!edgeMode.value) {
    selectedNode.value = null
    selectedEdge.value = null
  }
}

const handleCanvasDblClick = () => {
  edgeMode.value = false
  edgeStartNode.value = null
}

const handleKeyDown = (e: KeyboardEvent) => {
  if (e.key === 'Escape') {
    edgeMode.value = false
    edgeStartNode.value = null
  } else if (e.key === 'Delete' && selectedNode.value) {
    deleteNode(selectedNode.value)
  } else if (e.key === 'Delete' && selectedEdge.value) {
    deleteEdge(selectedEdge.value)
  }
}

const deleteNode = (node: any) => {
  const nodeIndex = nodes.value.findIndex(n => n.id === node.id)
  if (nodeIndex > -1) {
    nodes.value.splice(nodeIndex, 1)
  }
  edges.value = edges.value.filter(e => e.source !== node.id && e.target !== node.id)
  if (selectedNode.value?.id === node.id) {
    selectedNode.value = null
  }
  message.success('节点已删除')
}

const deleteEdge = (edge: any) => {
  const index = edges.value.findIndex(e => e.id === edge.id)
  if (index > -1) {
    edges.value.splice(index, 1)
  }
  if (selectedEdge.value?.id === edge.id) {
    selectedEdge.value = null
  }
  message.success('连线已删除')
}

const toggleEdgeMode = () => {
  edgeMode.value = !edgeMode.value
  edgeStartNode.value = null
  if (edgeMode.value) {
    message.info('连线模式已开启，点击起始节点')
  }
}

const clearCanvas = () => {
  nodes.value = []
  edges.value = []
  selectedNode.value = null
  selectedEdge.value = null
  message.success('画布已清空')
}

const autoLayout = () => {
  if (nodes.value.length === 0) return

  const startY = 100
  const spacing = 150
  const centerX = 400

  nodes.value.forEach((node, index) => {
    node.x = centerX - 60
    node.y = startY + index * spacing
  })

  message.success('节点已自动排列')
}

const startDrag = (event: MouseEvent, node: any) => {
  if (edgeMode.value) return

  draggingNode.value = node
  const nodeEl = (event.target as HTMLElement).closest('.flow-node') as HTMLElement
  const rect = nodeEl?.getBoundingClientRect()
  if (rect) {
    dragOffset.value = {
      x: event.clientX - rect.left,
      y: event.clientY - rect.top
    }
  }

  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', stopDrag)
}

const onDrag = (event: MouseEvent) => {
  if (!draggingNode.value || !canvasRef.value) return

  const rect = canvasRef.value.getBoundingClientRect()
  const x = event.clientX - rect.left - dragOffset.value.x
  const y = event.clientY - rect.top - dragOffset.value.y

  draggingNode.value.x = Math.max(20, Math.min(x, rect.width - 140))
  draggingNode.value.y = Math.max(20, Math.min(y, rect.height - 80))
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
      message.error('API配置 JSON 格式错误')
    }
  }
}

const updateConditionConfig = () => {
  if (selectedNode.value && conditionConfigStr.value) {
    try {
      selectedNode.value.conditionConfig = JSON.parse(conditionConfigStr.value)
    } catch (e) {
      message.error('条件配置 JSON 格式错误')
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
    saveStatus.value = '已加载'
    setTimeout(() => saveStatus.value = '', 2000)
  } catch (error) {
    message.error('加载流程失败')
    router.push('/templates')
  }
}

const handleSave = async () => {
  showValidation.value = true

  if (!templateForm.name) {
    message.error('请输入流程名称')
    return
  }

  saving.value = true
  saveStatus.value = '保存中...'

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
      positionY: n.y || 0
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
    saveStatus.value = '已保存'
    saving.value = false
    // Navigate after saving
    router.push('/templates')
  } catch (error) {
    message.error('保存失败')
    saveStatus.value = '保存失败'
    saving.value = false
  }
}

const handleCancel = () => {
  router.push('/templates')
}

// Track mouse position for edge preview
const updateMousePos = (e: MouseEvent) => {
  if (canvasRef.value) {
    const rect = canvasRef.value.getBoundingClientRect()
    mousePos.value = {
      x: e.clientX - rect.left,
      y: e.clientY - rect.top
    }
  }
}

// Track drag over state
const handleDragOver = () => {
  isDragOver.value = true
}

const handleDragLeave = () => {
  isDragOver.value = false
}

onMounted(() => {
  loadTemplate()
  canvasRef.value?.addEventListener('mousemove', updateMousePos)
  canvasRef.value?.addEventListener('dragover', handleDragOver)
  canvasRef.value?.addEventListener('dragleave', handleDragLeave)
  canvasRef.value?.focus()
})

onUnmounted(() => {
  canvasRef.value?.removeEventListener('mousemove', updateMousePos)
  canvasRef.value?.removeEventListener('dragover', handleDragOver)
  canvasRef.value?.removeEventListener('dragleave', handleDragLeave)
})
</script>

<style scoped>
.editor-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f0f2f5;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 24px;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  z-index: 10;
}

.toolbar-left, .toolbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.save-status {
  font-size: 12px;
  color: #52c41a;
  padding: 4px 8px;
  background: #f6ffed;
  border-radius: 4px;
}

.editor-main {
  display: flex;
  flex: 1;
  overflow: hidden;
}

/* Node Panel Styles */
.node-panel {
  width: 240px;
  padding: 16px;
  background: #fff;
  border-right: 1px solid #e8e8e8;
  overflow-y: auto;
}

.node-panel h3 {
  margin: 0 0 8px 0;
  font-size: 14px;
  color: #333;
  display: flex;
  align-items: center;
  gap: 8px;
}

.panel-hint {
  font-size: 12px;
  color: #999;
  margin-bottom: 12px;
}

.node-type-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  margin-bottom: 8px;
  background: #fafafa;
  border: 2px solid transparent;
  border-radius: 8px;
  cursor: grab;
  transition: all 0.2s;
}

.node-type-item:hover {
  background: #fff;
  border-color: #1890ff;
  box-shadow: 0 4px 12px rgba(24, 144, 255, 0.15);
  transform: translateY(-2px);
}

.node-type-item.dragging {
  opacity: 0.5;
  border-color: #1890ff;
}

.node-preview {
  width: 36px;
  height: 36px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 16px;
  flex-shrink: 0;
}

.node-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.node-label {
  font-size: 13px;
  font-weight: 500;
  color: #333;
}

.node-desc {
  font-size: 11px;
  color: #999;
}

.action-buttons {
  margin-top: 8px;
}

.shortcuts-hint h4 {
  font-size: 12px;
  color: #666;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.shortcuts-hint ul {
  list-style: none;
  padding: 0;
  margin: 0;
}

.shortcuts-hint li {
  font-size: 11px;
  color: #888;
  margin-bottom: 4px;
}

.shortcuts-hint kbd {
  background: #f5f5f5;
  border: 1px solid #d9d9d9;
  border-radius: 3px;
  padding: 1px 4px;
  font-size: 10px;
  font-family: monospace;
}

/* Canvas Styles */
.flow-canvas {
  flex: 1;
  background: #f5f5f5;
  background-image:
    linear-gradient(rgba(0,0,0,0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0,0,0,0.03) 1px, transparent 1px);
  background-size: 20px 20px;
  position: relative;
  overflow: hidden;
  outline: none;
}

.flow-canvas.edge-mode {
  cursor: crosshair;
}

.drop-hint {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: #1890ff;
  font-size: 16px;
  pointer-events: none;
  z-index: 5;
}

.drop-icon {
  font-size: 48px;
  opacity: 0.5;
}

.empty-state {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
  color: #bfbfbf;
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
}

.empty-state p {
  margin: 0;
  font-size: 14px;
}

.edge-mode-indicator {
  position: absolute;
  bottom: 16px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(24, 144, 255, 0.9);
  color: #fff;
  padding: 8px 16px;
  border-radius: 20px;
  font-size: 13px;
  z-index: 10;
}

.edge-mode-indicator kbd {
  background: rgba(255,255,255,0.2);
  padding: 2px 6px;
  border-radius: 3px;
  margin: 0 2px;
}

.edges-layer, .edge-preview-layer {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}

.edge-group {
  pointer-events: stroke;
  cursor: pointer;
}

.edge-line {
  pointer-events: stroke;
}

/* Flow Node Styles */
.flow-node {
  position: absolute;
  width: 120px;
  background: #fff;
  border: 2px solid #d9d9d9;
  border-radius: 8px;
  cursor: move;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  transition: box-shadow 0.2s, border-color 0.2s, transform 0.1s;
  z-index: 1;
}

.flow-node:hover {
  box-shadow: 0 4px 16px rgba(0,0,0,0.15);
  transform: translateY(-1px);
}

.flow-node.selected {
  border-color: #1890ff;
  box-shadow: 0 0 0 3px rgba(24, 144, 255, 0.2), 0 4px 16px rgba(0,0,0,0.15);
  z-index: 2;
}

.flow-node.edge-source {
  border-color: #52c41a;
  box-shadow: 0 0 0 3px rgba(82, 196, 26, 0.3);
}

.node-header {
  padding: 10px 12px;
  border-radius: 6px 6px 0 0;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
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
  padding: 8px 12px;
  font-size: 11px;
  color: #666;
  max-height: 40px;
  overflow: hidden;
  border-top: 1px solid #f0f0f0;
}

.node-start { border-color: #52c41a; }
.node-end { border-color: #ff4d4f; }
.node-task { border-color: #1890ff; }
.node-condition { border-color: #faad14; }

/* Connection Points */
.connection-point {
  position: absolute;
  width: 12px;
  height: 12px;
  background: #fff;
  border: 2px solid #1890ff;
  border-radius: 50%;
  opacity: 0;
  transition: opacity 0.2s, transform 0.2s;
  z-index: 3;
}

.flow-node:hover .connection-point {
  opacity: 1;
}

.connection-point:hover {
  transform: scale(1.3);
  background: #1890ff;
}

.input-point {
  top: 50%;
  left: -6px;
  transform: translateY(-50%);
}

.output-point {
  top: 50%;
  right: -6px;
  transform: translateY(-50%);
}

.flow-node:hover .input-point { transform: translateY(-50%); }
.flow-node:hover .output-point { transform: translateY(-50%); }
.connection-point:hover.input-point { transform: translateY(-50%) scale(1.3); }
.connection-point:hover.output-point { transform: translateY(-50%) scale(1.3); }

/* Delete Button */
.delete-btn {
  position: absolute;
  top: -8px;
  right: -8px;
  width: 20px;
  height: 20px;
  background: #ff4d4f;
  color: #fff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.2s, transform 0.2s;
  z-index: 4;
}

.flow-node:hover .delete-btn {
  opacity: 1;
}

.delete-btn:hover {
  transform: scale(1.2);
  background: #ff7875;
}

/* Config Panel Styles */
.config-panel {
  width: 320px;
  padding: 16px;
  background: #fff;
  border-left: 1px solid #e8e8e8;
  overflow-y: auto;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.panel-header h3 {
  margin: 0;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.config-form {
  margin-top: 16px;
}

.code-textarea {
  font-family: 'Monaco', 'Menlo', monospace;
  font-size: 12px;
}

.flow-stats {
  display: flex;
  gap: 16px;
  margin-top: 12px;
}

.stat-item {
  flex: 1;
  text-align: center;
  padding: 12px;
  background: #fafafa;
  border-radius: 8px;
}

.stat-label {
  display: block;
  font-size: 12px;
  color: #999;
  margin-bottom: 4px;
}

.stat-value {
  display: block;
  font-size: 24px;
  font-weight: 600;
  color: #1890ff;
}

.hint {
  font-size: 12px;
  color: #999;
  margin-top: 8px;
  text-align: center;
}

/* Ant Design Overrides */
:deep(.ant-divider) {
  margin: 16px 0;
}

:deep(.ant-form-item) {
  margin-bottom: 16px;
}

:deep(.ant-form-item-label > label) {
  font-size: 12px;
  color: #666;
}
</style>

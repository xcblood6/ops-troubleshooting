export interface NodeType {
  type: 'START' | 'END' | 'TASK' | 'CONDITION'
  label: string
  color: string
  icon: string
}

export interface FlowTemplate {
  id: number
  name: string
  description: string
  category: string
  problemSymptom: string
  graphData: any
  status: number
  nodes: FlowNode[]
  createTime: string
  updateTime: string
}

export interface FlowNode {
  id: number
  nodeKey: string
  nodeType: NodeType
  name: string
  description: string
  dataSource: string
  apiConfig: any
  conditionConfig: any
  experience: string
  positionX: number
  positionY: number
}

export interface TemplateCreateRequest {
  name: string
  description: string
  category: string
  problemSymptom: string
  graphData: any
  nodes: NodeRequest[]
}

export interface NodeRequest {
  id?: number
  nodeKey: string
  nodeType: NodeType
  name: string
  description: string
  dataSource: string
  apiConfig: any
  conditionConfig: any
  experience: string
  positionX: number
  positionY: number
}

export interface TemplateExport {
  version: string
  exportTime: string
  template: {
    name: string
    description: string
    category: string
    problemSymptom: string
  }
  nodes: FlowNode[]
  graphData: any
}

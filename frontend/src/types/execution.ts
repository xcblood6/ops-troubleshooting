export interface ExecutionRequest {
  templateId: number
  timeRangeStart: string
  timeRangeEnd: string
  params: Record<string, any>
}

export interface Execution {
  id: number
  templateId: number
  templateName: string
  status: string
  timeRangeStart: string
  timeRangeEnd: string
  inputParams: Record<string, any>
  startTime: string
  endTime: string
  errorMessage: string
  nodeExecutions: NodeExecution[]
}

export interface NodeExecution {
  id: number
  executionId: number
  nodeId: number
  nodeKey: string
  nodeName: string
  nodeType: string
  experience: string
  status: string
  resultData: any
  errorMessage: string
  startTime: string
  endTime: string
}

export interface ExecutionListParams {
  page?: number
  size?: number
  templateId?: number
  status?: string
}

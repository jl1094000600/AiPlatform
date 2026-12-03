<template>
  <div class="workflow-canvas-wrap" @drop.prevent="onDrop" @dragover.prevent>
    <VueFlow
      v-model:nodes="flowNodes"
      v-model:edges="flowEdges"
      :default-viewport="{ zoom: 1 }"
      :min-zoom="0.2"
      :max-zoom="2"
      fit-view-on-init
      @node-click="onNodeClick"
      @nodes-change="onNodesChange"
      @connect="onConnect"
      @pane-click="onPaneClick"
      @edge-click="onEdgeClick"
      @move="onMove"
    >
      <template #node-workflow="props">
        <div
          class="wf-node"
          :class="[props.data.type?.toLowerCase(), { selected: props.selected }]"
        >
          <!-- START only sources, END only accepts; both handles would let users
               draw END-&gt;START edges that the definition validator rejects. -->
          <Handle v-if="props.data.type !== 'START'" type="target" :position="Position.Top" />
          <div class="wf-node-icon" aria-hidden="true"><component :is="iconOf(props.data.type)" /></div>
          <div class="wf-node-label">{{ props.data.label }}</div>
          <div class="wf-node-type">{{ props.data.type }}</div>
          <Handle v-if="props.data.type !== 'END'" type="source" :position="Position.Bottom" />
        </div>
      </template>
    </VueFlow>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { VueFlow, Handle, Position, useVueFlow } from '@vue-flow/core'
import { applyWorkflowPositionChanges, createDroppedWorkflowNode } from '../utils/workflowCanvas.js'
import '@vue-flow/core/dist/style.css'
import '@vue-flow/core/dist/theme-default.css'

const props = defineProps({
  nodes: { type: Array, default: () => [] },
  edges: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:nodes', 'update:edges', 'select-node', 'select-edge', 'clear-selection', 'viewport-change'])
const { screenToFlowCoordinate } = useVueFlow()

const flowNodes = computed({
  get: () => props.nodes.map(node => ({
    id: String(node.id),
    type: 'workflow',
    position: { x: Number(node.x) || 0, y: Number(node.y) || 0 },
    data: { ...node }
  })),
  set: (value) => {
    emit('update:nodes', value.map(item => ({
      ...item.data,
      id: item.id,
      x: Math.round(item.position.x),
      y: Math.round(item.position.y)
    })))
  }
})

const flowEdges = computed({
  get: () => props.edges.map((edge, index) => ({
    id: edge.id || `e-${edge.source}-${edge.target}-${index}`,
    source: String(edge.source),
    target: String(edge.target),
    label: edge.condition || '',
    data: { ...edge }
  })),
  set: (value) => {
    emit('update:edges', value.map(item => ({
      ...item.data,
      source: item.source,
      target: item.target
    })))
  }
})

const iconOf = (type) => ({ START: 'VideoPlay', AGENT: 'Cpu', CONDITION: 'Switch', PARALLEL: 'Connection', END: 'CircleCheck' }[type] || 'QuestionFilled')

const onNodeClick = ({ node }) => {
  const source = props.nodes.find(item => String(item.id) === String(node.id))
  if (source) emit('select-node', source)
}

const onNodesChange = (changes) => {
  // Dragging a selection and keyboard nudges both emit position changes for every affected node.
  const nodes = applyWorkflowPositionChanges(props.nodes, changes)
  if (nodes !== props.nodes) emit('update:nodes', nodes)
}

const onConnect = (params) => {
  let source = String(params.source)
  let target = String(params.target)
  if (!source || !target || source === target) return

  const nodeType = (id) => props.nodes.find(item => String(item.id) === id)?.type
  const sourceType = nodeType(source)
  const targetType = nodeType(target)

  // Users often drag from whichever handle is nearest. Normalize so the edge
  // always flows forward: END can never be a source, START can never be a target.
  if (sourceType === 'END' && targetType === 'START') {
    // A lone START-&gt;END pair drawn backwards.
    const swap = source
    source = target
    target = swap
  } else if (sourceType === 'END' || targetType === 'START') {
    // END as a source, or START as a target, means the user dragged the wrong way.
    // Flip only when the flipped direction is legal.
    if (nodeType(target) !== 'END' && nodeType(source) !== 'START') {
      const swap = source
      source = target
      target = swap
    } else {
      return
    }
  }

  if (props.edges.some(edge => String(edge.source) === source && String(edge.target) === target)) return
  emit('update:edges', [...props.edges, { source, target }])
}

const onEdgeClick = ({ edge }) => {
  const source = props.edges.find(item =>
    String(item.source) === String(edge.source) && String(item.target) === String(edge.target))
  if (source) emit('select-edge', source)
}

const onPaneClick = () => emit('clear-selection')

const onMove = (params) => {
  const viewport = params?.viewport || params
  if (!viewport) return
  emit('viewport-change', {
    x: Number(viewport.x) || 0,
    y: Number(viewport.y) || 0,
    zoom: Number(viewport.zoom) || 1
  })
}

const onDrop = (event) => {
  const raw = event.dataTransfer?.getData('application/workflow-node')
  if (!raw) return
  let payload
  try {
    payload = JSON.parse(raw)
  } catch {
    return
  }
  const node = createDroppedWorkflowNode(payload, { x: event.clientX, y: event.clientY }, screenToFlowCoordinate, props.nodes)
  if (node) emit('update:nodes', [...props.nodes, node])
}
</script>

<style scoped>
.workflow-canvas-wrap {
  width: 100%;
  height: 100%;
  min-height: 420px;
  border-radius: var(--radius-panel);
  overflow: hidden;
  background-color: var(--bg-base);
  background-image: radial-gradient(rgba(0, 0, 0, 0.08) 1px, transparent 1px);
  background-size: 20px 20px;
}

.wf-node {
  min-width: 132px;
  padding: 12px 14px 10px;
  border-radius: 12px;
  border: 1px solid var(--border-color);
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: saturate(180%) blur(12px);
  -webkit-backdrop-filter: saturate(180%) blur(12px);
  color: var(--text-primary);
  font-size: 12px;
  text-align: center;
  box-shadow: var(--shadow-panel);
  transition: border-color var(--transition-fast), box-shadow var(--transition-fast), transform var(--transition-fast);
}

.wf-node:hover {
  box-shadow: var(--shadow-panel-hover);
}

.wf-node.selected {
  border-color: var(--accent-cyan);
  box-shadow: var(--focus-ring), var(--shadow-panel);
}

.wf-node.start {
  border-color: rgba(36, 138, 61, 0.35);
}

.wf-node.end {
  border-color: rgba(215, 0, 21, 0.35);
}

.wf-node.condition {
  border-color: rgba(255, 149, 0, 0.45);
}

.wf-node-icon {
  font-size: 16px;
  line-height: 1.2;
  color: var(--accent-cyan);
}

.wf-node.start .wf-node-icon { color: var(--accent-green); }
.wf-node.end .wf-node-icon { color: var(--accent-red); }
.wf-node.condition .wf-node-icon { color: var(--accent-orange); }

.wf-node-label {
  font-weight: 600;
  letter-spacing: -0.01em;
  margin: 4px 0 2px;
  word-break: break-all;
}

.wf-node-type {
  color: var(--text-muted);
  font-size: 10px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

:deep(.vue-flow__handle) {
  width: 9px;
  height: 9px;
  background: var(--accent-cyan);
  border: 2px solid #ffffff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.16);
}

:deep(.vue-flow__edge-path) {
  stroke: var(--accent-cyan);
  stroke-width: 1.75;
}

:deep(.vue-flow__controls) {
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid var(--border-color);
  box-shadow: var(--shadow-panel);
}

:deep(.vue-flow__controls-button) {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: var(--glass-blur);
  border-bottom: 1px solid var(--border-color);
  fill: var(--text-secondary);
}

:deep(.vue-flow__controls-button:hover) {
  background: var(--bg-secondary);
  fill: var(--text-primary);
}
</style>

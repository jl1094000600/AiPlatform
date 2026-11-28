import assert from 'node:assert/strict'
import test from 'node:test'
import * as workflowHelpers from '../utils/workflowCanvas.js'
import { mountSetup, response, deferred } from './helpers/sfcHarness.js'

// User journeys through the actual editor handlers; browser mouse/visual checks have separate evidence.
const file = new URL('../views/WorkflowEditor.vue', import.meta.url)
const bindings = ['editWorkflow', 'viewExecutions', 'createNewWorkflow', 'saveWorkflow', 'publishVersion',
  'workflowNodes', 'workflowEdges', 'workflowVariables', 'currentWorkflow', 'selectedNode', 'selectedEdge',
  'connectionSourceId', 'showEditor', 'onCanvasNodesUpdate', 'onCanvasEdgesUpdate',
  'executions', 'executionDisplayNo']

function document(id) {
  const prefix = id === 1 ? 'A' : 'B'
  return { id, workflowName: `${prefix}编排`, workflowCode: `UAT_${prefix}`, triggerType: 'MANUAL', status: 0,
    workflowDefinition: JSON.stringify({ schemaVersion: 1, nodes: [
      { id: 'start', type: 'START', label: `${prefix}专属开始` },
      { id: 'end', type: 'END', label: '结束' }
    ], edges: [{ source: 'start', target: 'end' }] }),
    layoutJson: JSON.stringify({ nodes: [{ id: 'start', x: 80, y: 100 }, { id: 'end', x: 320, y: 220 }] }) }
}

function editor(t, overrides = {}) {
  const documents = new Map([[1, document(1)], [2, document(2)]])
  const calls = [], messages = []
  const implementations = {
    getWorkflow: id => response(structuredClone(documents.get(id))),
    getWorkflows: () => response([...documents.values()]),
    getWorkflowExecutions: () => response([]),
    getWorkflowVersions: () => response([]),
    updateWorkflow: (id, data) => { documents.set(id, structuredClone({ ...data, id })); return response(data) },
    publishWorkflowVersion: () => response({ id: 10, versionNo: 1 }),
    ...overrides
  }
  const api = new Proxy({}, { get(_, method) { return async (...args) => {
    calls.push({ method, args })
    return implementations[method] ? implementations[method](...args) : response([])
  } } })
  const harness = mountSetup(file, bindings, { ...workflowHelpers, api, hasPermission: () => true,
    ElMessage: { warning: x => messages.push(x), error: x => messages.push(x), success: x => messages.push(x) },
    ElMessageBox: { confirm: async () => {} } })
  t.after(harness.close)
  return { ...harness, calls, messages }
}

test('WF-U01 edit B then view A history must never publish B nodes into A', async t => {
  const h = editor(t)
  await h.state.editWorkflow({ id: 2 })
  await h.state.viewExecutions({ id: 1, workflowName: 'A编排' })
  assert.equal(h.state.currentWorkflow.value.id, 1)
  await h.state.publishVersion()
  const writes = h.calls.filter(c => c.method === 'publishWorkflowVersion')
  assert.ok(writes.every(c => c.args[0] !== 1 || !c.args[1].definitionJson.includes('B专属开始')),
    'Opening history must load the matching definition or prevent publishing from that view')
})

test('WF-U02 new workflow and canvas updates clear the old graph and selection', async t => {
  const h = editor(t)
  await h.state.editWorkflow({ id: 1 })
  h.state.selectedNode.value = h.state.workflowNodes.value[0]
  h.state.selectedEdge.value = h.state.workflowEdges.value[0]
  h.state.connectionSourceId.value = 'start'
  h.state.createNewWorkflow()
  // The browser run confirmed Vue Flow feeds its cleared models back to the parent.
  // A setup-only harness does not render that child, so forward the same empty models.
  h.state.onCanvasNodesUpdate(h.state.workflowNodes.value)
  h.state.onCanvasEdgesUpdate(h.state.workflowEdges.value)
  assert.equal(h.state.selectedNode.value, null, 'An empty new canvas must not show the old node configuration')
  assert.equal(h.state.selectedEdge.value, null)
  assert.deepEqual(h.state.workflowNodes.value, [])
  assert.deepEqual(h.state.workflowEdges.value, [])
  assert.equal(h.state.currentWorkflow.value.id, undefined)
})

test('WF-U03 a late A response cannot replace the B editor the user opened next', async t => {
  const pending = deferred()
  const h = editor(t, { getWorkflow: id => id === 1 ? pending.promise : response(document(id)) })
  const first = h.state.editWorkflow({ id: 1 })
  await h.state.editWorkflow({ id: 2 })
  pending.resolve(response(document(1)))
  await first
  assert.equal(h.state.currentWorkflow.value.id, 2, 'The most recent user navigation must remain active')
  assert.equal(h.state.workflowNodes.value[0].label, 'B专属开始')
})

test('WF-U04 moved node positions survive save and reopen with the original configuration', async t => {
  const h = editor(t)
  await h.state.editWorkflow({ id: 1 })
  h.state.workflowNodes.value[0].x = -110
  h.state.workflowNodes.value[0].y = 65
  await h.state.saveWorkflow()
  await h.state.editWorkflow({ id: 1 })
  assert.equal(h.state.workflowNodes.value[0].x, -110)
  assert.equal(h.state.workflowNodes.value[0].y, 65)
  assert.equal(h.state.workflowNodes.value[0].label, 'A专属开始')
  assert.deepEqual(h.state.workflowEdges.value, [{ source: 'start', target: 'end' }])
})

test('WF-U05 an incomplete graph stays editable and does not issue a save request', async t => {
  const h = editor(t)
  await h.state.editWorkflow({ id: 1 })
  h.state.workflowNodes.value = [h.state.workflowNodes.value[0]]
  h.state.workflowEdges.value = []
  await h.state.saveWorkflow()
  assert.equal(h.state.showEditor.value, true)
  assert.equal(h.calls.filter(c => c.method === 'updateWorkflow').length, 0)
  assert.ok(h.messages.some(x => /END|结束/.test(x)))
})

test('WF-U06 invalid node parameters preserve the graph and explain why it cannot save', async t => {
  const h = editor(t)
  await h.state.editWorkflow({ id: 1 })
  h.state.workflowNodes.value.splice(1, 0,
    { id: 'agent', type: 'AGENT', label: '测试调用', agentId: 3, paramsText: '{invalid', inputBindings: [] })
  h.state.workflowEdges.value = [{ source: 'start', target: 'agent' }, { source: 'agent', target: 'end' }]
  await h.state.saveWorkflow()
  assert.equal(h.state.workflowNodes.value.length, 3)
  assert.equal(h.state.workflowNodes.value[1].paramsText, '{invalid')
  assert.equal(h.state.showEditor.value, true)
  assert.equal(h.calls.filter(c => c.method === 'updateWorkflow').length, 0)
  assert.ok(h.messages.some(x => /合法JSON/.test(x)))
})

test('WF-U07 execution history numbers restart per workflow instead of reusing global ids', async t => {
  const rows = [
    { id: 8, executionId: 'e8', status: 'FAILED', startTime: '2026-11-28 10:09:00' },
    { id: 7, executionId: 'e7', status: 'FAILED', startTime: '2026-11-28 10:08:00' }
  ]
  const h = editor(t, { getWorkflowExecutions: () => response(rows) })
  await h.state.editWorkflow({ id: 2 })
  assert.equal(h.state.executions.value.length, 2)
  assert.equal(h.state.executionDisplayNo(0), 2, 'the newest run keeps the highest run number')
  assert.equal(h.state.executionDisplayNo(1), 1, 'the first run of this workflow is #1 even when global ids start higher')
})

test('WF-U08 a missing workflow code is generated by the system instead of asking the user', async t => {
  const h = editor(t)
  await h.state.editWorkflow({ id: 2 })
  h.state.currentWorkflow.value.workflowCode = ''
  await h.state.saveWorkflow()
  const save = h.calls.find(c => c.method === 'updateWorkflow')
  assert.ok(save, 'save must proceed after generating the code')
  assert.match(save.args[1].workflowCode, /^WF_\d+$/, 'the code is system-generated')
  assert.ok(!h.messages.includes('请输入编排编码'), 'the user is never asked to type a code')
})

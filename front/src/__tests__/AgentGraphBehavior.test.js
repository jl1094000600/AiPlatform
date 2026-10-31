import assert from 'node:assert/strict'
import test from 'node:test'
import { mountSetup, response } from './helpers/sfcHarness.js'

function graph(t, getAgentGraph) {
  const h = mountSetup(new URL('../views/AgentGraph.vue', import.meta.url),
    ['graphData', 'statusFilter', 'getFilteredNodes', 'nodeCount', 'loadGraphData', 'graphError', 'graphLoading'], {
      api: { getAgentGraph }, window: { removeEventListener() {} }
    })
  t.after(h.close)
  return h.state
}

for (const status of ['all', 'online', 'offline', 'error']) {
  test(`GRAPH-F-${status} actual page filters status without mutating original graph`, t => {
    const state = graph(t)
    const nodes = [{ id: 1, status: 'online' }, { id: 2, status: 'offline' }, { id: 3, status: 'error' }]
    state.graphData.value = { nodes, edges: [] }
    state.statusFilter.value = status
    assert.deepEqual(state.getFilteredNodes().map(n => n.id), status === 'all' ? [1, 2, 3] : [nodes.find(n => n.status === status).id])
    assert.equal(state.nodeCount.value, status === 'all' ? 3 : 1)
    assert.equal(state.graphData.value.nodes.length, 3)
  })
}

test('GRAPH-F-load graph uses real response envelope and releases loading state', async t => {
  const state = graph(t, async () => response({ nodes: [{ id: 7, status: 'online' }], edges: [] }))
  await state.loadGraphData()
  assert.equal(state.graphData.value.nodes[0].id, 7)
  assert.equal(state.graphLoading.value, false)
  assert.equal(state.graphError.value, null)
})

test('GRAPH-F-business-error a server business error is shown without erasing prior graph', async t => {
  const state = graph(t, async () => ({ data: { code: 403, message: 'denied' } }))
  state.graphData.value = { nodes: [{ id: 1 }], edges: [] }
  await state.loadGraphData()
  assert.equal(state.graphError.value, 'denied')
  assert.equal(state.graphData.value.nodes[0].id, 1)
  assert.equal(state.graphLoading.value, false)
})

test('GRAPH-F-empty an empty successful response resets the graph', async t => {
  const state = graph(t, async () => response(null))
  state.graphData.value = { nodes: [{ id: 1 }], edges: [] }
  await state.loadGraphData()
  assert.deepEqual(state.graphData.value, { nodes: [], edges: [] })
})

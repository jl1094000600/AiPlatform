import assert from 'node:assert/strict'
import test from 'node:test'
import { readFileSync } from 'node:fs'
import { reactive, nextTick } from 'vue'
import * as assignmentHelpers from '../utils/projectAssignments.js'
import { mountSetup, response, deferred } from './helpers/sfcHarness.js'

const pageFile = new URL('../views/ProjectWarRoom.vue', import.meta.url)
const panelFile = new URL('../components/ProjectPrivateAskPanel.vue', import.meta.url)
const discussionService = readFileSync(new URL('../../../backend/src/main/java/com/aipal/service/ProjectDiscussionService.java', import.meta.url), 'utf8')
const maxDiscussionLimit = Number(discussionService.match(/MAX_LIMIT\s*=\s*(\d+)/)[1])
const names = [
  'loadDiscussions', 'postDiscussion', 'runCoordinator', 'handlePrivateAsk', 'handlePrivateAskConvert',
  'loadTaskDrafts', 'createTaskDraft', 'confirmTaskDraft', 'cancelTaskDraft', 'resetProjectContext',
  'discussionMessages', 'discussionError', 'discussionBusy', 'coordinatorResult', 'privateAskPanelRef',
  'privateAskError', 'privateAskBusy', 'taskDrafts', 'taskDraftError', 'taskDraftBusy', 'warRoom', 'runForm'
]

function page(t, overrides = {}, permitted = true) {
  const route = reactive({ params: { projectKey: 'project-a' } })
  const calls = []
  const api = new Proxy({}, { get(_, name) {
    return async (...args) => {
      calls.push({ name, args })
      if (overrides[name]) return overrides[name](...args)
      return response(name === 'getProjectWarRoom' ? { project: { projectKey: args[0] } } : [])
    }
  } })
  const harness = mountSetup(pageFile, names, {
    ...assignmentHelpers, api, useRoute: () => route,
    useRouter: () => ({ push() {}, replace() {} }), hasPermission: () => permitted,
    ElMessage: { success() {}, error() {}, warning() {} }, ElMessageBox: { confirm: async () => {} }
  })
  t.after(harness.close)
  return { ...harness, route, calls, async switchProject(key) {
    route.params.projectKey = key
    await nextTick()
    await new Promise(resolve => setImmediate(resolve))
  } }
}

test('COL-F01 opening discussions uses the backend-supported page limit [DEF-001]', async t => {
  const h = page(t, { listProjectDiscussions: async (_, params) => {
    if (params.limit > maxDiscussionLimit) throw new Error('DISCUSSION_LIMIT_INVALID')
    return response([{ id: 1, content: 'visible' }])
  } })
  await h.state.loadDiscussions()
  assert.equal(h.state.discussionError.value, '')
  assert.equal(h.state.discussionMessages.value[0]?.content, 'visible')
})

test('COL-F02 confirming a draft supplies the selected agent [DEF-002]', async t => {
  const h = page(t)
  h.state.runForm.agentId = 12
  await h.state.confirmTaskDraft({ id: 7, version: 2, suggestedAgentId: 12 })
  const payload = h.calls.find(call => call.name === 'confirmProjectTaskDraft').args[2]
  assert.equal(payload.agentId, 12)
  assert.equal(payload.expectedVersion, 2)
})

test('COL-F03 project switch clears discussion, coordinator, drafts and private history [DEF-003]', t => {
  const h = page(t)
  h.state.discussionMessages.value = [{ content: 'project A only' }]
  h.state.coordinatorResult.value = { summary: 'project A only' }
  h.state.taskDrafts.value = [{ id: 1 }]
  const thread = [{ role: 'user', content: 'project A secret' }]
  h.state.privateAskPanelRef.value = { thread, clear() { thread.splice(0) } }
  h.state.resetProjectContext()
  assert.deepEqual({ messages: h.state.discussionMessages.value, coordinator: h.state.coordinatorResult.value,
    drafts: h.state.taskDrafts.value, thread }, { messages: [], coordinator: null, drafts: [], thread: [] })
})

test('COL-F04 a late private answer cannot enter the next project [DEF-003]', async t => {
  const pending = deferred()
  const h = page(t, { privateAskProject: () => pending.promise })
  const answers = []
  h.state.privateAskPanelRef.value = { pushAnswer: answer => answers.push(answer), clear() {} }
  const request = h.state.handlePrivateAsk({ question: 'project A secret', history: [] })
  await h.switchProject('project-b')
  pending.resolve(response({ answer: 'project A answer' }))
  await request
  assert.deepEqual(answers, [])
})

test('COL-F05 an older discussion response cannot replace the new project [DEF-003]', async t => {
  const pending = deferred()
  const h = page(t, { listProjectDiscussions: key => key === 'project-a' ? pending.promise : response([{ id: 'B' }]) })
  const request = h.state.loadDiscussions()
  await h.switchProject('project-b')
  pending.resolve(response([{ id: 'A' }]))
  await request
  assert.deepEqual(h.state.discussionMessages.value, [{ id: 'B' }])
})

test('COL-F06 an older task-draft response cannot replace the new project [DEF-003]', async t => {
  const pending = deferred()
  const h = page(t, { listProjectTaskDrafts: key => key === 'project-a' ? pending.promise : response([{ id: 'B' }]) })
  const request = h.state.loadTaskDrafts()
  await h.switchProject('project-b')
  pending.resolve(response([{ id: 'A' }]))
  await request
  assert.deepEqual(h.state.taskDrafts.value, [{ id: 'B' }])
})

test('COL-F07 removing the private panel prevents a pending answer from publishing', async t => {
  const pending = deferred()
  const h = page(t, { privateAskProject: () => pending.promise })
  const answers = []
  h.state.privateAskPanelRef.value = { pushAnswer: answer => answers.push(answer) }
  const request = h.state.handlePrivateAsk({ question: 'secret', history: [] })
  h.close()
  // The setup harness has no DOM template; reproduce Vue clearing the template ref.
  h.state.privateAskPanelRef.value = null
  pending.resolve(response({ answer: 'late' }))
  await request
  assert.deepEqual(answers, [])
})

for (const [id, action, apiMethod, errorRef, payload] of [
  ['08', 'loadDiscussions', 'listProjectDiscussions', 'discussionError'],
  ['09', 'loadTaskDrafts', 'listProjectTaskDrafts', 'taskDraftError'],
  ['10', 'runCoordinator', 'runProjectCoordinator', 'discussionError'],
  ['11', 'handlePrivateAsk', 'privateAskProject', 'privateAskError', { question: 'question', history: [] }]
]) {
  test(`COL-F${id} ${action} does not turn a business error into success [DEF-004]`, async t => {
    const h = page(t, { [apiMethod]: () => ({ data: { code: 403, message: 'Membership revoked', data: null } }) })
    h.state.privateAskPanelRef.value = { pushAnswer() {} }
    await h.state[action](payload)
    assert.match(h.state[errorRef].value, /Membership revoked|权限|成员/)
  })
}

test('COL-F12 transport errors are visible and loading state is released', async t => {
  const h = page(t, { privateAskProject: () => { throw new Error('model unavailable') } })
  await h.state.handlePrivateAsk({ question: 'question', history: [] })
  assert.match(h.state.privateAskError.value, /model unavailable/)
  assert.equal(h.state.privateAskBusy.value, false)
})

test('COL-F13 draft version conflict is visible without silently retrying', async t => {
  const h = page(t, { confirmProjectTaskDraft: () => { throw { response: { status: 409, data: { message: 'version expired' } } } } })
  await h.state.confirmTaskDraft({ id: 8, version: 1 })
  assert.match(h.state.taskDraftError.value, /version expired/)
  assert.equal(h.calls.filter(call => call.name === 'confirmProjectTaskDraft').length, 1)
  assert.equal(h.state.taskDraftBusy.value, false)
})

test('COL-F14 response loss retains discussion retry identity [DEF-005]', async t => {
  const h = page(t, { postProjectDiscussion: () => { throw new Error('response lost') } })
  await h.state.postDiscussion('same message')
  await h.state.postDiscussion('same message')
  const keys = h.calls.filter(call => call.name === 'postProjectDiscussion').map(call => call.args[1].idempotencyKey)
  assert.equal(keys.length, 2)
  assert.equal(keys[0], keys[1])
})

test('COL-F15 viewers cannot invoke coordinator or task-draft mutations [DEF-006]', async t => {
  const h = page(t, {}, false)
  await h.state.runCoordinator()
  await h.state.createTaskDraft({ title: 'draft' })
  await h.state.confirmTaskDraft({ id: 1, version: 0 })
  assert.deepEqual(h.calls.filter(call => ['runProjectCoordinator', 'createProjectTaskDraft', 'confirmProjectTaskDraft'].includes(call.name)), [])
})

test('COL-F16 private history and question are sent without browser persistence', async t => {
  const h = page(t, { privateAskProject: () => response({ answer: 'answer' }) })
  const answers = []
  h.state.privateAskPanelRef.value = { pushAnswer: answer => answers.push(answer) }
  await h.state.handlePrivateAsk({ question: 'question', history: [{ role: 'user', content: 'prior' }, null] })
  const call = h.calls.find(call => call.name === 'privateAskProject')
  assert.deepEqual(call.args, ['project-a', { question: 'question', history: [{ role: 'user', content: 'prior' }] }])
  assert.deepEqual(answers, ['answer'])
})

test('COL-F17 converting an answer requires an explicit action and uses PRIVATE ASK endpoint', async t => {
  const h = page(t)
  assert.equal(h.calls.length, 0)
  await h.state.handlePrivateAskConvert({ answer: 'explicit summary' })
  const call = h.calls.find(call => call.name === 'convertPrivateAskToDraft')
  assert.equal(call.args[0], 'project-a')
  assert.equal(call.args[1].description, 'explicit summary')
  assert.ok(call.args[1].idempotencyKey)
})

test('COL-F18 clearing private history also clears unsent private input [DEF-003]', t => {
  const h = mountSetup(panelFile, ['question', 'thread', 'clear'])
  t.after(h.close)
  h.state.question.value = 'unsent secret'
  h.state.thread.value = [{ role: 'user', content: 'old secret' }]
  h.state.clear()
  assert.deepEqual(h.state.thread.value, [])
  assert.equal(h.state.question.value, '')
})

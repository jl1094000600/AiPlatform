import { readFileSync } from 'node:fs'
import * as vue from 'vue'

const renderer = vue.createRenderer({
  patchProp() {}, insert() {}, remove() {}, createElement: () => ({}), createText: () => ({}),
  createComment: () => ({}), setText() {}, setElementText() {}, parentNode() {}, nextSibling() {}
})

// Execute the checked-in component's setup, rather than a copy of its action handlers.
// This is a component/state test; it does not claim DOM or browser E2E coverage.
export function mountSetup(file, bindings, injected = {}, props = {}) {
  const source = readFileSync(file, 'utf8')
  const script = source.split('<script setup>')[1].split('</script>')[0]
    .replace(/import\s+['"][^'"]+['"];?/g, '')
    .replace(/import\s+[\s\S]*?from\s+['"][^'"]+['"];?/g, '')
  const events = []
  const mounted = []
  const dependencies = {
    computed: vue.computed, reactive: vue.reactive, ref: vue.ref, watch: vue.watch,
    nextTick: vue.nextTick, onUnmounted: vue.onUnmounted,
    defineProps: () => props,
    defineEmits: () => (name, payload) => events.push({ name, payload }),
    defineExpose() {},
    onMounted: callback => mounted.push(callback),
    ...injected
  }
  const setup = new Function(...Object.keys(dependencies), `${script}\nreturn { ${bindings.join(', ')} };`)
  let state
  const app = renderer.createApp(vue.defineComponent({ setup() {
    state = setup(...Object.values(dependencies))
    return () => null
  } }))
  app.mount({})
  return { state, events, mounted, close: () => app.unmount() }
}

export const response = data => ({ data: { code: 200, data } })
export function deferred() {
  let resolve, reject
  const promise = new Promise((yes, no) => { resolve = yes; reject = no })
  return { promise, resolve, reject }
}

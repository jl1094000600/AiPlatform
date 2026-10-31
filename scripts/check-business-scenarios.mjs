import { readFileSync, readdirSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import path from 'node:path'

const root = fileURLToPath(new URL('../', import.meta.url))
const directory = path.join(root, 'backend/src/main/java/com/aipal/controller')
const catalogPath = path.join(root, 'testing/business-scenarios.json')
const inventoryPath = path.join(root, 'testing/endpoint-inventory.json')
const catalog = JSON.parse(readFileSync(catalogPath, 'utf8'))
const owners = new Map()
const ids = new Set()
for (const group of catalog.groups) {
  for (const name of group.controllers) {
    if (owners.has(name)) throw new Error(`Duplicate controller assignment: ${name}`)
    owners.set(name, group.id)
  }
  if (!group.scenarios.length) throw new Error(`Missing business scenarios: ${group.id}`)
  for (const scenario of group.scenarios) {
    if (ids.has(scenario.id)) throw new Error(`Duplicate scenario id: ${scenario.id}`)
    ids.add(scenario.id)
    for (const field of ['preconditions', 'steps', 'expected']) {
      if (!Array.isArray(scenario[field]) || !scenario[field].length) throw new Error(`${scenario.id}: missing ${field}`)
    }
    if (!['AUTOMATED', 'PARTIAL', 'DESIGNED', 'ENVIRONMENT'].includes(scenario.coverage)) throw new Error(`${scenario.id}: unknown coverage`)
    for (const file of scenario.evidence || []) readFileSync(path.join(root, file))
  }
}

const endpoints = []
const discovered = new Set()
for (const file of readdirSync(directory).filter(name => name.endsWith('Controller.java')).sort()) {
  const controller = file.slice(0, -5)
  discovered.add(controller)
  if (!owners.has(controller)) throw new Error(`Controller has no business scenarios: ${controller}`)
  const source = readFileSync(path.join(directory, file), 'utf8')
  const classIndex = source.search(/public\s+class\s+/)
  const header = source.slice(0, classIndex)
  const classMapping = [...header.matchAll(/@RequestMapping\(([^)]*)\)/g)].at(-1)?.[1] || ''
  const base = classMapping.match(/"([^"]*)"/)?.[1] || ''
  const classPermission = header.match(/@RequirePermission\("([^"]+)"\)/)?.[1] || null
  const body = source.slice(source.indexOf('{', classIndex) + 1)
  const pattern = /@(?:[\w]+\.)*(Get|Post|Put|Delete|Patch|Request)Mapping(?:\(([^)]*)\))?([\s\S]*?)public\s+[\w<>, ?.\[\]]+\s+(\w+)\s*\(/g
  let found = 0
  for (const match of body.matchAll(pattern)) {
    found += 1
    const annotation = match[2] || ''
    const routes = [...annotation.matchAll(/"([^"]*)"/g)].map(item => item[1]).filter(item => item.startsWith('/') || item === '')
    const permission = match[3].match(/@RequirePermission\("([^"]+)"\)/)?.[1] || classPermission
    const method = match[1] === 'Request' ? annotation.match(/RequestMethod\.(\w+)/)?.[1] || 'ANY' : match[1].toUpperCase()
    for (const route of routes.length ? routes : ['']) {
      endpoints.push({ controller, method, path: base + route, handler: match[4], permission,
        group: owners.get(controller), acceptance: 'HTTP acceptance required; inventory is not execution evidence' })
    }
  }
  const declarations = [...body.matchAll(/@(?:[\w]+\.)*(Get|Post|Put|Delete|Patch|Request)Mapping\b/g)].length
  if (found !== declarations) throw new Error(`${controller}: parsed ${found} of ${declarations} mappings; update parser explicitly`)
}
for (const controller of owners.keys()) if (!discovered.has(controller)) throw new Error(`Stale controller in catalog: ${controller}`)

if (process.argv.includes('--write')) writeFileSync(inventoryPath, JSON.stringify(endpoints, null, 2) + '\n')
else {
  const saved = JSON.parse(readFileSync(inventoryPath, 'utf8'))
  if (JSON.stringify(saved) !== JSON.stringify(endpoints)) throw new Error('Endpoint inventory changed. Review scenarios, then run node scripts/check-business-scenarios.mjs --write')
}
console.log(`Business scenario registry: ${discovered.size} controllers, ${endpoints.length} routes, ${catalog.groups.length} business groups, ${ids.size} designed scenarios. Inventory consistency only; no business pass rate is inferred.`)

#!/usr/bin/env node
/**
 * ONE-OFF data builder. Never run by the app, CI or tests.
 *
 * Builds backend/src/main/resources/seed/heroes.json from a public community MLBB API
 * (there is no official one). Run it by hand, review the diff, commit the JSON.
 *
 *   node scripts/build-heroes-json.mjs --source <url> [--out <path>] [--dry-run]
 *
 * Community APIs come and go, so the source is a parameter, not hard-coded. Supported response shapes
 * (the mapper looks for the hero array in: the body itself, .data, .data.records, .records, .heroes, .results):
 *   - { name | hero_name | heroName, role | roles | roleType | hero_role | type, image | img | icon | imageUrl | head | key_icon }
 *   - ridwaanhall style: { data: { records: [ { data: { hero: { data: { name, smallmap, head }, ... } } } ] } }
 * Roles are mapped to TANK/FIGHTER/ASSASSIN/MAGE/MARKSMAN/SUPPORT (first listed role wins; unknown -> skipped, reported).
 * Only https image URLs are kept (the API validates the same rule). The output file is never touched on failure.
 *
 * Example: node scripts/build-heroes-json.mjs --source https://<community-api>/api/heroes --dry-run
 */
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const DEFAULT_OUT = resolve(ROOT, 'backend/src/main/resources/seed/heroes.json')

const ROLE_ALIASES = {
  tank: 'TANK',
  fighter: 'FIGHTER',
  assassin: 'ASSASSIN',
  mage: 'MAGE',
  marksman: 'MARKSMAN',
  'marksman/gold lane': 'MARKSMAN',
  support: 'SUPPORT',
}

function parseArgs(argv) {
  const args = { source: process.env.HERO_API_URL, out: DEFAULT_OUT, dryRun: false }
  for (let i = 0; i < argv.length; i++) {
    if (argv[i] === '--source') args.source = argv[++i]
    else if (argv[i] === '--out') args.out = resolve(argv[++i])
    else if (argv[i] === '--dry-run') args.dryRun = true
    else if (argv[i] === '--help' || argv[i] === '-h') args.help = true
    else fail(`Unknown argument: ${argv[i]}`)
  }
  return args
}

function fail(message) {
  console.error(`error: ${message}`)
  process.exit(1)
}

function findHeroArray(body) {
  for (const candidate of [body, body?.data, body?.data?.records, body?.records, body?.heroes, body?.results]) {
    if (Array.isArray(candidate) && candidate.length > 0) return candidate
  }
  return null
}

const first = (...values) => values.find((v) => v !== undefined && v !== null && v !== '')

function mapEntry(raw) {
  // ridwaanhall-style nesting
  const nested = raw?.data?.hero?.data
  const src = nested ? { ...nested, role: raw?.data?.hero?.data?.sortlabel ?? nested.role } : raw
  const name = first(src.name, src.hero_name, src.heroName)
  let role = first(src.role, src.roles, src.roleType, src.hero_role, src.type, src.sortlabel)
  if (Array.isArray(role)) role = role[0]
  if (role && typeof role === 'object') role = first(role.name, role.role_name)
  const image = first(src.image, src.img, src.icon, src.imageUrl, src.head, src.key_icon, src.smallmap)
  return { name, role, image }
}

function normalize(raw) {
  const { name, role, image } = mapEntry(raw)
  if (typeof name !== 'string' || !name.trim()) return { skip: 'missing name' }
  const roleType = ROLE_ALIASES[String(role ?? '').trim().toLowerCase()]
  if (!roleType) return { skip: `${name}: unknown role "${role}"` }
  let imageUrl = typeof image === 'string' ? image.trim().replace(/^\/\//, 'https://') : null
  if (imageUrl && !/^https:\/\/\S+$/.test(imageUrl)) imageUrl = null
  return { hero: { name: name.trim(), roleType, imageUrl: imageUrl || null, active: true } }
}

async function main() {
  const args = parseArgs(process.argv.slice(2))
  if (args.help || !args.source) {
    console.log('Usage: node scripts/build-heroes-json.mjs --source <url> [--out <path>] [--dry-run]\n(or set HERO_API_URL)')
    process.exit(args.help ? 0 : 1)
  }

  let body
  try {
    const res = await fetch(args.source, { headers: { Accept: 'application/json' }, signal: AbortSignal.timeout(30_000) })
    if (!res.ok) fail(`source answered HTTP ${res.status}; ${args.out} left untouched`)
    body = await res.json()
  } catch (err) {
    fail(`could not fetch ${args.source}: ${err.message}; ${args.out} left untouched`)
  }

  const rawHeroes = findHeroArray(body)
  if (!rawHeroes) fail('no hero array found in the response (see the supported shapes at the top of this script)')

  const heroes = new Map()
  const skipped = []
  for (const raw of rawHeroes) {
    const { hero, skip } = normalize(raw)
    if (skip) skipped.push(skip)
    else if (!heroes.has(hero.name.toLowerCase())) heroes.set(hero.name.toLowerCase(), hero)
  }
  if (heroes.size < 10) fail(`only ${heroes.size} usable heroes found; refusing to overwrite ${args.out}`)

  const sorted = [...heroes.values()].sort((a, b) => a.name.localeCompare(b.name, 'en'))
  const json = JSON.stringify(sorted, null, 2) + '\n'
  const byRole = sorted.reduce((acc, h) => ({ ...acc, [h.roleType]: (acc[h.roleType] ?? 0) + 1 }), {})
  console.log(`${sorted.length} heroes`, byRole, `| with image: ${sorted.filter((h) => h.imageUrl).length}`)
  if (skipped.length) console.warn(`skipped ${skipped.length}:`, skipped.slice(0, 10))

  if (args.dryRun) return console.log('dry run: nothing written')
  try {
    const before = readFileSync(args.out, 'utf8')
    if (before === json) return console.log('no changes')
  } catch {
    // file does not exist yet
  }
  writeFileSync(args.out, json)
  console.log(`wrote ${args.out}; review the diff and commit it`)
}

main()

#!/usr/bin/env node
/**
 * AMap coordinate bulk import (Node版, 零 npm 依赖, Node>=18)
 *
 * 用途: 将 animal 表中 lng/lat 为空的记录, 用高德地理编码 API
 *       把 shelter_location 换算为经纬度, 批量 UPDATE 回数据库。
 * 依赖: mysql CLI (本机 MySQL Server 8.4), node 原生 fetch
 *
 * 用法:
 *   node scripts/amap_import.mjs --key <KEY>            # 实际导入
 *   node scripts/amap_import.mjs --key <KEY> --dry-run  # 仅预览
 *   node scripts/amap_import.mjs --key <KEY> --excel a.xlsx  # 从 Excel(id,address) 导入
 *
 * 说明:
 *   - 经 mysql.exe stdout 传输数据, 二进制安全, 无编码歧义
 *   - 相同地址只查询一次 (缓存), 遵守高德 QPS=1 限速
 *   - 无结果的地址跳过并输出日志
 */
import { execFileSync } from 'node:child_process'
import { readFileSync, writeFileSync, unlinkSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import path from 'node:path'

const MYSQL = 'C:\\Program Files\\MySQL\\MySQL Server 8.4\\bin\\mysql.exe'
const CONN = [
  '-uroot', '-proot123456',
  '--host=127.0.0.1', '--port=3306',
  '--database=stray_animal', '--default-character-set=utf8mb4',
]
const GEOCODE = 'https://restapi.amap.com/v3/geocode/geo'

function mysql(sql, { table = false } = {}) {
  const args = [...CONN, '-N', '-e', sql]
  const out = execFileSync(MYSQL, args, { encoding: 'buffer' }).toString('utf8')
  const lines = out.split(/\r?\n/).map((l) => l.trimEnd()).filter(Boolean)
  if (!table) return lines.map((l) => l.split('\t'))
  return { headArr: lines }
}

async function geocode(address, key) {
  const url = `${GEOCODE}?key=${encodeURIComponent(key)}&address=${encodeURIComponent(address)}`
  try {
    const res = await fetch(url, { signal: AbortSignal.timeout(10_000) })
    const obj = await res.json()
    if (obj.status !== '1') {
      console.log(`  [api-fail] ${address} : ${obj.info}`)
      return null
    }
    const loc = obj.geocodes?.[0]?.location
    if (!loc) { console.log(`  [no-result] ${address}`); return null }
    return loc
  } catch (e) {
    console.log(`  [request-err] ${address} : ${e.message}`)
    return null
  }
}

function sleep(ms) { return new Promise((r) => setTimeout(r, ms)) }

// ---------- 收集记录 ----------
function collectFromDb() {
  return mysql(
    "SELECT id, shelter_location FROM animal WHERE is_deleted=0 " +
    "AND (lng IS NULL OR lat IS NULL) AND shelter_location IS NOT NULL " +
    "AND TRIM(shelter_location) <> '' ORDER BY id;")
    .map(([rid, addr]) => [Number(rid), addr])
}

function collectFromExcel(p) {
  const ext = p.toLowerCase().endsWith('.xlsx') ? 'xlsx' : 'csv'
  const records = []
  if (ext === 'xlsx') {
    let xlsx
    try { xlsx = awaitImport('xlsx') }
    catch { throw new Error('Excel 导入需要 xlsx 包: npm i xlsx 或改用 csv (id,address)') }
    const wb = xlsx.readFile(p)
    const rows = xlsx.utils.sheet_to_json(wb.Sheets[wb.SheetNames[0]], { header: 1 })
    for (const row of rows) {
      const rid = String(row?.[0] ?? '').trim()
      const addr = String(row?.[1] ?? '').trim()
      if (/^\d+$/.test(rid) && addr) records.push([Number(rid), addr])
    }
  } else {
    const lines = readFileSync(p, 'utf8').split(/\r?\n/)
    for (const line of lines) {
      const [rid, addr] = line.split(',').map((s) => (s ?? '').trim())
      if (/^\d+$/.test(rid ?? '') && addr) records.push([Number(rid), addr])
    }
  }
  return records
}

const args = process.argv.slice(2)
const keyArg = args.indexOf('--key')
const KEY = keyArg >= 0 ? args[keyArg + 1] : process.env.AMAP_KEY
const DRY_RUN = args.includes('--dry-run')
const excelArgIndex = args.indexOf('--excel')
const EXCEL = excelArgIndex >= 0 ? args[excelArgIndex + 1] : ''

if (!KEY) {
  console.error('缺少高德 key: 使用 --key <KEY> 或设置环境变量 AMAP_KEY')
  process.exit(1)
}

// ---------- 主流程 ----------
const records = EXCEL ? collectFromExcel(EXCEL) : collectFromDb()
if (records.length === 0) {
  console.log('没有需要导入坐标的记录 (坐标已填充或无地址)。')
  process.exit(0)
}
console.log(`待导入记录: ${records.length} 条`)

const cache = new Map()
const updates = [] // { id, lng, lat }
for (let i = 0; i < records.length; i++) {
  const [rid, addr] = records[i]
  if (!cache.has(addr)) {
    cache.set(addr, await geocode(addr, KEY))
    await sleep(1000) // 高德 QPS=1
  }
  const loc = cache.get(addr)
  if (loc) {
    const [lng, lat] = loc.split(',')
    updates.push({ id: rid, lng, lat })
    console.log(`  [${i + 1}/${records.length}] id=${rid} ${addr} -> ${loc}`)
  } else {
    console.log(`  [${i + 1}/${records.length}] id=${rid} ${addr} -> 跳过`)
  }
}

if (DRY_RUN || updates.length === 0) {
  console.log(`\n[dry-run] 将更新 ${updates.length} 条 (未写库)。`)
  process.exit(0)
}

// 生成 UPDATE SQL 并执行 (地址只用于日志, SQL 只含数字坐标, 无注入面)
const tmp = path.join(path.dirname(fileURLToPath(import.meta.url)), '_import_updates.sql')
const sql = 'SET NAMES utf8mb4;\n' + updates
  .map((u) => `UPDATE animal SET lng=${u.lng}, lat=${u.lat} WHERE id=${u.id} AND is_deleted=0;`)
  .join('\n')
writeFileSync(tmp, sql, 'utf8')
try {
  execFileSync(MYSQL, [...CONN, '-e', `source ${tmp}`], { encoding: 'utf8', stdio: 'ignore' })
} finally {
  unlinkSync(tmp)
}
console.log(`\n导入完成: 成功更新 ${updates.length}, 跳过 ${records.length - updates.length}。`)

declare const plus: any

const DB_NAME = 'itxinfei_wms'
const DB_PATH = '_doc/itxinfei-wms.db'
const STORE = 'kv'

let appReady: Promise<void> | null = null
let idbReady: Promise<IDBDatabase> | null = null

function initAppDb(): Promise<void> {
  if (appReady) return appReady
  appReady = new Promise<void>((resolve, reject) => {
    try {
      if (plus.sqlite.isOpenDatabase({ name: DB_NAME, path: DB_PATH })) {
        resolve()
        return
      }
      plus.sqlite.openDatabase({
        name: DB_NAME,
        path: DB_PATH,
        success: () => {
          plus.sqlite.executeSql({
            name: DB_NAME,
            sql: 'CREATE TABLE IF NOT EXISTS kv (key TEXT PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)',
            success: () => resolve(),
            fail: (e: any) => reject(e)
          })
        },
        fail: (e: any) => reject(e)
      })
    } catch (e) {
      reject(e)
    }
  })
  return appReady
}

function openIdb(): Promise<IDBDatabase> {
  if (idbReady) return idbReady
  idbReady = new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, 1)
    req.onupgradeneeded = () => {
      const db = req.result
      if (!db.objectStoreNames.contains(STORE)) db.createObjectStore(STORE)
    }
    req.onsuccess = () => resolve(req.result)
    req.onerror = () => reject(req.error)
  })
  return idbReady
}

async function idbGet<T>(key: string): Promise<T | null> {
  const db = await openIdb()
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, 'readonly')
    const req = tx.objectStore(STORE).get(key)
    req.onsuccess = () => resolve((req.result ?? null) as T | null)
    req.onerror = () => reject(req.error)
  })
}

async function idbSet(key: string, value: any): Promise<void> {
  const db = await openIdb()
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, 'readwrite')
    tx.objectStore(STORE).put(value, key)
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
}

async function idbRemove(key: string): Promise<void> {
  const db = await openIdb()
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, 'readwrite')
    tx.objectStore(STORE).delete(key)
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
}

async function appGet<T>(key: string): Promise<T | null> {
  await initAppDb()
  return new Promise((resolve) => {
    try {
      plus.sqlite.selectSql({
        name: DB_NAME,
        sql: `SELECT value FROM kv WHERE key = '${key.replace(/'/g, "''")}' LIMIT 1`,
        success: (rows: any[]) => {
          if (!rows || !rows.length) {
            resolve(null)
            return
          }
          try {
            resolve(JSON.parse(rows[0].value) as T)
          } catch {
            resolve(null)
          }
        },
        fail: () => resolve(null)
      })
    } catch {
      resolve(null)
    }
  })
}

async function appSet(key: string, value: any): Promise<void> {
  const text = JSON.stringify(value)
  await initAppDb()
  await new Promise<void>((resolve, reject) => {
    plus.sqlite.executeSql({
      name: DB_NAME,
      sql: `INSERT OR REPLACE INTO kv (key, value, updated_at) VALUES ('${key.replace(/'/g, "''")}', '${text.replace(/'/g, "''")}', ${Date.now()})`,
      success: () => resolve(),
      fail: (e: any) => reject(e)
    })
  })
}

async function appRemove(key: string): Promise<void> {
  await initAppDb()
  await new Promise<void>((resolve, reject) => {
    plus.sqlite.executeSql({
      name: DB_NAME,
      sql: `DELETE FROM kv WHERE key = '${key.replace(/'/g, "''")}'`,
      success: () => resolve(),
      fail: (e: any) => reject(e)
    })
  })
}

export async function dbGet<T = any>(key: string): Promise<T | null> {
  let result: T | null = null
  // #ifdef APP-PLUS
  result = await appGet<T>(key)
  // #endif
  // #ifdef H5
  result = await idbGet<T>(key)
  // #endif
  return result
}

export async function dbSet(key: string, value: any): Promise<void> {
  // Vue 的响应式数组是 Proxy，IndexedDB / SQLite 无法直接结构化克隆，先转纯数据。
  const plain = value === undefined ? null : JSON.parse(JSON.stringify(value))
  // #ifdef APP-PLUS
  await appSet(key, plain)
  // #endif
  // #ifdef H5
  await idbSet(key, plain)
  // #endif
}

export async function dbRemove(key: string): Promise<void> {
  // #ifdef APP-PLUS
  await appRemove(key)
  // #endif
  // #ifdef H5
  await idbRemove(key)
  // #endif
}

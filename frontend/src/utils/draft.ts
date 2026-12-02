const DB_NAME = 'moment'
const STORE_NAME = 'drafts'

function openDatabase(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, 1)
    request.onupgradeneeded = () => {
      if (!request.result.objectStoreNames.contains(STORE_NAME)) {
        request.result.createObjectStore(STORE_NAME)
      }
    }
    request.onsuccess = () => resolve(request.result)
    request.onerror = () => reject(request.error)
  })
}

export async function saveDraft<T>(key: string, value: T): Promise<void> {
  try {
    const database = await openDatabase()
    await new Promise<void>((resolve, reject) => {
      const transaction = database.transaction(STORE_NAME, 'readwrite')
      transaction.objectStore(STORE_NAME).put(value, key)
      transaction.oncomplete = () => resolve()
      transaction.onerror = () => reject(transaction.error)
    })
    database.close()
  } catch {
    localStorage.setItem(`moment.draft.${key}`, JSON.stringify(value))
  }
}

export async function loadDraft<T>(key: string): Promise<T | null> {
  try {
    const database = await openDatabase()
    const value = await new Promise<T | null>((resolve, reject) => {
      const transaction = database.transaction(STORE_NAME, 'readonly')
      const request = transaction.objectStore(STORE_NAME).get(key)
      request.onsuccess = () => resolve((request.result as T | undefined) ?? null)
      request.onerror = () => reject(request.error)
    })
    database.close()
    return value
  } catch {
    try {
      const raw = localStorage.getItem(`moment.draft.${key}`)
      return raw ? JSON.parse(raw) as T : null
    } catch {
      return null
    }
  }
}

export async function clearDraft(key: string): Promise<void> {
  localStorage.removeItem(`moment.draft.${key}`)
  try {
    const database = await openDatabase()
    await new Promise<void>((resolve, reject) => {
      const transaction = database.transaction(STORE_NAME, 'readwrite')
      transaction.objectStore(STORE_NAME).delete(key)
      transaction.oncomplete = () => resolve()
      transaction.onerror = () => reject(transaction.error)
    })
    database.close()
  } catch {
    // The localStorage fallback was already cleared.
  }
}

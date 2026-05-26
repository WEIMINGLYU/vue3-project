const isClient = typeof window !== 'undefined'

export const storage = {
  get(key, fallback = null) {
    if (!isClient) {
      return fallback
    }

    const raw = window.localStorage.getItem(key)

    if (!raw) {
      return fallback
    }

    try {
      return JSON.parse(raw)
    } catch {
      return fallback
    }
  },
  set(key, value) {
    if (!isClient) {
      return
    }

    window.localStorage.setItem(key, JSON.stringify(value))
  },
  remove(key) {
    if (!isClient) {
      return
    }

    window.localStorage.removeItem(key)
  },
}

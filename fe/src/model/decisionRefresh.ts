/** The intervals the screen offers for its refresh, in milliseconds; 0 turns the refresh off. */
export const REFRESH_INTERVALS: readonly { value: number; label: string }[] = [
  { value: 5000, label: '5초' },
  { value: 10000, label: '10초' },
  { value: 30000, label: '30초' },
  { value: 60000, label: '1분' },
  { value: 0, label: '끔' },
]

const STORAGE_KEY = 'architecture.refreshInterval'
const DEFAULT_INTERVAL_MS = 5000

/** The interval the reader chose last time in this browser, or the default. */
export function savedIntervalOf(): number {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    const saved = raw === null ? DEFAULT_INTERVAL_MS : Number(raw)
    return REFRESH_INTERVALS.some((option) => option.value === saved) ? saved : DEFAULT_INTERVAL_MS
  } catch {
    return DEFAULT_INTERVAL_MS
  }
}

/** Keeps the chosen interval in this browser. Where storage is off, it lasts for this visit only. */
export function saveInterval(intervalMs: number): void {
  try {
    window.localStorage.setItem(STORAGE_KEY, String(intervalMs))
  } catch {
    // Storage is not available: the choice lasts until the page is left.
  }
}

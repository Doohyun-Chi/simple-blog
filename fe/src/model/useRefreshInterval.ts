import { useState } from 'react'
import { saveInterval, savedIntervalOf } from './decisionRefresh.ts'

/** The interval of the automatic refresh, kept for the next visit; a change takes effect at once. */
export function useRefreshInterval() {
  const [intervalMs, updateIntervalMs] = useState(savedIntervalOf)
  const changeInterval = (value: number) => {
    saveInterval(value)
    updateIntervalMs(value)
  }
  return { intervalMs, changeInterval }
}

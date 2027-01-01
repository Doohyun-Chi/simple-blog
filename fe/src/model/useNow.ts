import { useEffect, useState } from 'react'

/** The current time, renewed every `everyMs`, so that the waiting times of a screen stay current. */
export function useNow(everyMs: number): number {
  const [now, updateNow] = useState(() => Date.now())
  useEffect(() => {
    const timer = window.setInterval(() => updateNow(Date.now()), everyMs)
    return () => window.clearInterval(timer)
  }, [everyMs])
  return now
}

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { clockFor, onVisibilityChanged } from './useReadAfterDelay.ts'

function setVisibility(state: 'visible' | 'hidden'): void {
  Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => state })
}

beforeEach(() => {
  vi.useFakeTimers()
})

afterEach(() => {
  vi.useRealTimers()
  delete (document as { visibilityState?: string }).visibilityState
})

describe('clockFor', () => {
  it('fires once after ten seconds', () => {
    const onFire = vi.fn()
    clockFor(onFire).start()
    vi.advanceTimersByTime(9_999)
    expect(onFire).not.toHaveBeenCalled()
    vi.advanceTimersByTime(1)
    expect(onFire).toHaveBeenCalledTimes(1)
  })

  it('starting again runs the ten seconds from the new start', () => {
    const onFire = vi.fn()
    const clock = clockFor(onFire)
    clock.start()
    vi.advanceTimersByTime(8_000)
    clock.start()
    vi.advanceTimersByTime(8_000)
    expect(onFire).not.toHaveBeenCalled()
    vi.advanceTimersByTime(2_000)
    expect(onFire).toHaveBeenCalledTimes(1)
  })

  it('stop cancels the pending fire', () => {
    const onFire = vi.fn()
    const clock = clockFor(onFire)
    clock.start()
    clock.stop()
    vi.advanceTimersByTime(60_000)
    expect(onFire).not.toHaveBeenCalled()
  })
})

describe('onVisibilityChanged', () => {
  it('starts the clock while the tab is visible', () => {
    setVisibility('visible')
    const clock = { start: vi.fn(), stop: vi.fn() }
    onVisibilityChanged(clock)
    expect(clock.start).toHaveBeenCalledTimes(1)
    expect(clock.stop).not.toHaveBeenCalled()
  })

  it('stops the clock while the tab is hidden', () => {
    setVisibility('hidden')
    const clock = { start: vi.fn(), stop: vi.fn() }
    onVisibilityChanged(clock)
    expect(clock.stop).toHaveBeenCalledTimes(1)
    expect(clock.start).not.toHaveBeenCalled()
  })
})

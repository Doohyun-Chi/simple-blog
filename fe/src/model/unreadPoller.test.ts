import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('./notificationApi.ts', () => ({ unreadNotificationCountOf: vi.fn() }))

type Poller = { start: () => void; stop: () => void; onVisibilityChange: () => void }

/** Each test gets its own copy of the modules, so the store's state from one test never reaches another. */
let ask: ReturnType<typeof vi.fn>
let ApiError: typeof import('./apiClient.ts').ApiError
let createUnreadPoller: () => Poller
let pollers: Poller[] = []

function setVisibility(state: 'visible' | 'hidden'): void {
  Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => state })
}

function newPoller(): Poller {
  const poller = createUnreadPoller()
  pollers.push(poller)
  return poller
}

/** Lets the answer of the pending request be applied and the next timer be set, without moving the clock. */
async function settle(): Promise<void> {
  await vi.advanceTimersByTimeAsync(0)
}

beforeEach(async () => {
  vi.useFakeTimers()
  vi.resetModules()
  setVisibility('visible')
  const api = await import('./notificationApi.ts')
  ask = vi.mocked(api.unreadNotificationCountOf)
  ask.mockReset()
  ;({ ApiError } = await import('./apiClient.ts'))
  ;({ createUnreadPoller } = await import('./unreadPoller.ts'))
  pollers = []
})

afterEach(() => {
  pollers.forEach((poller) => poller.stop())
  vi.useRealTimers()
  delete (document as { visibilityState?: string }).visibilityState
})

describe('createUnreadPoller', () => {
  it('asks at once and then again at the interval the server gives', async () => {
    ask.mockResolvedValue({ count: 2, nextPollSeconds: 30 })
    newPoller().start()
    await settle()
    expect(ask).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(29_999)
    expect(ask).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(1)
    expect(ask).toHaveBeenCalledTimes(2)
  })

  it('stop cancels the next ask', async () => {
    ask.mockResolvedValue({ count: 0, nextPollSeconds: 30 })
    const poller = newPoller()
    poller.start()
    await settle()
    poller.stop()
    await vi.advanceTimersByTimeAsync(120_000)
    expect(ask).toHaveBeenCalledTimes(1)
  })

  it('does not ask while the tab is hidden', async () => {
    ask.mockResolvedValue({ count: 0, nextPollSeconds: 30 })
    setVisibility('hidden')
    newPoller().start()
    await settle()
    expect(ask).not.toHaveBeenCalled()
  })

  it('a tab shown again asks at once', async () => {
    ask.mockResolvedValue({ count: 0, nextPollSeconds: 60 })
    const poller = newPoller()
    poller.start()
    await settle()
    setVisibility('hidden')
    poller.onVisibilityChange()
    setVisibility('visible')
    poller.onVisibilityChange()
    await settle()
    expect(ask).toHaveBeenCalledTimes(2)
  })

  it('a refusal with 401 ends the polling', async () => {
    ask.mockRejectedValue(new ApiError('unauthorized', 401))
    newPoller().start()
    await settle()
    await vi.advanceTimersByTimeAsync(600_000)
    expect(ask).toHaveBeenCalledTimes(1)
  })

  it('a failed ask keeps the interval that the last answer gave', async () => {
    ask.mockResolvedValueOnce({ count: 1, nextPollSeconds: 45 })
    ask.mockRejectedValueOnce(new ApiError('server', 500))
    ask.mockResolvedValue({ count: 1, nextPollSeconds: 45 })
    newPoller().start()
    await settle()
    expect(ask).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(44_999)
    expect(ask).toHaveBeenCalledTimes(1)
    await vi.advanceTimersByTimeAsync(1)
    expect(ask).toHaveBeenCalledTimes(2)
    await settle()
    await vi.advanceTimersByTimeAsync(44_999)
    expect(ask).toHaveBeenCalledTimes(2)
    await vi.advanceTimersByTimeAsync(1)
    expect(ask).toHaveBeenCalledTimes(3)
  })
})

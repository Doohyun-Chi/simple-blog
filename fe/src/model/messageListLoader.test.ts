import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { Notification, NotificationList } from './Notification.ts'
import { listOfNotifications } from './notificationApi.ts'
import { createMessageListLoader, loadingOf, matchingCountOf, newOf, type ListData } from './messageListLoader.ts'

vi.mock('./notificationApi.ts', () => ({ listOfNotifications: vi.fn() }))

const list = vi.mocked(listOfNotifications)

function messageOf(id: number, read = false): Notification {
  return { id, title: 't', message: 'm', createdDate: '2027-01-01T10:00:00', readDate: read ? '2027-01-01T11:00:00' : null }
}

/** A fake server of one list: it answers a page of the filter from the offset, the way the API does. */
function serverOf(all: Notification[]) {
  return (query: { unread: boolean; limit: number; offset: number }): Promise<NotificationList> => {
    const matching = query.unread ? all.filter((item) => item.readDate === null) : all
    return Promise.resolve({
      notifications: matching.slice(query.offset, query.offset + query.limit),
      hasNext: query.offset + query.limit < matching.length,
    })
  }
}

function deferred<T>() {
  let resolve!: (value: T) => void
  let reject!: (error: unknown) => void
  const promise = new Promise<T>((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

/** Lets the pending promises of the loader run to their end. */
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))

const idsOf = (items: Notification[]) => items.map((item) => item.id)

let published: ListData[]
const publish = (data: ListData) => {
  published.push(data)
}
const last = (): ListData => published[published.length - 1]

beforeEach(() => {
  list.mockReset()
  published = []
})

describe('loadingOf, matchingCountOf and newOf', () => {
  it('counts the unread messages only under the unread filter', () => {
    const items = [messageOf(1), messageOf(2, true)]
    expect(matchingCountOf(items, false)).toBe(2)
    expect(matchingCountOf(items, true)).toBe(1)
  })

  it('leaves out the messages the list has already', () => {
    expect(idsOf(newOf([messageOf(1)], [messageOf(1), messageOf(2)]))).toEqual([2])
    expect(loadingOf(true).forUnread).toBe(true)
  })
})

describe('start', () => {
  it('loads the first messages and says whether more follow', async () => {
    list.mockImplementation(serverOf([messageOf(1), messageOf(2), messageOf(3)]))
    createMessageListLoader(false, publish).start(2, null)
    await settle()
    expect(last()).toMatchObject({ phase: 'loaded', more: 'idle', hasNext: true })
    expect(idsOf(last().items)).toEqual([1, 2])
  })

  it('a failed first load shows the failure with no messages', async () => {
    list.mockRejectedValue(new Error('network'))
    createMessageListLoader(false, publish).start(2, null)
    await settle()
    expect(last()).toMatchObject({ phase: 'failed', items: [] })
  })
})

describe('loadMore', () => {
  it('under the unread filter asks from the count of unread messages still matching', async () => {
    list.mockImplementation(serverOf([messageOf(1), messageOf(2), messageOf(3), messageOf(4)]))
    const loader = createMessageListLoader(true, publish)
    loader.start(2, null)
    await settle()
    loader.replace(messageOf(1, true))
    loader.loadMore()
    await settle()
    expect(list.mock.lastCall?.[0]).toMatchObject({ unread: true, offset: 1 })
    expect(idsOf(last().items)).toEqual([1, 2, 3, 4])
  })

  it('a page of only known messages moves on to the next page', async () => {
    list.mockResolvedValueOnce({ notifications: [messageOf(1), messageOf(2)], hasNext: true })
    list.mockResolvedValueOnce({ notifications: [messageOf(1), messageOf(2)], hasNext: true })
    list.mockResolvedValueOnce({ notifications: [messageOf(3)], hasNext: false })
    const loader = createMessageListLoader(false, publish)
    loader.start(2, null)
    await settle()
    loader.loadMore()
    await settle()
    expect(list.mock.calls.map(([query]) => query.offset)).toEqual([0, 2, 4])
    expect(idsOf(last().items)).toEqual([1, 2, 3])
    expect(last().hasNext).toBe(false)
  })

  it('a second request while one is loading asks once', async () => {
    list.mockImplementation(serverOf([messageOf(1), messageOf(2), messageOf(3)]))
    const loader = createMessageListLoader(false, publish)
    loader.start(2, null)
    await settle()
    const page = deferred<NotificationList>()
    list.mockReturnValueOnce(page.promise)
    loader.loadMore()
    loader.loadMore()
    expect(list).toHaveBeenCalledTimes(2)
    page.resolve({ notifications: [messageOf(3)], hasNext: false })
    await settle()
    expect(idsOf(last().items)).toEqual([1, 2, 3])
  })

  it('a failed next page keeps the list and can be tried again', async () => {
    list.mockImplementation(serverOf([messageOf(1), messageOf(2), messageOf(3)]))
    const loader = createMessageListLoader(false, publish)
    loader.start(2, null)
    await settle()
    list.mockRejectedValueOnce(new Error('network'))
    loader.loadMore()
    await settle()
    expect(last()).toMatchObject({ phase: 'loaded', more: 'failed' })
    expect(idsOf(last().items)).toEqual([1, 2])
    loader.loadMore()
    await settle()
    expect(last()).toMatchObject({ more: 'idle', hasNext: false })
    expect(idsOf(last().items)).toEqual([1, 2, 3])
  })

  it('a message replaced during a load is kept in the page that arrives', async () => {
    list.mockImplementation(serverOf([messageOf(1), messageOf(2), messageOf(3)]))
    const loader = createMessageListLoader(false, publish)
    loader.start(2, null)
    await settle()
    const page = deferred<NotificationList>()
    list.mockReturnValueOnce(page.promise)
    loader.loadMore()
    loader.replace(messageOf(1, true))
    page.resolve({ notifications: [messageOf(3)], hasNext: false })
    await settle()
    expect(idsOf(last().items)).toEqual([1, 2, 3])
    expect(last().items[0].readDate).not.toBeNull()
  })
})

describe('stop', () => {
  it('after stop a late first answer publishes nothing', async () => {
    const answer = deferred<NotificationList>()
    list.mockReturnValueOnce(answer.promise)
    const loader = createMessageListLoader(false, publish)
    loader.start(2, null)
    loader.stop()
    answer.resolve({ notifications: [messageOf(1)], hasNext: false })
    await settle()
    expect(published).toHaveLength(0)
  })

  it('after stop a late next page publishes nothing', async () => {
    list.mockImplementation(serverOf([messageOf(1), messageOf(2), messageOf(3)]))
    const loader = createMessageListLoader(false, publish)
    loader.start(2, null)
    await settle()
    const page = deferred<NotificationList>()
    list.mockReturnValueOnce(page.promise)
    loader.loadMore()
    const before = published.length
    loader.stop()
    page.resolve({ notifications: [messageOf(3)], hasNext: false })
    await settle()
    expect(published).toHaveLength(before)
  })
})

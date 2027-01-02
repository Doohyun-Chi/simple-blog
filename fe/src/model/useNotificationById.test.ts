import { describe, expect, it } from 'vitest'
import type { Notification } from './Notification.ts'
import { replacedIn, type Answer } from './useNotificationById.ts'

function messageOf(id: number, readDate: string | null = null): Notification {
  return { id, title: 't', message: 'm', createdDate: '2027-01-01T10:00:00', readDate }
}

const loaded = (forId: number, notification: Notification): Answer => ({ forId, state: { phase: 'loaded', notification } })

describe('replacedIn', () => {
  it('puts the updated message in place of the loaded one with the same id', () => {
    const updated = messageOf(7, '2027-01-01T11:00:00')
    expect(replacedIn(loaded(7, messageOf(7)), updated)).toEqual(loaded(7, updated))
  })

  it('keeps the answer when the updated message is another one', () => {
    const answer = loaded(7, messageOf(7))
    expect(replacedIn(answer, messageOf(8, '2027-01-01T11:00:00'))).toBe(answer)
  })

  it('keeps no answer as no answer', () => {
    expect(replacedIn(null, messageOf(7))).toBeNull()
  })
})

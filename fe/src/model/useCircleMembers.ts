import { useState } from 'react'
import type { CircleMemberInput, CircleMemberUpdate } from './Circle.ts'
import { addCircleMember, circleFailureOf, listOfCircleMembers, removeCircleMember, updateCircleMember } from './circleApi.ts'
import { type Remote, useRemote } from './useRemote.ts'
import type { CircleMemberList } from './Circle.ts'

/** The result of one change: true when it was saved, else the reason to show. */
export type CircleChange = { ok: true } | { ok: false; message: string }

/**
 * The members of a circle and the changes to them. A change reloads the list when it is saved, so the screen shows what the server
 * holds. The hook never asks the user anything: a removal is confirmed by the component before it calls `remove`.
 */
export function useCircleMembers(slug: string): {
  members: Remote<CircleMemberList>
  add: (input: CircleMemberInput) => Promise<CircleChange>
  change: (userId: number, update: CircleMemberUpdate) => Promise<CircleChange>
  remove: (userId: number) => Promise<CircleChange>
} {
  const [version, setVersion] = useState(0)
  const members = useRemote(`members:${slug}:${version}`, (signal) => listOfCircleMembers(slug, signal))

  async function attempt(run: () => Promise<unknown>): Promise<CircleChange> {
    try {
      await run()
      setVersion((current) => current + 1)
      return { ok: true }
    } catch (error) {
      console.error(error)
      return { ok: false, message: circleFailureOf(error) }
    }
  }

  return {
    members,
    add: (input) => attempt(() => addCircleMember(slug, input)),
    change: (userId, update) => attempt(() => updateCircleMember(slug, userId, update)),
    remove: (userId) => attempt(() => removeCircleMember(slug, userId)),
  }
}

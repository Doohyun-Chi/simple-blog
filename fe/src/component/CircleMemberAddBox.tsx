import { useState } from 'react'
import { Button, Field, FieldRow, Text, TextInput } from 'design-system'
import { type CircleMemberCandidate, CIRCLE_QUERY_MAX_LENGTH, CIRCLE_QUERY_MIN_LENGTH } from '../model/Circle.ts'
import { circleFailureOf, listOfMemberCandidates } from '../model/circleApi.ts'
import type { CircleChange } from '../model/useCircleMembers.ts'
import './CircleMemberAddBox.css'

interface CircleMemberAddBoxProps {
  slug: string
  /** Adds the user as Crew with the default group; the panel reloads the list when it is saved. */
  onAdd: (userId: number) => Promise<CircleChange>
}

/** Whether the search text may be sent: 2 to 60 characters, as the spec states. */
function searchable(query: string): boolean {
  return query.length >= CIRCLE_QUERY_MIN_LENGTH && query.length <= CIRCLE_QUERY_MAX_LENGTH
}

/** The search for a user to add, by part of the nick name, and the results with a button to add each one. */
export function CircleMemberAddBox({ slug, onAdd }: CircleMemberAddBoxProps) {
  const [query, setQuery] = useState('')
  const [candidates, setCandidates] = useState<CircleMemberCandidate[] | null>(null)
  const [failure, setFailure] = useState<string | null>(null)

  async function search() {
    setFailure(null)
    try {
      setCandidates((await listOfMemberCandidates(slug, query)).candidates)
    } catch (error) {
      setFailure(circleFailureOf(error))
    }
  }

  async function add(userId: number) {
    const result = await onAdd(userId)
    if (result.ok) {
      setCandidates((current) => current?.filter((candidate) => candidate.userId !== userId) ?? null)
    } else {
      setFailure(result.message)
    }
  }

  return (
    <section className="circle-member-add" aria-label="멤버 추가">
      <Text variant="label">멤버 추가</Text>
      <Field label="닉네임" hint="2~60자. 가입한 사용자 중 닉네임이 포함된 사람을 찾습니다.">
        <FieldRow>
          <TextInput name="candidate-query" value={query} maxLength={CIRCLE_QUERY_MAX_LENGTH}
            onChange={(event) => setQuery(event.target.value)} />
          <Button disabled={!searchable(query)} onClick={() => void search()}>검색</Button>
        </FieldRow>
      </Field>
      {candidates !== null && candidates.length === 0 && <Text variant="small">찾은 사용자가 없습니다.</Text>}
      {candidates !== null && candidates.length > 0 && (
        <ul className="circle-member-candidates">
          {candidates.map((candidate) => (
            <li key={candidate.userId}>
              <span>{candidate.nickname}</span>
              <Button onClick={() => void add(candidate.userId)}>추가</Button>
            </li>
          ))}
        </ul>
      )}
      {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
    </section>
  )
}

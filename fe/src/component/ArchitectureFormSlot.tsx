import { Button, Field, TextArea } from 'design-system'
import { useState } from 'react'
import type { DecisionIssue } from '../model/Decision.ts'
import type { DecisionWrite } from '../model/decisionApi.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import {
  basisOf, conflictTextOf, FAILED_WRITE_TEXT, SIGNED_OUT_TEXT, textProblemOf,
} from '../model/decisionRules.ts'
import type { Draft } from '../model/useDecisionDrafts.ts'
import './ArchitectureFormSlot.css'

/** What a form asks for and where its text goes. */
export interface FormSpec {
  label: string
  /** A line under the field. */
  note?: string
  /** Why an empty text cannot be sent, or null when an empty text is allowed. */
  emptyText: string | null
  maxLength: number
  /** Whether the form changes a decision: then a change made elsewhere meanwhile blocks sending the text. */
  decisionBound: boolean
  danger?: boolean
  submitLabel: (text: string) => string
  onSubmit: (text: string) => Promise<DecisionWrite>
}

interface OpenerProps {
  draftKey: string
  openLabel: string
  /** The issue the form is on; null for a new question. */
  issue: DecisionIssue | null
}

/** The button that opens a form. It shows only while the form is closed. */
export function ArchitectureFormOpener({ draftKey, openLabel, issue }: OpenerProps) {
  const { drafts } = useDecisionScreen()
  if (drafts.draftOf(draftKey) !== null) {
    return null
  }
  const draft: Draft = { text: '', basis: issue === null ? '' : basisOf(issue), issueId: issue?.id ?? null }
  return <Button size="sm" onClick={() => drafts.setDraft(draftKey, draft)}>{openLabel}</Button>
}

interface ArchitectureFormSlotProps {
  draftKey: string
  /** The issue the form is on; a decision-bound form compares its state with this. */
  issue: DecisionIssue | null
  form: FormSpec
}

/** The form itself while it is open; nothing while it is closed. Its text is kept in the screen's drafts, so it survives any refresh. */
export function ArchitectureFormSlot({ draftKey, issue, form }: ArchitectureFormSlotProps) {
  const { drafts } = useDecisionScreen()
  const draft = drafts.draftOf(draftKey)
  return draft === null ? null : <DraftForm draftKey={draftKey} draft={draft} issue={issue} form={form} />
}

interface DraftFormProps {
  draftKey: string
  draft: Draft
  issue: DecisionIssue | null
  form: FormSpec
}

/** The text of an open form, with its validation, the reason a send failed, the conflict line, and its buttons. */
function DraftForm({ draftKey, draft, issue, form }: DraftFormProps) {
  const { drafts } = useDecisionScreen()
  const [attempted, updateAttempted] = useState(false)
  const [sending, updateSending] = useState(false)
  const [failure, updateFailure] = useState<string | null>(null)
  // While a send is in flight the issue may already carry the reader's own change: that is no conflict.
  const changedElsewhere = form.decisionBound && issue !== null && !sending && draft.basis !== basisOf(issue)
  const conflict = changedElsewhere ? conflictTextOf(issue) : null
  const problem = textProblemOf(draft.text, form.maxLength, form.emptyText)
  const close = () => drafts.setDraft(draftKey, null)

  const submit = async () => {
    updateAttempted(true)
    updateFailure(null)
    if (problem !== null || conflict !== null || sending) {
      return
    }
    updateSending(true)
    const write = await form.onSubmit(draft.text)
    updateSending(false)
    if (write.state === 'saved') {
      close()
    } else if (write.state === 'failed') {
      updateFailure(FAILED_WRITE_TEXT)
    } else if (write.state === 'signedOut') {
      updateFailure(SIGNED_OUT_TEXT)
    }
  }

  const error = failure ?? (attempted ? problem : null)
  return (
    <div className="architecture-form">
      <Field label={form.label} hint={form.note} error={error ?? undefined}>
        <TextArea value={draft.text} maxLength={form.maxLength} rows={3} readOnly={conflict !== null}
          onChange={(event) => drafts.changeText(draftKey, event.target.value)}
          onKeyDown={(event) => {
            if ((event.metaKey || event.ctrlKey) && event.key === 'Enter') {
              event.preventDefault()
              void submit()
            }
          }} />
      </Field>
      {conflict !== null && <p className="architecture-conflict" role="alert">{conflict}</p>}
      <div className="architecture-form-actions">
        {conflict === null ? (
          <>
            <Button variant={form.danger ? 'danger' : 'primary'} disabled={sending} onClick={() => void submit()}>
              {form.submitLabel(draft.text)}
            </Button>
            <Button onClick={close}>취소</Button>
          </>
        ) : (
          <>
            <Button onClick={() => void navigator.clipboard.writeText(draft.text).catch(() => undefined)}>내용 복사</Button>
            <Button onClick={close}>닫기</Button>
          </>
        )}
      </div>
    </div>
  )
}

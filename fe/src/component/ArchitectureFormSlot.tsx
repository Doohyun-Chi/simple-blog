import { Button, Field, TextArea } from 'design-system'
import { useState } from 'react'
import type { DecisionIssue } from '../model/Decision.ts'
import type { DecisionWrite } from '../model/decisionApi.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import { basisOf, conflictTextOf, FAILED_WRITE_TEXT, textProblemOf } from '../model/decisionRules.ts'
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

interface ArchitectureFormSlotProps {
  draftKey: string
  openLabel: string
  /** The issue the form is on; a decision-bound form compares its state with this. */
  issue?: DecisionIssue
  form: FormSpec
}

/** A button that opens the form, or the form itself while it is open. Its text is kept in the screen's drafts. */
export function ArchitectureFormSlot({ draftKey, openLabel, issue, form }: ArchitectureFormSlotProps) {
  const { drafts } = useDecisionScreen()
  const draft = drafts.draftOf(draftKey)
  if (draft === null) {
    const basis = issue === undefined ? '' : basisOf(issue)
    return <Button size="sm" onClick={() => drafts.setDraft(draftKey, { text: '', basis })}>{openLabel}</Button>
  }
  return <DraftForm draftKey={draftKey} draft={draft} issue={issue} form={form} />
}

interface DraftFormProps {
  draftKey: string
  draft: Draft
  issue?: DecisionIssue
  form: FormSpec
}

/** The text of an open form, with its validation, the conflict line when another channel decided first, and its buttons. */
function DraftForm({ draftKey, draft, issue, form }: DraftFormProps) {
  const { drafts } = useDecisionScreen()
  const [attempted, updateAttempted] = useState(false)
  const [sending, updateSending] = useState(false)
  const [failed, updateFailed] = useState(false)
  const conflict = form.decisionBound && issue !== undefined && draft.basis !== basisOf(issue) ? conflictTextOf(issue) : null
  const problem = textProblemOf(draft.text, form.maxLength, form.emptyText)
  const close = () => drafts.setDraft(draftKey, null)

  const submit = async () => {
    updateAttempted(true)
    updateFailed(false)
    if (problem !== null || conflict !== null || sending) {
      return
    }
    updateSending(true)
    const write = await form.onSubmit(draft.text)
    updateSending(false)
    if (write.state === 'saved') {
      close()
    } else if (write.state === 'failed') {
      updateFailed(true)
    }
  }

  const error = failed ? FAILED_WRITE_TEXT : attempted ? problem : null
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

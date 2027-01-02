import { Button, Field, TextArea } from 'design-system'
import type { TablerIcon } from '@tabler/icons-react'
import type { DecisionIssue } from '../model/Decision.ts'
import type { DecisionWrite } from '../model/decisionApi.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import { basisOf } from '../model/decisionRules.ts'
import type { Draft } from '../model/useDecisionDrafts.ts'
import { useDraftSubmit } from '../model/useDraftSubmit.ts'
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
  /** Defaults to the secondary button; a thread's actions are links, except the one primary action. */
  variant?: 'primary' | 'link'
  icon?: TablerIcon
}

/** The button that opens a form. It shows only while the form is closed. */
export function ArchitectureFormOpener({ draftKey, openLabel, issue, variant, icon }: OpenerProps) {
  const { drafts } = useDecisionScreen()
  if (drafts.draftOf(draftKey) !== null) {
    return null
  }
  const draft: Draft = { text: '', basis: issue === null ? '' : basisOf(issue), issueId: issue?.id ?? null }
  return (
    <Button size="sm" variant={variant} icon={icon} onClick={() => drafts.setDraft(draftKey, draft)}>
      {openLabel}
    </Button>
  )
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

/** The text field of an open form: Enter with the command or control key sends it, and a conflict makes it read-only. */
function DraftText({ draftKey, draft, form, conflict, error, onSubmit }: DraftTextProps) {
  const { drafts } = useDecisionScreen()
  return (
    <Field label={form.label} hint={form.note} error={error ?? undefined}>
      <TextArea value={draft.text} maxLength={form.maxLength} rows={3} readOnly={conflict !== null}
        onChange={(event) => drafts.changeText(draftKey, event.target.value)}
        onKeyDown={(event) => {
          if ((event.metaKey || event.ctrlKey) && event.key === 'Enter') {
            event.preventDefault()
            void onSubmit()
          }
        }} />
    </Field>
  )
}

interface DraftTextProps {
  draftKey: string
  draft: Draft
  form: FormSpec
  conflict: string | null
  error: string | null
  onSubmit: () => Promise<void>
}

/** The buttons of an open form: send and cancel, or, after a conflict, copy the text and close. */
function DraftFormActions({ form, text, conflict, sending, onSubmit, onClose }: DraftFormActionsProps) {
  return (
    <div className="architecture-form-actions">
      {conflict === null ? (
        <>
          <Button variant={form.danger ? 'danger' : 'primary'} disabled={sending} onClick={() => void onSubmit()}>
            {form.submitLabel(text)}
          </Button>
          <Button onClick={onClose}>취소</Button>
        </>
      ) : (
        <>
          <Button onClick={() => void navigator.clipboard.writeText(text).catch(() => undefined)}>내용 복사</Button>
          <Button onClick={onClose}>닫기</Button>
        </>
      )}
    </div>
  )
}

interface DraftFormActionsProps {
  form: FormSpec
  text: string
  conflict: string | null
  sending: boolean
  onSubmit: () => Promise<void>
  onClose: () => void
}

/** The text of an open form, with its validation, the reason a send failed, the conflict line, and its buttons. */
function DraftForm({ draftKey, draft, issue, form }: DraftFormProps) {
  const { error, conflict, sending, submit, close } = useDraftSubmit(draftKey, draft, issue, form)
  return (
    <div className="architecture-form">
      <DraftText draftKey={draftKey} draft={draft} form={form} conflict={conflict} error={error} onSubmit={submit} />
      {conflict !== null && <p className="architecture-conflict" role="alert">{conflict}</p>}
      <DraftFormActions form={form} text={draft.text} conflict={conflict} sending={sending} onSubmit={submit} onClose={close} />
    </div>
  )
}

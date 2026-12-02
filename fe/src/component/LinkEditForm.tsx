import { Button, Field, TextInput } from 'design-system'
import type { SubmitEvent } from 'react'
import { LinkTarget } from '../model/postLink.ts'
import type { TocEntry } from '../model/useTableOfContents.ts'
import { type LinkForm, useLinkForm } from '../model/useLinkForm.ts'
import { HeadingPicker } from './HeadingPicker.tsx'
import { LinkedPostPicker } from './LinkedPostPicker.tsx'
import { LinkTargetToggle } from './LinkTargetToggle.tsx'

interface LinkEditFormProps {
  /** The URL of the link being edited; '' for a new link. */
  initialUrl: string
  initialText: string
  /** Whether the text of the link is typed here; not when the link is made of text already selected in the body. */
  withText: boolean
  /** The headings of the body being written, for a link to one of them. */
  headings: TocEntry[]
  onSave: (url: string, text: string) => void
  onRemove: () => void
  onCancel: () => void
}

/**
 * The link being made or edited: to a post of this blog, found by search, to a heading of this body, or to a page elsewhere, by URL. 링크 해제
 * is offered for a link that is already in the body.
 */
export function LinkEditForm({ initialUrl, initialText, withText, headings, onSave, onRemove, onCancel }: LinkEditFormProps) {
  const form = useLinkForm(initialUrl, initialText)
  const submit = (event: SubmitEvent) => {
    event.preventDefault()
    event.stopPropagation()
    if (form.canSave) {
      onSave(form.url, withText ? form.text : '')
    }
  }
  return (
    <form className="modal-dialog-form" onSubmit={submit}>
      <LinkTargetToggle target={form.target} onChoose={form.choose} />
      <LinkDestination form={form} headings={headings} />
      {withText && (
        <Field label="링크 텍스트">
          <TextInput name="link-text" value={form.text} onChange={(event) => form.editText(event.target.value)} />
        </Field>
      )}
      <div className="modal-dialog-actions">
        {initialUrl !== '' && <Button className="modal-dialog-remove" variant="danger" onClick={onRemove}>링크 해제</Button>}
        <Button type="submit" variant="primary" disabled={!form.canSave}>확인</Button>
        <Button onClick={onCancel}>취소</Button>
      </div>
    </form>
  )
}

/** Where the link points: the post picker for an internal link, the heading list for one within the body, the URL field for an external one. */
function LinkDestination({ form, headings }: { form: LinkForm; headings: TocEntry[] }) {
  if (form.target === LinkTarget.HEADING) {
    return <HeadingPicker headings={headings} chosen={form.heading} onPick={form.pickHeading} />
  }
  if (form.target === LinkTarget.INTERNAL) {
    return <LinkedPostPicker post={form.post} onPick={form.pick} />
  }
  return (
    <Field label="URL" hint="https://가 없으면 붙여서 연결합니다.">
      <TextInput inputMode="url" name="link-url" autoFocus mono placeholder="https://" value={form.typedUrl}
        onChange={(event) => form.editUrl(event.target.value)} />
    </Field>
  )
}

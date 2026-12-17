import { Button, Field, Text, TextArea, TextInput } from 'design-system'
import { POST_SLUG_MAX_LENGTH, POST_TITLE_MAX_LENGTH } from '../model/Post.ts'
import {
  TEMPLATE_PURPOSE_MAX_LENGTH,
  TEMPLATE_SLUG_PATTERN_MAX_LENGTH,
  TEMPLATE_TITLE_PATTERN_MAX_LENGTH,
} from '../model/Template.ts'
import { type TemplateFields, type TemplateFormFailure, useTemplateForm } from '../model/useTemplateForm.ts'
import { ModalDialog } from './ModalDialog.tsx'
import { TemplatePatternHint } from './TemplatePatternHint.tsx'

const FAILURE_TEXT: Record<TemplateFormFailure, string> = {
  invalid: '이름, Slug, 목적, 패턴을 확인해 주세요. ' +
    'Slug 패턴은 채운 값이 Slug 규칙에 맞아야 하고 {author}를 쓸 수 없습니다.',
  duplicate: '이미 사용 중인 Slug입니다.',
  expired: '로그인이 만료되었습니다. 다시 로그인한 뒤 시도해 주세요.',
  forbidden: '권한이 없습니다.',
  missing: '템플릿이나 원본 글을 찾을 수 없습니다.',
  failed: '처리하지 못했습니다. 잠시 후 다시 시도해 주세요.',
}

interface TemplateDialogProps {
  /** The dialog's title, which also names it: 템플릿으로 만들기, 새 템플릿, 템플릿으로 새 글 쓰기. */
  label: string
  /** What the name field is called: the template's name, or the title of the new post. */
  nameLabel: string
  initial: TemplateFields
  /** Whether the purpose and the patterns are asked for: only for a template, not for a new post. */
  withPurpose: boolean
  /** What 확인 does; a failure it throws is shown in the dialog. */
  onSubmit: (fields: TemplateFields) => Promise<void>
  onClose: () => void
}

/** Asks for a name and a slug, and for a template its purpose, before making a template or starting a post from one. */
export function TemplateDialog({ label, nameLabel, initial, withPurpose, onSubmit, onClose }: TemplateDialogProps) {
  const form = useTemplateForm(initial, onSubmit)
  return (
    <ModalDialog label={label} onClose={onClose}>
      <form className="modal-dialog-form" onSubmit={(event) => { event.preventDefault(); void form.submit() }}>
        <Text variant="label">{label}</Text>
        <Field label={nameLabel}>
          <TextInput name="template-name" autoFocus maxLength={POST_TITLE_MAX_LENGTH} value={form.name}
            onChange={(event) => form.editName(event.target.value)} />
        </Field>
        <Field label="Slug" hint="영문, 숫자, -만 쓸 수 있습니다.">
          <TextInput name="template-slug" maxLength={POST_SLUG_MAX_LENGTH} value={form.slug}
            onChange={(event) => form.editSlug(event.target.value)} />
        </Field>
        {withPurpose && (
          <>
            <Field label="목적 (선택)">
              <TextArea name="template-purpose" rows={2} maxLength={TEMPLATE_PURPOSE_MAX_LENGTH} value={form.purpose}
                onChange={(event) => form.editPurpose(event.target.value)} />
            </Field>
            <Field label="제목 패턴 (선택)" hint={<TemplatePatternHint withAuthor />}>
              <TextInput name="template-title-pattern" maxLength={TEMPLATE_TITLE_PATTERN_MAX_LENGTH} value={form.titlePattern}
                onChange={(event) => form.editTitlePattern(event.target.value)} />
            </Field>
            <Field label="Slug 패턴 (선택)" hint={<TemplatePatternHint withAuthor={false} />}>
              <TextInput name="template-slug-pattern" maxLength={TEMPLATE_SLUG_PATTERN_MAX_LENGTH} value={form.slugPattern}
                onChange={(event) => form.editSlugPattern(event.target.value)} />
            </Field>
          </>
        )}
        {form.failure !== null && <Text variant="small" tone="danger" role="alert">{FAILURE_TEXT[form.failure]}</Text>}
        <div className="modal-dialog-actions">
          <Button onClick={onClose}>취소</Button>
          <Button type="submit" disabled={!form.canSubmit}>확인</Button>
        </div>
      </form>
    </ModalDialog>
  )
}

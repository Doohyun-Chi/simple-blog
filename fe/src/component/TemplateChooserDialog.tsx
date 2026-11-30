import { Button, Field, Text, TextInput } from 'design-system'
import { POST_SLUG_MAX_LENGTH, POST_TITLE_MAX_LENGTH } from '../model/Post.ts'
import type { TemplateSummary } from '../model/Template.ts'
import { type TemplateChooserFailure, useTemplateChooser } from '../model/useTemplateChooser.ts'
import type { PostStart } from '../model/useTemplatePost.ts'
import { ModalDialog } from './ModalDialog.tsx'
import './TemplateChooserDialog.css'

const FAILURE_TEXT: Record<TemplateChooserFailure, string> = {
  invalid: '제목과 Slug를 확인해 주세요.',
  duplicate: '이미 사용 중인 Slug입니다.',
  missing: '템플릿을 찾을 수 없습니다.',
  failed: '템플릿을 복사하지 못했습니다. 잠시 후 다시 시도해 주세요.',
}

interface ChoiceProps {
  /** null for 빈 글. */
  value: string | null
  checked: boolean
  onChoose: (value: string | null) => void
  name: string
  /** Who wrote it, for the published template of someone else. */
  author?: string | null
  purpose?: string | null
}

/** One choice of the list: its name, the author of someone else's template, and its purpose under them. */
function Choice({ value, checked, onChoose, name, author, purpose }: ChoiceProps) {
  return (
    <label className={checked ? 'template-chooser-choice template-chooser-choice-checked' : 'template-chooser-choice'}>
      <input type="radio" name="template" value={value ?? ''} checked={checked} onChange={() => onChoose(value)} />
      <span className="template-chooser-text">
        <span className="template-chooser-name">
          {name}
          {author !== undefined && <span className="template-chooser-author">{author ?? '작성자 미상'}</span>}
        </span>
        {purpose && <span className="template-chooser-purpose">{purpose}</span>}
      </span>
    </label>
  )
}

interface TemplateChooserDialogProps {
  templates: TemplateSummary[]
  /** The slug of the template chosen at first; null for 빈 글, the default. */
  initialChoice: string | null
  /** The title and slug typed in the editor so far. */
  post: PostStart
  onStart: (template: TemplateSummary | null, post: PostStart) => Promise<void>
  onClose: () => void
}

/**
 * The template popup of a new post, per fe/DESIGN.md: 빈 글 first and chosen by default, then the writer's own templates,
 * then the published ones of others with their author's name. A template asks for the new post's title and slug, which its
 * copied images are named after.
 */
export function TemplateChooserDialog({ templates, initialChoice, post, onStart, onClose }: TemplateChooserDialogProps) {
  const chooser = useTemplateChooser({ templates, initialChoice, post, onStart })
  return (
    <ModalDialog label="템플릿 선택" onClose={onClose}>
      <form className="modal-dialog-form" onSubmit={(event) => { event.preventDefault(); void chooser.start() }}>
        <Text variant="label">새 글 시작하기</Text>
        <div className="template-chooser-choices" role="radiogroup" aria-label="템플릿">
          <Choice value={null} checked={chooser.choice === null} onChoose={chooser.choose} name="빈 글" purpose="아무것도 없이 새로 씁니다." />
          {templates.map((template) => (
            <Choice key={template.slug} value={template.slug} checked={chooser.choice === template.slug} onChoose={chooser.choose}
              name={template.name} author={template.mine ? undefined : template.author} purpose={template.purpose} />
          ))}
        </div>
        {chooser.asksPost && (
          <>
            <Field label="제목">
              <TextInput name="post-title" maxLength={POST_TITLE_MAX_LENGTH} value={chooser.title}
                onChange={(event) => chooser.editTitle(event.target.value)} />
            </Field>
            <Field label="Slug" hint="영문, 숫자, -만 쓸 수 있습니다. 복사한 이미지의 이름에도 쓰입니다.">
              <TextInput name="post-slug" maxLength={POST_SLUG_MAX_LENGTH} value={chooser.slug}
                onChange={(event) => chooser.editSlug(event.target.value)} />
            </Field>
          </>
        )}
        {chooser.busy && <Text variant="small" tone="tertiary" role="status">템플릿을 복사하는 중…</Text>}
        {chooser.failure !== null && <Text variant="small" tone="danger" role="alert">{FAILURE_TEXT[chooser.failure]}</Text>}
        <div className="modal-dialog-actions">
          <Button onClick={onClose}>취소</Button>
          <Button type="submit" variant="primary" disabled={!chooser.canStart}>시작</Button>
        </div>
      </form>
    </ModalDialog>
  )
}

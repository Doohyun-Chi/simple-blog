import { Text } from 'design-system'
import { TEMPLATE_PURPOSE_MAX_LENGTH, TEMPLATE_SLUG_PATTERN_MAX_LENGTH, TEMPLATE_TITLE_PATTERN_MAX_LENGTH } from '../model/Template.ts'
import type { TemplateInfo } from '../model/useTemplateSave.ts'
import { HintedField, PostEditorField } from './PostEditorField.tsx'
import { FieldHint } from './PostEditorNotes.tsx'
import { TemplatePatternHint } from './TemplatePatternHint.tsx'

const SAVE_FAILURE_NOTE = '템플릿 이름, 목적, 패턴을 저장하지 못했습니다. ' +
  'Slug 패턴은 채운 값이 Slug 규칙(영문, 숫자, -)에 맞아야 하고 {author}를 쓸 수 없습니다. 다시 저장해 주세요.'

/**
 * Above the title of a template's editor, per fe/DESIGN.md: the 템플릿 label, its purpose and the title and slug patterns of
 * the posts started from it, kept with the template's name when it is saved. Nothing for a post or a page.
 */
export function TemplateInfoFields({ info }: { info?: TemplateInfo }) {
  if (info === undefined) {
    return null
  }
  return (
    <div className="post-editor-field-group">
      <Text variant="label" tone="accent">템플릿</Text>
      <PostEditorField name="purpose" label="목적" placeholder={`템플릿의 목적 (선택, 최대 ${TEMPLATE_PURPOSE_MAX_LENGTH}자)`}
        value={info.purpose} onEdit={info.editPurpose} />
      <HintedField name="title-pattern" label="제목 패턴" value={info.titlePattern} onEdit={info.editTitlePattern}
        placeholder={`새 글의 제목 패턴 (선택, 최대 ${TEMPLATE_TITLE_PATTERN_MAX_LENGTH}자)`} note={<TemplatePatternHint withAuthor />} />
      <HintedField name="slug-pattern" label="Slug 패턴" value={info.slugPattern} onEdit={info.editSlugPattern}
        placeholder={`새 글의 Slug 패턴 (선택, 최대 ${TEMPLATE_SLUG_PATTERN_MAX_LENGTH}자)`}
        note={<TemplatePatternHint withAuthor={false} />} />
      {info.failed && (
        <FieldHint note={SAVE_FAILURE_NOTE} />
      )}
    </div>
  )
}

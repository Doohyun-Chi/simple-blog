import { Text } from 'design-system'
import { TEMPLATE_PURPOSE_MAX_LENGTH } from '../model/Template.ts'
import type { TemplateInfo } from '../model/useTemplateSave.ts'
import { PostEditorField } from './PostEditorField.tsx'
import { FieldHint } from './PostEditorNotes.tsx'

/**
 * Above the title of a template's editor, per fe/DESIGN.md: the 템플릿 label and its purpose, kept with the template's name
 * when it is saved. Nothing for a post or a page.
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
      {info.failed && <FieldHint note="템플릿 이름과 목적을 저장하지 못했습니다. 다시 저장해 주세요." />}
    </div>
  )
}

import { IconPlus } from '@tabler/icons-react'
import { Button, Text } from 'design-system'
import { useState } from 'react'
import { statusLabelOf } from '../model/Post.ts'
import { editPath } from '../model/routePath.ts'
import { optionalOf, ownTemplatesOf, type TemplateSummary } from '../model/Template.ts'
import { createTemplate } from '../model/templateApi.ts'
import { useListOfTemplates } from '../model/useListOfTemplates.ts'
import type { TemplateFields } from '../model/useTemplateForm.ts'
import { TemplateDialog } from './TemplateDialog.tsx'
import './MyTemplates.css'

/** What 새 템플릿 starts with: no name, and the slug prefix offered for templates. */
const NEW_TEMPLATE: TemplateFields = { name: '', slug: 'template-', purpose: '', titlePattern: '', slugPattern: '' }

/** Makes an empty template and opens its editor. */
async function createEmptyTemplate(fields: TemplateFields) {
  const template = await createTemplate({
    name: fields.name,
    slug: fields.slug,
    purpose: optionalOf(fields.purpose),
    titlePattern: optionalOf(fields.titlePattern),
    slugPattern: optionalOf(fields.slugPattern),
  })
  window.location.assign(editPath(template.slug))
}

/** One template: its name linking to its editor, its status when it is not published, and its purpose. */
function TemplateRow({ template }: { template: TemplateSummary }) {
  const status = statusLabelOf(template.status)
  return (
    <li className="my-templates-row">
      <a href={editPath(template.slug)}>{template.name}</a>
      {status !== null && <Text variant="small" tone="tertiary">{status}</Text>}
      {template.purpose !== null && <Text variant="small" tone="secondary" className="my-templates-purpose">{template.purpose}</Text>}
    </li>
  )
}

/** 내 템플릿 on the personalization page, per fe/DESIGN.md: the visitor's own templates, and 새 템플릿 to make an empty one. */
export function MyTemplates() {
  const list = useListOfTemplates()
  const [creating, updateCreating] = useState(false)
  const templates = list.state === 'loaded' ? ownTemplatesOf(list.value) : []
  return (
    <section className="my-templates" aria-label="내 템플릿">
      <Text variant="heading">내 템플릿</Text>
      {list.state === 'failed' && <Text variant="small" tone="danger">템플릿을 불러오지 못했습니다.</Text>}
      {list.state === 'loaded' && templates.length === 0 && <Text variant="small" tone="tertiary">아직 템플릿이 없습니다.</Text>}
      <ul className="my-templates-list">
        {templates.map((template) => <TemplateRow key={template.slug} template={template} />)}
      </ul>
      <div className="my-templates-actions">
        <Button icon={IconPlus} onClick={() => updateCreating(true)}>새 템플릿</Button>
      </div>
      {creating && (
        <TemplateDialog label="새 템플릿" nameLabel="템플릿 이름" initial={NEW_TEMPLATE} withPurpose onSubmit={createEmptyTemplate}
          onClose={() => updateCreating(false)} />
      )}
    </section>
  )
}

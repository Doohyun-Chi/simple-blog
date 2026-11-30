import { confirm } from 'design-system'
import { useEffect, useRef } from 'react'
import type { TemplateSummary } from '../model/Template.ts'
import { useListOfTemplates } from '../model/useListOfTemplates.ts'
import { type TemplateFill, useTemplatePost } from '../model/useTemplatePost.ts'
import { TemplateDialog } from './TemplateDialog.tsx'
import { TemplatePicker } from './TemplatePicker.tsx'

const REPLACE_QUESTION = '작성 중인 내용을 템플릿으로 바꿀까요?'

interface NewPostTemplatesProps {
  title: string
  slug: string
  content: string
  /** Whether the post has been saved; from then on the row is not shown. */
  saved: boolean
  fill: (filled: TemplateFill) => void
  /** The slug of the template to start from at once, as /write?template=... asks. */
  initialTemplate?: string
}

/** Starts once from the template the page asked for, when the list is loaded and has it. */
function useInitialTemplate(templates: TemplateSummary[] | null, initialTemplate: string | undefined,
  start: (template: TemplateSummary) => void) {
  const started = useRef(false)
  useEffect(() => {
    const template = templates?.find((found) => found.slug === initialTemplate)
    if (template !== undefined && !started.current) {
      started.current = true
      start(template)
    }
  }, [templates, initialTemplate, start])
}

/**
 * The template row of a new post, with the dialog that asks for the title and slug when they are not typed yet. Choosing a
 * template over something written asks first. The row goes away once the post is saved.
 */
export function NewPostTemplates({ title, slug, content, saved, fill, initialTemplate }: NewPostTemplatesProps) {
  const list = useListOfTemplates()
  const post = useTemplatePost({ title, slug, written: content.trim() !== '', saved, fill })
  const templates = list.state === 'loaded' ? list.value.templates : null
  useInitialTemplate(templates, initialTemplate, (template) => void post.choose(template, () => confirm(REPLACE_QUESTION)))
  const asking = post.asking
  if (templates === null || saved) {
    return null
  }
  return (
    <>
      <TemplatePicker templates={templates} chosen={post.chosen} busy={post.busy} failed={post.failure !== null}
        onChoose={(template) => void post.choose(template, () => confirm(REPLACE_QUESTION))} />
      {asking !== null && (
        <TemplateDialog label="템플릿으로 새 글 쓰기" nameLabel="제목" initial={asking.fields} withPurpose={false}
          onSubmit={(fields) => post.copy(asking.template, fields)} onClose={post.cancel} />
      )}
    </>
  )
}

import { IconTemplate } from '@tabler/icons-react'
import { confirm, IconButton } from 'design-system'
import { useEffect, useRef } from 'react'
import type { TemplateSummary } from '../model/Template.ts'
import { useListOfTemplates } from '../model/useListOfTemplates.ts'
import { type TemplateFill, useTemplatePost } from '../model/useTemplatePost.ts'
import { TemplateChooserDialog } from './TemplateChooserDialog.tsx'

const REPLACE_QUESTION = '작성 중인 내용을 템플릿으로 바꿀까요?'

interface NewPostTemplatesProps {
  title: string
  slug: string
  content: string
  /** Whether the post has been saved; from then on there is nothing to choose. */
  saved: boolean
  fill: (filled: TemplateFill) => void
  /** The slug of the template to choose at first, as /write?template=... asks. */
  initialTemplate?: string
}

/** Opens the popup once, when the templates are loaded, there are some and nothing is written yet. */
function useOpenAtFirst(templates: TemplateSummary[] | null, written: boolean, open: () => void) {
  const opened = useRef(false)
  useEffect(() => {
    if (!opened.current && templates !== null && templates.length > 0 && !written) {
      opened.current = true
      open()
    }
  }, [templates, written, open])
}

/**
 * 템플릿 선택 beside the title of a new post: the template popup opens by itself when the writer has templates to choose
 * from, and the button opens it again until the post is saved. Nothing is shown when there is no template.
 */
export function NewPostTemplates({ title, slug, content, saved, fill, initialTemplate }: NewPostTemplatesProps) {
  const list = useListOfTemplates()
  const written = content.trim() !== ''
  const post = useTemplatePost({ written, saved, fill })
  const templates = list.state === 'loaded' ? list.value.templates : null
  useOpenAtFirst(templates, written, post.open)
  if (templates === null || templates.length === 0 || saved) {
    return null
  }
  const initialChoice = post.chosen ?? templates.find((template) => template.slug === initialTemplate)?.slug ?? null
  return (
    <>
      <IconButton icon={IconTemplate} label="템플릿 선택" onClick={post.open} />
      {post.choosing && (
        <TemplateChooserDialog templates={templates} initialChoice={initialChoice} post={{ title, slug }} onClose={post.close}
          onStart={(template, start) => post.start(template, start, () => confirm(REPLACE_QUESTION))} />
      )}
    </>
  )
}

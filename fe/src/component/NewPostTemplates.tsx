import { IconTemplate } from '@tabler/icons-react'
import { confirm, IconButton } from 'design-system'
import { useEffect, useRef } from 'react'
import type { TemplateList, TemplateSummary } from '../model/Template.ts'
import { homePathOf, storedSelectedCircle } from '../model/selectedCircle.ts'
import { useListOfTemplates } from '../model/useListOfTemplates.ts'
import type { Remote } from '../model/useRemote.ts'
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
  /** Called when the popup closed after a start, 빈 글 included. */
  onStarted?: () => void
  /** The slug of the template to choose at first, as /write?template=... asks. */
  initialTemplate?: string
}

/**
 * Goes back to the page the writer came from on this site, else the selected circle's main page or home (#149): 취소 of the popup
 * a new post opened with.
 */
function leaveNewPost() {
  if (document.referrer.startsWith(`${window.location.origin}/`)) {
    window.history.back()
  } else {
    window.location.assign(homePathOf(storedSelectedCircle()))
  }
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

/** The templates once loaded; null while loading or when loading failed. */
function loadedTemplates(list: Remote<TemplateList>): TemplateSummary[] | null {
  return list.state === 'loaded' ? list.value.templates : null
}

/** Whether there is anything to choose: templates are loaded, there is at least one, and the post has not been saved. */
function offersTemplates(templates: TemplateSummary[] | null, saved: boolean): templates is TemplateSummary[] {
  return templates !== null && templates.length > 0 && !saved
}

/** The choice the popup starts with: what was chosen last, else the template the page asked for, else 빈 글 (null). */
function initialChoiceOf(chosen: string | null, templates: TemplateSummary[], initialTemplate: string | undefined): string | null {
  return chosen ?? templates.find((template) => template.slug === initialTemplate)?.slug ?? null
}

/** What 취소 does: the popup the page opened with leaves the page, a reopened one only closes. */
function cancelOf(first: boolean, close: () => void): () => void {
  return first ? leaveNewPost : close
}

/**
 * 템플릿 선택 beside the title of a new post: the template popup opens by itself when the writer has templates to choose
 * from, and 취소 there goes back to the page the writer came from. The button opens it again until the post is saved, and
 * 취소 then only closes it, so what is written stays. Nothing is shown when there is no template.
 */
export function NewPostTemplates({ title, slug, content, saved, fill, onStarted, initialTemplate }: NewPostTemplatesProps) {
  const list = useListOfTemplates()
  const written = content.trim() !== ''
  const post = useTemplatePost({ written, saved, fill, onStarted })
  const templates = loadedTemplates(list)
  useOpenAtFirst(templates, written, post.openAtFirst)
  if (!offersTemplates(templates, saved)) {
    return null
  }
  return (
    <>
      <IconButton icon={IconTemplate} label="템플릿 선택" onClick={post.open} />
      {post.choosing && (
        <TemplateChooserDialog templates={templates} initialChoice={initialChoiceOf(post.chosen, templates, initialTemplate)}
          post={{ title, slug }} onClose={cancelOf(post.first, post.close)}
          onStart={(template, start) => post.start(template, start, () => confirm(REPLACE_QUESTION))} />
      )}
    </>
  )
}

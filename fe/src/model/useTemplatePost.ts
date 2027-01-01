import { useEffect, useRef, useState } from 'react'
import type { IntegrationType } from './integration.ts'
import type { TemplateSummary } from './Template.ts'
import { createPostOfTemplate, discardCopiedMedia } from './templateApi.ts'

/** What the editor of a new post is filled with from a template: the title and slug, the content, its hash tags and integrations. */
export interface TemplateFill {
  title: string
  slug: string
  content: string
  hashTags: string
  integrations: IntegrationType[]
}

/** The title and slug a new post is started with. */
export interface PostStart {
  title: string
  slug: string
}

interface TemplatePostOptions {
  /** Whether the body has anything written in it, which starting from a template would replace. */
  written: boolean
  /** Whether the post has been saved: from then on it shows the copied images, so they are no longer discarded. */
  saved: boolean
  /** Puts the copied template into the editor. */
  fill: (filled: TemplateFill) => void
  /** Called when a start has finished and the popup closed, whether or not it changed the editor. */
  onStarted?: () => void
}

/**
 * Starting a new post from a template in the template popup (open while `choosing`). Starting from one copies it, images
 * included, for the post's title and slug and fills the editor; 빈 글 keeps the editor as it is, or empties it when it held a
 * template. Replacing what is written asks first. While the post has never been saved the images copied for it are
 * discarded when another start replaces them or the page is left.
 */
export function useTemplatePost({ written, saved, fill, onStarted }: TemplatePostOptions) {
  const [choosing, updateChoosing] = useState(false)
  const [first, updateFirst] = useState(false)
  const [chosen, updateChosen] = useState<string | null>(null)
  const copies = useCopiedMedia(saved)
  function blank(start: PostStart) {
    if (chosen !== null) {
      copies.replace([])
      fill({ ...start, content: '', hashTags: '', integrations: [] })
    }
  }
  async function copy(template: TemplateSummary, start: PostStart) {
    const post = await createPostOfTemplate(template.slug, start)
    copies.replace(post.medias)
    fill({ ...start, content: post.content, hashTags: post.hashTags, integrations: post.integrations })
  }
  /** Starts from the template, or 빈 글 for null; a failure is thrown for the popup to show. */
  async function start(template: TemplateSummary | null, post: PostStart, confirmed: () => Promise<boolean>) {
    const replacing = written && (template !== null || chosen !== null)
    if (replacing && !(await confirmed())) {
      return
    }
    await (template === null ? blank(post) : copy(template, post))
    updateChosen(template?.slug ?? null)
    updateChoosing(false)
    updateFirst(false)
    onStarted?.()
  }
  function open(atFirst: boolean) {
    updateFirst(atFirst)
    updateChoosing(true)
  }
  return {
    choosing, chosen, start,
    /** Whether the popup is the one opened by itself when the page was opened, whose 취소 leaves the page. */
    first,
    openAtFirst: () => open(true),
    open: () => open(false),
    close: () => updateChoosing(false),
  }
}

/** The images copied for the post: discarded when replaced or when the page is left, unless the post has been saved. */
function useCopiedMedia(saved: boolean) {
  const slugs = useRef<string[]>([])
  const savedNow = useRef(saved)
  useEffect(() => {
    savedNow.current = saved
    if (saved) {
      slugs.current = []
    }
  }, [saved])
  useEffect(() => {
    const leave = () => {
      if (!savedNow.current) {
        discardCopiedMedia(slugs.current)
        slugs.current = []
      }
    }
    window.addEventListener('pagehide', leave)
    return () => {
      window.removeEventListener('pagehide', leave)
      leave()
    }
  }, [])
  return {
    replace(next: string[]) {
      if (!savedNow.current) {
        discardCopiedMedia(slugs.current)
      }
      slugs.current = next
    },
  }
}

import { useEffect, useRef, useState } from 'react'
import type { TemplatePost, TemplateSummary } from './Template.ts'
import { createPostOfTemplate, discardCopiedMedia } from './templateApi.ts'
import type { TemplateFields } from './useTemplateForm.ts'

/** What the editor of a new post is filled with from a template: the title and slug, the content and its hash tags. */
export interface TemplateFill {
  title: string
  slug: string
  content: string
  hashTags: string
}

interface TemplatePostOptions {
  /** The title and slug typed so far; a template is copied for them, or they are asked for first. */
  title: string
  slug: string
  /** Whether the body has anything written in it, which choosing a template would replace. */
  written: boolean
  /** Whether the post has been saved: from then on it shows the copied images, so they are no longer discarded. */
  saved: boolean
  /** Puts the copied template into the editor. */
  fill: (filled: TemplateFill) => void
}

/** Why copying a template failed. */
export type TemplatePostFailure = 'failed'

/**
 * Starting a new post from a template. Choosing one copies it, images included, for the post's title and slug (asked for
 * first while `asking` is set) and fills the editor; choosing 빈 글 empties the body. While the post has never been saved the
 * images copied for it are discarded when another choice replaces them or the page is left.
 */
export function useTemplatePost({ title, slug, written, saved, fill }: TemplatePostOptions) {
  const [chosen, updateChosen] = useState<string | null>(null)
  const [asking, updateAsking] = useState<{ template: TemplateSummary; fields: TemplateFields } | null>(null)
  const [busy, updateBusy] = useState(false)
  const [failure, updateFailure] = useState<TemplatePostFailure | null>(null)
  const copies = useCopiedMedia(saved)
  async function copy(template: TemplateSummary, fields: TemplateFields) {
    updateBusy(true)
    updateFailure(null)
    try {
      const post: TemplatePost = await createPostOfTemplate(template.slug, { title: fields.name, slug: fields.slug })
      copies.replace(post.medias)
      fill({ title: fields.name, slug: fields.slug, content: post.content, hashTags: post.hashTags })
      updateChosen(template.slug)
      updateAsking(null)
    } finally {
      updateBusy(false)
    }
  }
  async function choose(template: TemplateSummary | null, confirmed: () => Promise<boolean>) {
    if (written && !(await confirmed())) {
      return
    }
    if (template === null) {
      copies.replace([])
      fill({ title, slug, content: '', hashTags: '' })
      updateChosen(null)
    } else if (title.trim() === '' || slug === '') {
      updateAsking({ template, fields: { name: title, slug, purpose: '' } })
    } else {
      await copy(template, { name: title, slug, purpose: '' }).catch((error: unknown) => {
        console.error(error)
        updateFailure('failed')
      })
    }
  }
  return { chosen, asking, busy, failure, choose, copy, cancel: () => updateAsking(null) }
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

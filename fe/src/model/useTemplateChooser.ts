import { useState } from 'react'
import { ApiError } from './apiClient.ts'
import { cleanSlug, POST_SLUG_MAX_LENGTH } from './Post.ts'
import { startValueOf, type TemplateSummary } from './Template.ts'
import type { PostStart } from './useTemplatePost.ts'

/** Why starting from a template failed, in the terms the writer can act on. */
export type TemplateChooserFailure = 'invalid' | 'duplicate' | 'missing' | 'failed'

const FAILURE_OF_STATUS: Record<number, TemplateChooserFailure> = { 400: 'invalid', 404: 'missing', 409: 'duplicate' }

function failureOf(error: unknown): TemplateChooserFailure {
  return error instanceof ApiError ? (FAILURE_OF_STATUS[error.status] ?? 'failed') : 'failed'
}

interface TemplateChooserOptions {
  templates: TemplateSummary[]
  /** The slug of the template chosen at first; null for 빈 글. */
  initialChoice: string | null
  /** The title and slug typed in the editor so far, which the popup starts with. */
  post: PostStart
  onStart: (template: TemplateSummary | null, post: PostStart) => Promise<void>
}

/**
 * The template popup's choice, 빈 글 (null) or a template, and the title and slug a template is copied for, since its images
 * are named after the slug. A template with patterns fills the two fields with the title and slug the backend made of them for
 * today (`startTitle`, `startSlug`), but only while a field is empty or still holds the previous choice's start value: what
 * the writer typed is never replaced. Starting waits while it runs, and a failure is kept for the popup to show.
 */
export function useTemplateChooser({ templates, initialChoice, post, onStart }: TemplateChooserOptions) {
  const [choice, updateChoice] = useState<string | null>(initialChoice)
  const template = templates.find((found) => found.slug === choice) ?? null
  const [title, updateTitle] = useState(() => startValueOf(post.title, null, template?.startTitle ?? null))
  const [slug, updateSlug] = useState(() => startValueOf(post.slug, null, template?.startSlug ?? null))
  const [busy, updateBusy] = useState(false)
  const [failure, updateFailure] = useState<TemplateChooserFailure | null>(null)
  function choose(next: string | null) {
    const chosen = templates.find((found) => found.slug === next) ?? null
    updateTitle((typed) => startValueOf(typed, template?.startTitle ?? null, chosen?.startTitle ?? null))
    updateSlug((typed) => startValueOf(typed, template?.startSlug ?? null, chosen?.startSlug ?? null))
    updateChoice(next)
  }
  async function start() {
    updateBusy(true)
    updateFailure(null)
    try {
      await onStart(template, { title: title.trim(), slug })
    } catch (error: unknown) {
      console.error(error)
      updateFailure(failureOf(error))
    } finally {
      updateBusy(false)
    }
  }
  return {
    choice, title, slug, busy, failure, start,
    choose,
    editTitle: updateTitle,
    editSlug: (typed: string) => updateSlug(cleanSlug(typed).slice(0, POST_SLUG_MAX_LENGTH)),
    /** Whether the title and slug are asked for: only for a template. */
    asksPost: template !== null,
    canStart: !busy && (template === null || (title.trim() !== '' && slug !== '')),
  }
}

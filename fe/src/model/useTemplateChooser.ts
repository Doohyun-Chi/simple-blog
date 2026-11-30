import { useState } from 'react'
import { ApiError } from './apiClient.ts'
import { cleanSlug, POST_SLUG_MAX_LENGTH } from './Post.ts'
import type { TemplateSummary } from './Template.ts'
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
 * are named after the slug. Starting waits while it runs, and a failure is kept for the popup to show.
 */
export function useTemplateChooser({ templates, initialChoice, post, onStart }: TemplateChooserOptions) {
  const [choice, updateChoice] = useState<string | null>(initialChoice)
  const [title, updateTitle] = useState(post.title)
  const [slug, updateSlug] = useState(post.slug)
  const [busy, updateBusy] = useState(false)
  const [failure, updateFailure] = useState<TemplateChooserFailure | null>(null)
  const template = templates.find((found) => found.slug === choice) ?? null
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
    choose: updateChoice,
    editTitle: updateTitle,
    editSlug: (typed: string) => updateSlug(cleanSlug(typed).slice(0, POST_SLUG_MAX_LENGTH)),
    /** Whether the title and slug are asked for: only for a template. */
    asksPost: template !== null,
    canStart: !busy && (template === null || (title.trim() !== '' && slug !== '')),
  }
}

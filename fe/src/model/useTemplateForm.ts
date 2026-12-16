import { useState } from 'react'
import { ApiError } from './apiClient.ts'
import { cleanSlug, POST_SLUG_MAX_LENGTH } from './Post.ts'

/** What the template dialog asks for: a name (or the title of a new post), a slug, and for a template its purpose and patterns. */
export interface TemplateFields {
  name: string
  slug: string
  purpose: string
  titlePattern: string
  slugPattern: string
}

/** Why the dialog's request failed, in the terms the writer can act on. */
export type TemplateFormFailure = 'invalid' | 'duplicate' | 'expired' | 'forbidden' | 'missing' | 'failed'

const FAILURE_OF_STATUS: Record<number, TemplateFormFailure> = {
  400: 'invalid',
  401: 'expired',
  403: 'forbidden',
  404: 'missing',
  409: 'duplicate',
}

function failureOf(error: unknown): TemplateFormFailure {
  return error instanceof ApiError ? (FAILURE_OF_STATUS[error.status] ?? 'failed') : 'failed'
}

/**
 * The fields of the template dialog and its submit: the slug keeps only the characters a slug may have, the buttons wait
 * while the request runs, and a failure is kept for the dialog to show.
 */
export function useTemplateForm(initial: TemplateFields, onSubmit: (fields: TemplateFields) => Promise<void>) {
  const [fields, updateFields] = useState(initial)
  const [busy, updateBusy] = useState(false)
  const [failure, updateFailure] = useState<TemplateFormFailure | null>(null)
  async function submit() {
    updateBusy(true)
    updateFailure(null)
    try {
      await onSubmit({ ...fields, name: fields.name.trim(), purpose: fields.purpose.trim() })
    } catch (error: unknown) {
      console.error(error)
      updateFailure(failureOf(error))
    } finally {
      updateBusy(false)
    }
  }
  return {
    ...fields,
    editName: (name: string) => updateFields((now) => ({ ...now, name })),
    editSlug: (slug: string) => updateFields((now) => ({ ...now, slug: cleanSlug(slug).slice(0, POST_SLUG_MAX_LENGTH) })),
    editPurpose: (purpose: string) => updateFields((now) => ({ ...now, purpose })),
    editTitlePattern: (titlePattern: string) => updateFields((now) => ({ ...now, titlePattern })),
    editSlugPattern: (slugPattern: string) => updateFields((now) => ({ ...now, slugPattern })),
    canSubmit: fields.name.trim() !== '' && fields.slug !== '' && !busy,
    busy,
    failure,
    submit,
  }
}

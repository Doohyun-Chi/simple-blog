import { useState } from 'react'
import type { PostInput } from './Post.ts'
import { updateTemplate } from './templateApi.ts'

/** What the editor of a template shows above the title: its purpose as typed, and whether keeping it failed. */
export interface TemplateInfo {
  purpose: string
  editPurpose: (purpose: string) => void
  failed: boolean
}

/**
 * The save of a template's editor: the post is saved as any other, then the template list's name (the title) and purpose
 * are kept with `PUT /public/api/v1/templates/{slug}`. For anything else the save is left as it is and there is no info.
 */
export function useTemplateSave(onSave: (input: PostInput) => Promise<boolean>, purpose: string | null | undefined) {
  const [typed, updateTyped] = useState(purpose ?? '')
  const [failed, updateFailed] = useState(false)
  async function save(input: PostInput): Promise<boolean> {
    if (!(await onSave(input))) {
      return false
    }
    try {
      await updateTemplate(input.slug, { name: input.title, purpose: typed.trim() === '' ? undefined : typed.trim() })
      updateFailed(false)
      return true
    } catch (error: unknown) {
      console.error(error)
      updateFailed(true)
      return false
    }
  }
  if (purpose === undefined) {
    return { save: onSave, info: undefined }
  }
  return { save, info: { purpose: typed, editPurpose: updateTyped, failed } satisfies TemplateInfo }
}

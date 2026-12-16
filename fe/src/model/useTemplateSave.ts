import { useState } from 'react'
import type { PostInput } from './Post.ts'
import { optionalOf, type TemplateKept } from './Template.ts'
import { updateTemplate } from './templateApi.ts'

/** What the editor of a template shows above the title: its purpose and patterns as typed, and whether keeping them failed. */
export interface TemplateInfo {
  purpose: string
  editPurpose: (purpose: string) => void
  titlePattern: string
  editTitlePattern: (pattern: string) => void
  slugPattern: string
  editSlugPattern: (pattern: string) => void
  failed: boolean
}

/** The purpose and the patterns of a template as the writer types them, starting from what the template keeps. */
function useTypedTemplate(kept: TemplateKept | undefined) {
  const [purpose, editPurpose] = useState(kept?.purpose ?? '')
  const [titlePattern, editTitlePattern] = useState(kept?.titlePattern ?? '')
  const [slugPattern, editSlugPattern] = useState(kept?.slugPattern ?? '')
  return { purpose, editPurpose, titlePattern, editTitlePattern, slugPattern, editSlugPattern }
}

/**
 * The save of a template's editor: the post is saved as any other, then the template list's name (the title), purpose and
 * patterns are kept with `PUT /public/api/v1/templates/{slug}`, which replaces all of them. For anything else the save is left
 * as it is and there is no info.
 */
export function useTemplateSave(onSave: (input: PostInput) => Promise<boolean>, kept: TemplateKept | undefined) {
  const typed = useTypedTemplate(kept)
  const [failed, updateFailed] = useState(false)
  async function save(input: PostInput): Promise<boolean> {
    if (!(await onSave(input))) {
      return false
    }
    try {
      await updateTemplate(input.slug, {
        name: input.title,
        purpose: optionalOf(typed.purpose.trim()),
        titlePattern: optionalOf(typed.titlePattern),
        slugPattern: optionalOf(typed.slugPattern),
      })
      updateFailed(false)
      return true
    } catch (error: unknown) {
      console.error(error)
      updateFailed(true)
      return false
    }
  }
  return kept === undefined ? { save: onSave, info: undefined } : { save, info: { ...typed, failed } satisfies TemplateInfo }
}

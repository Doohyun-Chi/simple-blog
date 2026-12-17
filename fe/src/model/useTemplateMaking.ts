import { useState } from 'react'
import type { TemplateSummary } from './Template.ts'
import { optionalOf, templateSlugOf } from './Template.ts'
import { createTemplate } from './templateApi.ts'
import type { TemplateFields } from './useTemplateForm.ts'

interface TemplateMakingOptions {
  /** The post's title and saved slug, which the template is made from. */
  title: string
  savedSlug: string
  /** Whether the editor holds changes not saved yet. */
  unsaved: boolean
  /** Saves the post; answers whether it was saved. */
  save: () => Promise<boolean>
}

/**
 * 템플릿으로 만들기 in the editor of a saved post: saves what is not saved yet, then asks for the template's name, slug,
 * purpose and patterns (the dialog is open while `asking` is set), and makes the template from the saved post. `made` is the template
 * made last, for the editor to link to.
 */
export function useTemplateMaking({ title, savedSlug, unsaved, save }: TemplateMakingOptions) {
  const [asking, updateAsking] = useState<TemplateFields | null>(null)
  const [made, updateMade] = useState<TemplateSummary | null>(null)
  async function start() {
    if (unsaved && !(await save())) {
      return
    }
    updateMade(null)
    updateAsking({ name: title, slug: templateSlugOf(savedSlug), purpose: '', titlePattern: '', slugPattern: '' })
  }
  async function make(fields: TemplateFields) {
    const template = await createTemplate({
      sourceSlug: savedSlug,
      name: fields.name,
      slug: fields.slug,
      purpose: optionalOf(fields.purpose),
      titlePattern: optionalOf(fields.titlePattern),
      slugPattern: optionalOf(fields.slugPattern),
    })
    updateAsking(null)
    updateMade(template)
  }
  return { asking, made, start, make, cancel: () => updateAsking(null) }
}

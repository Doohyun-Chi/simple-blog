import { cleanSlug, POST_SLUG_MAX_LENGTH, type PostStatus } from './Post.ts'

/** Mirrors `TemplateSummary` in be/apispec.yaml: a template as the template list shows it. */
export interface TemplateSummary {
  /** The slug of the template's post, as readers see it. */
  slug: string
  name: string
  /** What the template is for; null when none was given. */
  purpose: string | null
  status: PostStatus
  /** Whether the visitor wrote it, and so may edit it. */
  mine: boolean
  /** The nick name its author has set; null when there is none. */
  author: string | null
  modified: string
}

/** Mirrors `TemplateList` in be/apispec.yaml: the visitor's own templates, then the published ones of others. */
export interface TemplateList {
  templates: TemplateSummary[]
}

/** Mirrors `TemplateInput` in be/apispec.yaml. Without `sourceSlug` the template starts empty. */
export interface TemplateInput {
  sourceSlug?: string
  name: string
  slug: string
  purpose?: string
}

/** Mirrors `TemplateUpdate` in be/apispec.yaml. */
export interface TemplateUpdate {
  name: string
  purpose?: string
}

/** Mirrors `TemplatePostInput` in be/apispec.yaml: the new post a template is copied for. */
export interface TemplatePostInput {
  title: string
  slug: string
}

/** Mirrors `TemplatePost` in be/apispec.yaml: the copied content, its hash tags and the media items made for it. */
export interface TemplatePost {
  content: string
  hashTags: string
  medias: string[]
}

/** The longest purpose. Mirrors `maxLength` of `TemplateInput.purpose` in be/apispec.yaml; enforced by the backend. */
export const TEMPLATE_PURPOSE_MAX_LENGTH = 500

/** The prefix offered for a template's slug, so it does not take the slug a post would want. */
const TEMPLATE_SLUG_PREFIX = 'template-'

/** The slug offered for a template made from a post: `template-` and the post's slug, cut to the longest slug. */
export function templateSlugOf(postSlug: string): string {
  return cleanSlug(`${TEMPLATE_SLUG_PREFIX}${postSlug}`).slice(0, POST_SLUG_MAX_LENGTH)
}

/** The visitor's own templates in a list. */
export function ownTemplatesOf(list: TemplateList): TemplateSummary[] {
  return list.templates.filter((template) => template.mine)
}

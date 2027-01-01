import { cleanSlug } from 'design-system'
import type { IntegrationType } from './integration.ts'
import { POST_SLUG_MAX_LENGTH, POST_TITLE_MAX_LENGTH, type PostStatus } from './Post.ts'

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
  /** The title and slug patterns with their placeholders; null when none. */
  titlePattern: string | null
  slugPattern: string | null
  /** The patterns filled by the backend for a post started today by the visitor (KST, the visitor's nick); null without a pattern. */
  startTitle: string | null
  startSlug: string | null
  modified: string
  /** The integrations the template connects; a post started from it gets them as a copy. Empty when none. */
  integrations: IntegrationType[]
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
  titlePattern?: string
  slugPattern?: string
}

/** Mirrors `TemplateUpdate` in be/apispec.yaml. */
export interface TemplateUpdate {
  name: string
  purpose?: string
  titlePattern?: string
  slugPattern?: string
}

/**
 * What a template's editor keeps besides its name: the purpose and the two patterns, null when none. `PUT` replaces all of
 * them, so what the writer does not change is sent back as it was read.
 */
export interface TemplateKept {
  purpose: string | null
  titlePattern: string | null
  slugPattern: string | null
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
  /** The integrations of the template, which the new post is saved with. */
  integrations: IntegrationType[]
}

/** The longest title pattern, the length of a title. Mirrors `maxLength` of `TemplateInput.titlePattern` in be/apispec.yaml. */
export const TEMPLATE_TITLE_PATTERN_MAX_LENGTH = POST_TITLE_MAX_LENGTH

/** The longest slug pattern, the length of a slug. Mirrors `maxLength` of `TemplateInput.slugPattern` in be/apispec.yaml. */
export const TEMPLATE_SLUG_PATTERN_MAX_LENGTH = POST_SLUG_MAX_LENGTH

/** The longest purpose. Mirrors `maxLength` of `TemplateInput.purpose` in be/apispec.yaml; enforced by the backend. */
export const TEMPLATE_PURPOSE_MAX_LENGTH = 500

/** The prefix offered for a template's slug, so it does not take the slug a post would want. */
const TEMPLATE_SLUG_PREFIX = 'template-'

/** The slug offered for a template made from a post: `template-` and the post's slug, cut to the longest slug. */
export function templateSlugOf(postSlug: string): string {
  return cleanSlug(`${TEMPLATE_SLUG_PREFIX}${postSlug}`).slice(0, POST_SLUG_MAX_LENGTH)
}

/** What the editor of a template keeps, read from the template as listed; all null when it is not listed. */
export function keptOf(template: TemplateSummary | undefined): TemplateKept {
  return { purpose: template?.purpose ?? null, titlePattern: template?.titlePattern ?? null, slugPattern: template?.slugPattern ?? null }
}

/** A purpose or pattern as the request carries it: left out, so removed, when blank. */
export function optionalOf(typed: string): string | undefined {
  return typed.trim() === '' ? undefined : typed
}

/**
 * The title or slug field after another template is chosen. The start value of the previous template (null for none) is not
 * what the writer typed, so it is replaced by the next one's; an empty field is filled; anything else the writer typed stays.
 */
export function startValueOf(typed: string, previousStart: string | null, nextStart: string | null): string {
  return typed === '' || typed === previousStart ? (nextStart ?? '') : typed
}

/** The visitor's own templates in a list. */
export function ownTemplatesOf(list: TemplateList): TemplateSummary[] {
  return list.templates.filter((template) => template.mine)
}

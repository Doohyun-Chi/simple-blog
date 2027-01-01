/**
 * Values of `IntegrationType` in be/apispec.yaml: an extra feature connected to a post or a template. Only ARCHITECTURE exists for
 * now; a new kind is added here and in INTEGRATION_INFO, which the type checks for every kind.
 */
export const IntegrationType = { ARCHITECTURE: 'ARCHITECTURE' } as const
export type IntegrationType = (typeof IntegrationType)[keyof typeof IntegrationType]

/** What the screen shows of one kind: its name, what it does in the dialog of a post and of a template, and its address. */
export interface IntegrationInfo {
  label: string
  postDescription: string
  templateDescription: string
  /** The address of the kind's page for a saved post, given the post's saved slug. */
  pathOf: (slug: string) => string
}

/** The label, descriptions and address of every kind. A kind missing here does not compile. */
export const INTEGRATION_INFO: { readonly [kind in IntegrationType]: IntegrationInfo } = {
  [IntegrationType.ARCHITECTURE]: {
    label: 'ARCHITECTURE',
    postDescription: '설계 결정(ADR)과 작업 기록(Worklog)을 이 글에 연결합니다.',
    templateDescription: '이 템플릿으로 시작한 새 글에 설계 결정(ADR)과 작업 기록(Worklog)을 연결합니다.',
    pathOf: (slug) => `/post/${slug}/architecture`,
  },
}

/** Every kind, in the order the dialog lists them. */
export const INTEGRATION_TYPES: readonly IntegrationType[] = Object.values(IntegrationType)

/** Whether two lists hold the same kinds, in any order; a repeated kind counts once. */
export function sameIntegrations(left: readonly IntegrationType[], right: readonly IntegrationType[]): boolean {
  const a = new Set(left)
  const b = new Set(right)
  return a.size === b.size && [...a].every((kind) => b.has(kind))
}

/**
 * The list after the latest saved post was read beside the writer's change: a list the latest post did not change gives way to
 * the writer's, otherwise the latest post's list stands (the same rule as a field that both sides changed, without a choice).
 */
export function mergedIntegrations(mine: readonly IntegrationType[], base: readonly IntegrationType[],
  theirs: readonly IntegrationType[]): IntegrationType[] {
  return [...(sameIntegrations(theirs, base) ? mine : theirs)]
}

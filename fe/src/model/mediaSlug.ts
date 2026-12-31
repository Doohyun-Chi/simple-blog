/** The longest slug of an image; mirrors `MediaRename.slug` in be/apispec.yaml. */
export const MEDIA_SLUG_MAX_LENGTH = 100

const EDGE_DASHES = /^-+|-+$/g

/** The slug to send for what was typed, without dashes at its ends, which the backend refuses. The input keeps it to slug characters. */
export function trimmedMediaSlug(typed: string): string {
  return typed.replace(EDGE_DASHES, '')
}

/** Mirrors `Hashtag` in be/apispec.yaml: a tag of the tag cloud. */
export interface Hashtag {
  /** The spelling the tag was first saved with, without the #. */
  word: string
  /** How many posts carry the tag. */
  count: number
}

/** Mirrors `HashtagList` in be/apispec.yaml, the answer of `GET /public/api/v1/hashtags`. */
export interface HashtagList {
  hashtags: Hashtag[]
}

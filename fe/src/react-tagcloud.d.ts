declare module 'react-tagcloud' {
  import type { ReactNode } from 'react'

  /** A word of the cloud: `count` decides its size between minSize and maxSize. */
  export interface CloudTag {
    value: string
    count: number
    key?: string
  }

  export interface TagCloudProps {
    tags: CloudTag[]
    minSize: number
    maxSize: number
    /** Draws one word; `size` is its font size in px and `color` the random color. Give the element a `key`. */
    renderer?: (tag: CloudTag, size: number, color: string) => ReactNode
    /** Whether the words are shuffled, which is the default. */
    shuffle?: boolean
    disableRandomColor?: boolean
    randomSeed?: number
    className?: string
  }

  export function TagCloud(props: TagCloudProps): ReactNode
}

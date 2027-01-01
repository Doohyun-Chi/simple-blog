import { hashTagsOf, PostQueryType } from '../model/Post.ts'
import { searchPath } from '../model/routePath.ts'
import './HashTagList.css'

interface HashTagListProps {
  /** The hash tags as the backend stores them, separated by commas or whitespace, without the # prefix. */
  hashTags: string
}

/** The hash tags of a post, each a link with a # prefix to the posts of the tag. Nothing when there are none. */
export function HashTagList({ hashTags }: HashTagListProps) {
  const tags = hashTagsOf(hashTags)
  if (tags.length === 0) {
    return null
  }
  return (
    <ul className="hash-tag-list">
      {tags.map((tag) => (
        <li key={tag.toLowerCase()}><a className="hash-tag" href={searchPath(tag, PostQueryType.TAG)}>#{tag}</a></li>
      ))}
    </ul>
  )
}

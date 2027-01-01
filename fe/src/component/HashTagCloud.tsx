import { type CloudTag, TagCloud } from 'react-tagcloud'
import type { Hashtag } from '../model/Hashtag.ts'
import { PostQueryType } from '../model/Post.ts'
import { searchPath } from '../model/routePath.ts'
import './HashTagCloud.css'

interface HashTagCloudProps {
  hashtags: Hashtag[]
}

const MIN_SIZE_PX = 14
const MAX_SIZE_PX = 48

/** A word of the cloud: a link to the posts of the tag, sized by the number of posts and showing that number as its title. */
function renderWord(tag: CloudTag, size: number) {
  return (
    <a key={tag.value} className="hash-tag-cloud-word" href={searchPath(tag.value, PostQueryType.TAG)} title={`${tag.count}개의 글`}
      style={{ fontSize: size }}>
      {tag.value}
    </a>
  )
}

/** The tags as a cloud, the more posts a tag has the bigger its word. Nothing but the words: how they look is decided after use. */
export function HashTagCloud({ hashtags }: HashTagCloudProps) {
  const tags = hashtags.map((hashtag) => ({ value: hashtag.word, count: hashtag.count }))
  return <TagCloud className="hash-tag-cloud" tags={tags} minSize={MIN_SIZE_PX} maxSize={MAX_SIZE_PX} renderer={renderWord}
    disableRandomColor />
}

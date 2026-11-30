import { type ReactNode, useState } from 'react'
import { MinePostsToggle } from '../component/MinePostsToggle.tsx'
import { PostSummaryList } from '../component/PostSummaryList.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { PostListScope, type PostQueryType } from '../model/Post.ts'
import { useListOfPostPage } from '../model/useListOfPosts.ts'
import { usePostListPaging } from '../model/usePostListPaging.ts'

interface PostListPageProps {
  /** 글 목록 or 검색 목록. */
  title: string
  /** The search; none lists every post. */
  search?: { queryType: PostQueryType; query: string }
  condition?: ReactNode
  loadingText: string
  failedText: string
  /** Whether 내 글만 is offered, which lists only the signed-in visitor's own posts. */
  offersMine?: boolean
}

/**
 * One page of the list view, as rows or as cards, with PREV and NEXT; it starts over at the first page when the search or
 * 내 글만 changes.
 */
export function PostListPage({ title, search, condition, loadingText, failedText, offersMine = false }: PostListPageProps) {
  const [mine, updateMine] = useState(false)
  const scope = mine ? PostListScope.MINE : PostListScope.ALL
  const paging = usePostListPaging(JSON.stringify({ search: search ?? null, scope }))
  const page = useListOfPostPage({ ...search, offset: paging.offset, view: paging.view, scope })
  const filter = offersMine ? <MinePostsToggle mine={mine} onToggle={updateMine} /> : undefined
  switch (page.state) {
    case 'loading':
      return <StatusMessage>{loadingText}</StatusMessage>
    case 'failed':
      return <StatusMessage>{failedText}</StatusMessage>
    case 'loaded':
      return (
        <PostSummaryList title={title} condition={condition} filter={filter} posts={page.value.posts} view={paging.view}
          hasPrevious={paging.hasPrevious}
          hasNext={page.value.hasNext} onChooseView={paging.chooseView} onPrevious={paging.showPrevious} onNext={paging.showNext} />
      )
  }
}

import type { ReactNode } from 'react'
import { PostQueryType } from '../model/Post.ts'
import { PostListPage } from './PostListPage.tsx'

interface PostSearchProps {
  queryType: PostQueryType
  query: string
}

/** What is said above the results for each way of searching; the mapped type makes sure every query type has one. */
const CONDITIONS: { [T in PostQueryType]: (query: string) => ReactNode } = {
  [PostQueryType.KEYWORD]: (query) => <><q>{query}</q> 검색 결과</>,
  [PostQueryType.TAG]: (query) => <>#{query}의 글 목록</>,
}

/** The content area for /search: loads the matching posts and lists them. */
export function PostSearch({ queryType, query }: PostSearchProps) {
  return (
    <PostListPage title="검색 목록" search={{ queryType, query }} condition={CONDITIONS[queryType](query)} loadingText="검색 중…"
      failedText="검색 결과를 불러오지 못했습니다." />
  )
}

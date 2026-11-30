import { useState } from 'react'
import { PostListView } from './Post.ts'

const VIEW_STORAGE_KEY = 'post-list-view'

const VIEWS: readonly string[] = Object.values(PostListView)

/** The view the reader chose last; the given default when nothing is kept or the storage cannot be read. */
function storedView(defaultView: PostListView): PostListView {
  try {
    const stored = window.localStorage.getItem(VIEW_STORAGE_KEY)
    return stored !== null && VIEWS.includes(stored) ? (stored as PostListView) : defaultView
  } catch {
    return defaultView
  }
}

function keepView(view: PostListView) {
  try {
    window.localStorage.setItem(VIEW_STORAGE_KEY, view)
  } catch {
    // The choice just is not kept.
  }
}

/** The view of the post list, rows or cards, kept in the browser for the next visit; `defaultView` until the reader chooses one. */
export function usePostListView(defaultView: PostListView = PostListView.LIST) {
  const [view, updateView] = useState<PostListView>(() => storedView(defaultView))
  return {
    view,
    chooseView: (next: PostListView) => {
      keepView(next)
      updateView(next)
    },
  }
}

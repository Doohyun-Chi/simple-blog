import { useState } from 'react'
import { PostListView } from './Post.ts'

const VIEW_STORAGE_KEY = 'post-list-view'

/** The view the reader chose last; the list view when nothing is kept or the storage cannot be read. */
function storedView(): PostListView {
  try {
    return window.localStorage.getItem(VIEW_STORAGE_KEY) === PostListView.CARD ? PostListView.CARD : PostListView.LIST
  } catch {
    return PostListView.LIST
  }
}

function keepView(view: PostListView) {
  try {
    window.localStorage.setItem(VIEW_STORAGE_KEY, view)
  } catch {
    // The choice just is not kept.
  }
}

/** The view of the post list, rows or cards, kept in the browser for the next visit. */
export function usePostListView() {
  const [view, updateView] = useState<PostListView>(storedView)
  return {
    view,
    chooseView: (next: PostListView) => {
      keepView(next)
      updateView(next)
    },
  }
}

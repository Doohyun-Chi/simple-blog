import { editorWrapperElementRef$, searchOpen$, useCellValues, useEditorSearch, usePublisher, viewMode$ } from '@mdxeditor/editor'
import { useEffect, useState } from 'react'
import { revealInEditor } from './editorScroll.ts'

/** What the editor's search bar shows and does, on the state the searchPlugin keeps. Needs to run inside MDXEditor. */
export interface EditorFind {
  open: boolean
  /** The text searched for, as typed; the plugin hears it a moment later. */
  query: string
  changeQuery: (query: string) => void
  /** The match in focus, from 1; 0 while none is. */
  position: number
  total: number
  next: () => void
  prev: () => void
  replacement: string
  changeReplacement: (replacement: string) => void
  /** Replaces the match in focus and moves on to the next one. */
  replaceOne: () => void
  replaceAll: () => void
  close: () => void
}

/**
 * The query as the searchPlugin needs it to find the text typed. The plugin searches the body decomposed to NFKD (한 as
 * ᄒ ᅡ ᆫ) but takes the query as it is, so it is decomposed alike. The plugin reads the query as a regular expression, so
 * it is escaped after that, as NFKD can turn a full-width （ into a ( that would otherwise open a group.
 */
function pluginQueryOf(typed: string): string {
  return RegExp.escape(typed.normalize('NFKD'))
}

/** The find and replace of the body being written. The query and the replacement stay while the bar is closed. */
export function useEditorFind(): EditorFind {
  const search = useEditorSearch()
  const [query, updateQuery] = useState('')
  const [replacement, updateReplacement] = useState('')
  /** Moves the focus to the match at this place, from 1, and scrolls the editor to it. */
  const moveTo = (move: () => void, position: number) => {
    move()
    const range = search.ranges.at(position - 1)
    if (range !== undefined) {
      revealInEditor(range)
    }
  }
  const total = search.total
  return {
    open: search.isSearchOpen,
    query,
    changeQuery: (typed) => {
      updateQuery(typed)
      search.setSearch(pluginQueryOf(typed))
    },
    position: search.cursor,
    total,
    next: () => moveTo(search.next, (search.cursor % total) + 1),
    prev: () => moveTo(search.prev, search.cursor <= 1 ? total : search.cursor - 1),
    replacement,
    changeReplacement: updateReplacement,
    replaceOne: () => search.replace(replacement),
    replaceAll: () => search.replaceAll(replacement),
    close: search.closeSearch,
  }
}

/** Whether a key press is ⌘F on a Mac or Ctrl+F elsewhere. */
function isFindKey(event: KeyboardEvent): boolean {
  return (event.metaKey || event.ctrlKey) && !event.altKey && event.key.toLowerCase() === 'f'
}

/**
 * ⌘F (Ctrl+F) inside the rich editor opens its search bar instead of the browser's find. Outside the editor, and while the
 * Markdown source is shown, the browser's find is left alone.
 */
export function useFindShortcut() {
  const [wrapperRef, viewMode] = useCellValues(editorWrapperElementRef$, viewMode$)
  const publishOpen = usePublisher(searchOpen$)
  useEffect(() => {
    const wrapper = wrapperRef?.current ?? null
    if (wrapper === null || viewMode === 'source') {
      return
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (isFindKey(event)) {
        event.preventDefault()
        publishOpen(true)
      }
    }
    wrapper.addEventListener('keydown', onKeyDown)
    return () => wrapper.removeEventListener('keydown', onKeyDown)
  }, [wrapperRef, viewMode, publishOpen])
}

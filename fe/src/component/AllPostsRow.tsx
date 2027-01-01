import { IconLayoutSidebarRightCollapse, IconList } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { useContext } from 'react'
import { AsideHide } from '../model/asideShown.ts'
import { LIST_PATH } from '../model/routePath.ts'
import { FeedLink } from './FeedLink.tsx'
import './RecentPostList.css'

/**
 * The link to all posts, the feed logo beside it, and the button that hides the info area, in the row at the foot of the
 * info area. It shows while the recent posts load or after they fail, so the hide button is always there.
 */
export function AllPostsRow() {
  const hide = useContext(AsideHide)
  return (
    <ul className="recent-post-list recent-post-list-links">
      <li className="recent-post-list-all-row">
        <a className="recent-post-list-link recent-post-list-all" href={LIST_PATH}>
          <IconList className="recent-post-list-icon" size="1em" aria-hidden="true" /> 전체 글 목록
        </a>
        <FeedLink />
        {hide !== null && (
          <IconButton className="aside-hide" icon={IconLayoutSidebarRightCollapse} label="정보 영역 숨기기" onClick={hide} />
        )}
      </li>
    </ul>
  )
}

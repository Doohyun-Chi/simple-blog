import type { ReactNode } from 'react'
import { AdSlot } from '../component/AdSlot.tsx'
import { Contents } from '../component/Contents.tsx'
import { Footer } from '../component/Footer.tsx'
import { Header } from '../component/Header.tsx'
import { SiteTitle } from '../component/SiteTitle.tsx'
import { SearchNavigation } from '../component/SearchNavigation.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import type { SessionState } from '../model/Identity.ts'
import type { Bookmark } from '../model/Bookmark.ts'
import type { PostSummary } from '../model/Post.ts'
import { currentContentSlug, currentQuery, hasAside, type Route, routeOf, showsAsideAd, showsSideAd } from '../model/route.ts'
import { FEED_AD_MEDIA, SIDE_AD_MEDIA } from '../model/adsense.ts'
import { useMatchesMedia } from '../model/useMatchesMedia.ts'
import { useBlogTheme } from '../model/useBlogTheme.ts'
import { useListOfRecentBookmarks } from '../model/useBookmarks.ts'
import { useListOfAsidePosts, useListOfRecentPosts } from '../model/useListOfPosts.ts'
import { SignedInContext } from '../model/SignedIn.ts'
import { useReplayPending } from '../model/useReplayPending.ts'
import { useSession } from '../model/useSession.ts'
import { BookmarkPage } from './BookmarkPage.tsx'
import { BookShelf } from './BookShelf.tsx'
import { HashTagCloudPage } from './HashTagCloudPage.tsx'
import { HomePage } from './HomePage.tsx'
import { PostList } from './PostList.tsx'
import { PostReader } from './PostReader.tsx'
import { PostReviser } from './PostReviser.tsx'
import { PostWriter } from './PostWriter.tsx'
import { UserSettingPage } from './UserSettingPage.tsx'
import { PostSearch } from './PostSearch.tsx'
import { RecentPostsAside } from './RecentPostsAside.tsx'
import type { Remote } from '../model/useRemote.ts'
import './MainPage.css'

/** What every route view may need besides the route itself. */
interface RouteContext {
  /** The newest bookmarks of the signed-in user. */
  bookmarks: Remote<Bookmark[]>
  session: SessionState
  /** The user's main title: the web page title where no post is open, and what a post's title is followed by. */
  siteName: string
  /** The In-feed ad for the first item of the list of posts on home, where the screen is phone-sized; else none. */
  feedAd: ReactNode
}

/** Renders the content area for one kind of route, given that route. */
type RouteView<K extends Route['kind']> = (route: Extract<Route, { kind: K }>, context: RouteContext) => ReactNode

/** The content area for each kind of route; the mapped type makes sure every kind has one. A page and a post share the body endpoint. */
const ROUTE_VIEWS: { [K in Route['kind']]: RouteView<K> } = {
  home: (route, { session, feedAd }) => <HomePage signedIn={session.status === 'signedIn'} initialTab={route.tab} feedAd={feedAd} />,
  list: (_route, { session }) => <PostList signedIn={session.status === 'signedIn'} />,
  write: (route, { session }) => <SignInGate session={session} need="글을 쓰려면"><PostWriter starter={route.starter ?? undefined}
    template={route.template ?? undefined} /></SignInGate>,
  books: (_route, { session }) => <BookShelf canWrite={session.status === 'signedIn'} />,
  edit: (route, { session }) => <SignInGate session={session} need="글을 쓰려면"><PostReviser key={route.slug} slug={route.slug} /></SignInGate>,
  bookmark: (_route, { session }) => <SignInGate session={session} need="책갈피를 보려면"><BookmarkPage /></SignInGate>,
  tags: () => <HashTagCloudPage />,
  user: (_route, { session }) => <SignInGate session={session} need="사용자 정보를 보려면"><UserSettingPage /></SignInGate>,
  notFound: (route) => <StatusMessage>Not found: <code>{route.path}</code></StatusMessage>,
  search: (route) => <PostSearch key={`${route.queryType}:${route.query}`} queryType={route.queryType} query={route.query} />,
  content: (route, { siteName, session }) => (
    <PostReader key={route.slug} slug={route.slug} siteName={siteName} signedIn={session.status === 'signedIn'} />
  ),
}

/** What the content area shows for a route. */
function RouteContent({ route, ...context }: { route: Route } & RouteContext) {
  const view = ROUTE_VIEWS[route.kind] as RouteView<Route['kind']>
  return view(route as never, context)
}

/**
 * The info area beside the content: none for the editor, which takes the whole width. Its posts are the visitor's own when
 * signed in (see useListOfAsidePosts), else the recent posts.
 */
function asideOf(route: Route, { bookmarks, session }: RouteContext, posts: Remote<PostSummary[]>): ReactNode {
  if (!hasAside(route)) {
    return undefined
  }
  return <RecentPostsAside recent={posts} bookmarks={bookmarks} signedIn={session.status === 'signedIn'} showAd={showsAsideAd(route)} />
}

/** The side column ad, on a screen wide enough for it (PC) and a route that shows it. */
function useSideAdOf(route: Route): ReactNode {
  const fits = useMatchesMedia(SIDE_AD_MEDIA)
  return fits && showsSideAd(route) ? <AdSlot position="side" /> : undefined
}

/** The In-feed ad, on a phone-sized screen only. */
function useFeedAd(): ReactNode {
  return useMatchesMedia(FEED_AD_MEDIA) ? <AdSlot position="feed" /> : undefined
}

/** Whether the web page title is just the site name: not where a post is read, whose reader sets it. */
function showsSiteTitle(route: Route): boolean {
  return route.kind !== 'content'
}

/** Main page layout from fe/DESIGN.md: Header, Search and Navigation, Contents, Footer, stacked vertically. */
export function MainPage() {
  const session = useSession()
  const recent = useListOfRecentPosts()
  const bookmarks = useListOfRecentBookmarks(session.status === 'signedIn')
  const asidePosts = useListOfAsidePosts(recent, session.status === 'signedIn')
  const replays = useReplayPending(session)
  const route = routeOf(window.location.pathname, window.location.search)
  const { theme } = useBlogTheme(session, route.kind === 'user')
  const context = { bookmarks, session, siteName: theme.mainTheme, feedAd: useFeedAd() }
  return (
    <SignedInContext value={session.status === 'signedIn'}>
      <div className="main-page">
        {showsSiteTitle(route) && <SiteTitle name={theme.mainTheme} />}
        <Header theme={theme} />
        <SearchNavigation
          theme={theme}
          currentSlug={currentContentSlug(route)}
          currentQuery={currentQuery(route)}
          booksShown={route.kind === 'books'}
          bookmarkShown={route.kind === 'bookmark'}
          tagsShown={route.kind === 'tags'}
          session={context.session}
        />
        <Contents aside={asideOf(route, context, asidePosts)} side={useSideAdOf(route)}>
          <RouteContent key={replays} route={route} {...context} />
        </Contents>
        <Footer />
      </div>
    </SignedInContext>
  )
}

/** Writing, revising and the user's own page need a signed-in visitor: the content opens only then, and anyone else is told to sign in. */
function SignInGate({ session, need, children }: { session: SessionState; need: string; children: ReactNode }) {
  switch (session.status) {
    case 'loading':
      return <StatusMessage>확인 중…</StatusMessage>
    case 'anonymous':
      return <StatusMessage>{need} 로그인해야 합니다.</StatusMessage>
    case 'signedIn':
      return children
  }
}

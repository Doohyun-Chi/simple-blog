import { CommentAside } from '../component/CommentAside.tsx'
import { CommentLinkPage } from '../component/CommentLinkPage.tsx'
import type { ReactNode } from 'react'
import { AdSlot } from '../component/AdSlot.tsx'
import { Contents } from '../component/Contents.tsx'
import { Footer } from '../component/Footer.tsx'
import { Header } from '../component/Header.tsx'
import { SignInGate } from '../component/SignInGate.tsx'
import { SiteTitle } from '../component/SiteTitle.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { type SessionState, signedInOf } from '../model/Identity.ts'
import type { Bookmark } from '../model/Bookmark.ts'
import type { PostSummary } from '../model/Post.ts'
import { currentContentSlug, currentQuery, type Route, routeOf } from '../model/route.ts'
import { hasAside, scrollsAtEdgeOf, showsAsideAd, showsSideAd } from '../model/contentLayout.ts'
import { FEED_AD_MEDIA, SIDE_AD_MEDIA } from '../model/adsense.ts'
import { useMatchesMedia } from '../model/useMatchesMedia.ts'
import { useFirstVisitRedirect } from '../model/useFirstVisitRedirect.ts'
import { homePathOf, useListedSelection, useSelectedCircle } from '../model/selectedCircle.ts'
import { useKnownCircleName } from '../model/selectedCircleName.ts'
import { listOfCircles } from '../model/circleApi.ts'
import type { CircleList } from '../model/Circle.ts'
import { useMenus } from '../model/useMenus.ts'
import { SITE_NAME } from '../model/siteName.ts'
import { useListOfRecentBookmarks } from '../model/useBookmarks.ts'
import { useListOfAsidePosts, useListOfRecentPosts } from '../model/useListOfPosts.ts'
import { SignedInContext } from '../model/SignedIn.ts'
import { useReplayPending } from '../model/useReplayPending.ts'
import { useSession } from '../model/useSession.ts'
import { BookmarkPage } from './BookmarkPage.tsx'
import { CircleListPage } from './CircleListPage.tsx'
import { CirclePage } from './CirclePage.tsx'
import { CircleGatePage } from './CircleGatePage.tsx'
import { ArchitecturePage } from './ArchitecturePage.tsx'
import { BookShelf } from './BookShelf.tsx'
import { HashTagCloudPage } from './HashTagCloudPage.tsx'
import { HomePage } from './HomePage.tsx'
import { MessagesPage } from './MessagesPage.tsx'
import { PostList } from './PostList.tsx'
import { PostReader } from './PostReader.tsx'
import { PostReviser } from './PostReviser.tsx'
import { PostWriter } from './PostWriter.tsx'
import { UserSettingPage } from './UserSettingPage.tsx'
import { PostSearch } from './PostSearch.tsx'
import { RecentPostsAside } from './RecentPostsAside.tsx'
import { type Remote, useRemote } from '../model/useRemote.ts'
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
  /** The slug of the selected circle, which the header and the sidebar show; null on the main screen (#149). */
  selected: string | null
  /** The circles the signed-in visitor belongs to, loaded once for the header and the sidebar; null when anonymous. */
  circles: Remote<CircleList | null>
}

/** Renders the content area for one kind of route, given that route. */
type RouteView<K extends Route['kind']> = (route: Extract<Route, { kind: K }>, context: RouteContext) => ReactNode

/** The content area for each kind of route; the mapped type makes sure every kind has one. A page and a post share the body endpoint. */
const ROUTE_VIEWS: { [K in Route['kind']]: RouteView<K> } = {
  home: (route, { session, feedAd }) => <HomePage signedIn={session.status === 'signedIn'} initialTab={route.tab} feedAd={feedAd} />,
  list: (_route, { session }) => <PostList signedIn={session.status === 'signedIn'} />,
  write: (route, { session }) => <SignInGate session={session}><PostWriter starter={route.starter ?? undefined}
    template={route.template ?? undefined} circleSlug={route.circle} /></SignInGate>,
  books: (_route, { session }) => <BookShelf canWrite={session.status === 'signedIn'} />,
  comment: (route) => <CommentLinkPage anchorKey={route.key} />,
  architecture: (route, { session }) => (
    <SignInGate session={session}><ArchitecturePage slug={route.slug} tab={route.tab} /></SignInGate>
  ),
  edit: (route, { session }) => <SignInGate session={session}><PostReviser key={route.slug} slug={route.slug} /></SignInGate>,
  bookmark: (_route, { session }) => <SignInGate session={session}><BookmarkPage /></SignInGate>,
  tags: () => <HashTagCloudPage />,
  circles: (_route, { session }) => <SignInGate session={session}><CircleListPage /></SignInGate>,
  circleGate: (_route, { session }) => <CircleGatePage signedIn={signedInOf(session)} />,
  circle: (route, { session }) => (
    <SignInGate session={session}><CirclePage key={route.slug} slug={route.slug} tab={route.tab} mainTab={route.mainTab} /></SignInGate>
  ),
  user: (_route, { session }) => <SignInGate session={session}><UserSettingPage /></SignInGate>,
  messages: (route, { session }) => (
    <SignInGate session={session}><MessagesPage messageId={route.messageId} unread={route.unread} /></SignInGate>
  ),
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
function asideOf(route: Route, { bookmarks, session, selected, circles }: RouteContext, posts: Remote<PostSummary[]>): ReactNode {
  if (!hasAside(route)) {
    return undefined
  }
  const recent = (
    <RecentPostsAside recent={posts} bookmarks={bookmarks} signedIn={session.status === 'signedIn'} showAd={showsAsideAd(route)}
      selectedCircle={selected} circles={circles} />
  )
  return route.kind === 'content' ? <CommentAside fallback={recent} /> : recent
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
  const selected = useSelectedCircle(route, session)
  const signedIn = session.status === 'signedIn'
  const circles = useRemote<CircleList | null>(`my-circles:${signedIn}`, (signal) => (signedIn ? listOfCircles(signal) : Promise.resolve(null)))
  useListedSelection(circles, selected)
  const circleName = useKnownCircleName(selected)
  useFirstVisitRedirect(session, route.kind === 'user')
  const menus = useMenus()
  const context = { bookmarks, session, selected, circles, siteName: SITE_NAME, feedAd: useFeedAd() }
  return (
    <SignedInContext value={session.status === 'signedIn'}>
      <div className="main-page">
        {showsSiteTitle(route) && <SiteTitle name={SITE_NAME} />}
        <Header
          menus={menus}
          homeHref={homePathOf(selected)}
          circleName={circleName}
          circleSlug={selected}
          current={{ path: window.location.pathname, slug: currentContentSlug(route), mainCircle: selected }}
          currentQuery={currentQuery(route)}
          loginFailure={session.status === 'anonymous' ? session.failure : null}
          signedIn={signedInOf(session)}
        />
        <Contents aside={asideOf(route, context, asidePosts)} side={useSideAdOf(route)} flush={scrollsAtEdgeOf(route)}>
          <RouteContent key={replays} route={route} {...context} />
        </Contents>
        <Footer />
      </div>
    </SignedInContext>
  )
}

import { hasAside, isEditorRoute, type Route } from './route.ts'

/** Whether the scrollbar of the reading area sits at the window edge: on pages without the info area, except the editor. */
export function scrollsAtEdgeOf(route: Route): boolean {
  return !hasAside(route) && !isEditorRoute(route)
}

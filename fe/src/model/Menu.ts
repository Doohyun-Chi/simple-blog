/** Mirrors `MenuType` in be/apispec.yaml: what a menu item is. The values are the JSON form, the keys are for the code. */
export const MenuType = { URI: 'uri', SLUG: 'slug', COLLECTION: 'collection', LOGIN: 'login' } as const
export type MenuType = (typeof MenuType)[keyof typeof MenuType]

/** Mirrors `MenuItem` in be/apispec.yaml: one entry of the header menu, with its placeholders already filled in. */
export interface MenuItem {
  /** The name of a Tabler icon in kebab-case, such as `file-plus`. */
  icon: string
  label: string
  type: MenuType
  /** Only for type `uri`: the path of the page the entry links to. */
  uri?: string
  /** Only for type `slug`: the slug of the post the entry links to. */
  slug?: string
  /** Only for type `collection`: the entries of the submenu. */
  collection?: MenuItem[]
  /** Present only when true: the entry is shown beside the search on a phone. Top-level entries only. */
  always?: boolean
}

/** Mirrors `MenuList` in be/apispec.yaml: the answer of `listOfMenus`. */
export interface MenuList {
  menus: MenuItem[]
}

/** Whether the entry is shown beside the search on a phone (`always`), rather than in the hamburger layer. */
export function isAlwaysItem(item: MenuItem): boolean {
  return item.always === true
}

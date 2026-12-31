import { createContext } from 'react'

/** Whether the info area is on screen. It is false while the area is hidden, so what is in it, such as an ad, waits until it shows. */
export const AsideShown = createContext(true)

import { createContext, useContext } from 'react'

/** Whether the visitor is signed in, for the hearts and stars that need it wherever they are on the page. */
export const SignedInContext = createContext(false)

export function useSignedIn(): boolean {
  return useContext(SignedInContext)
}

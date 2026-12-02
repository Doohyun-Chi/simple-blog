import { createContext } from 'react'

/**
 * How many times the writer asked to see the difference from the latest post. The editor's toolbar reads it from context and
 * switches the body editor to its diff mode each time it grows; see DiffViewSwitch.
 */
export const EditorDiffContext = createContext(0)

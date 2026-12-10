import { setupServer } from 'msw/node'

// MSW server for tests. No handlers yet: add handlers in the test file that needs them.
export const server = setupServer()

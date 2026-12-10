// PostToolUse hook for Edit and Write. Formats a file with Prettier only when it is
// inside ui-app/ and has a formatted extension. Other files are skipped.
// Exit 2 sends the Prettier error back to Claude; exit 0 means nothing to do or success.
import { execFileSync } from 'node:child_process'
import { readFileSync } from 'node:fs'
import { extname, isAbsolute, relative, resolve } from 'node:path'

const FORMATTED_EXTENSIONS = new Set(['.ts', '.tsx', '.js', '.jsx', '.json', '.css'])

const input = JSON.parse(readFileSync(0, 'utf8') || '{}')
const filePath = input?.tool_input?.file_path
if (!filePath) process.exit(0)

const uiRoot = resolve(import.meta.dirname, '..', '..', 'ui-app')
const absolute = resolve(filePath)
const inside = relative(uiRoot, absolute)
if (inside.startsWith('..') || isAbsolute(inside)) process.exit(0)
if (!FORMATTED_EXTENSIONS.has(extname(absolute))) process.exit(0)

const prettierBin = resolve(uiRoot, 'node_modules', 'prettier', 'bin', 'prettier.cjs')
try {
  execFileSync(process.execPath, [prettierBin, '--write', absolute], { cwd: uiRoot, stdio: 'pipe' })
} catch (error) {
  process.stderr.write(`Prettier failed on ${inside}:\n${error.stderr ?? error.message}`)
  process.exit(2)
}

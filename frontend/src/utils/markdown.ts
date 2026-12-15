import DOMPurify from 'dompurify'
import { marked } from 'marked'

/**
 * Secure Markdown rendering for AI assistant messages.
 *
 * AI output is untrusted input: it is parsed with `marked` and the
 * resulting HTML is always sanitized with DOMPurify before it may be
 * rendered with `v-html`. DOMPurify removes script/style/iframe
 * elements, event-handler attributes (onclick, onerror, ...), style
 * attributes and dangerous URLs (javascript:, data:, vbscript:) while
 * keeping <br> and other legitimate formatting elements.
 */

// Single newlines become line breaks (assistant replies often use them),
// matching tables/lists/code fences via GitHub-flavored Markdown.
marked.setOptions({ gfm: true, breaks: true })

// Only the tags/attributes needed for chat formatting survive sanitizing.
// Anything else (scripts, forms, images, classes, styles, event handlers)
// is stripped by DOMPurify.
const SANITIZE_CONFIG = {
  ALLOWED_TAGS: [
    'a',
    'blockquote',
    'br',
    'code',
    'del',
    'em',
    'h1',
    'h2',
    'h3',
    'h4',
    'h5',
    'h6',
    'hr',
    'li',
    'ol',
    'p',
    'pre',
    's',
    'strong',
    'table',
    'tbody',
    'td',
    'th',
    'thead',
    'tr',
    'ul',
  ],
  ALLOWED_ATTR: ['href', 'title', 'align', 'colspan', 'rowspan'],
}

// External links open in a new tab without giving the target page access
// to this window (reverse tabnabbing protection).
DOMPurify.addHook('afterSanitizeAttributes', (node) => {
  if (!(node instanceof Element) || node.tagName !== 'A') {
    return
  }
  const href = node.getAttribute('href') ?? ''
  if (/^https?:\/\//i.test(href)) {
    node.setAttribute('target', '_blank')
    node.setAttribute('rel', 'noopener noreferrer')
  }
})

// Chat re-renders reuse the same message content many times; cache the
// sanitized HTML (bounded to avoid unbounded memory on long histories).
const MAX_CACHE_ENTRIES = 200
const cache = new Map<string, string>()

function renderUncached(content: string): string {
  const parsed: unknown = marked.parse(content)
  if (typeof parsed !== 'string') {
    return ''
  }
  const sanitized = DOMPurify.sanitize(parsed, SANITIZE_CONFIG)
  // Wrap tables so wide ones scroll horizontally inside the chat bubble
  // instead of overflowing the layout. The wrapper markup contains no
  // user input, and `sanitized` is already safe at this point.
  return sanitized
    .replace(/<table(\s[^>]*)?>/g, '<div class="markdown-table-wrap"><table$1>')
    .replace(/<\/table>/g, '</table></div>')
}

/**
 * Parses Markdown and returns sanitized HTML safe to render with `v-html`.
 * Returns an empty string for empty/whitespace-only input.
 */
export function renderMarkdown(content: string): string {
  if (content.trim() === '') {
    return ''
  }
  const cached = cache.get(content)
  if (cached !== undefined) {
    return cached
  }
  const html = renderUncached(content)
  if (cache.size >= MAX_CACHE_ENTRIES) {
    cache.clear()
  }
  cache.set(content, html)
  return html
}

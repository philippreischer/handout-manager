// Guards against open redirects: the value comes from the address bar, so anyone can
// send a login link that would lead to a foreign site afterwards.
export function safeRedirectPath(redirect: unknown): string | null {
  if (typeof redirect !== 'string') return null
  if (!redirect.startsWith('/')) return null

  // Resolved the way the browser does it, which also covers "//", "/\" and hidden tabs.
  const ownOrigin = window.location.origin
  if (!URL.canParse(redirect, ownOrigin)) return null
  if (new URL(redirect, ownOrigin).origin !== ownOrigin) return null

  return redirect
}

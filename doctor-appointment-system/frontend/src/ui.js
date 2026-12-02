// Small display helpers shared by the pages.

export function hueFor(name) {
  let h = 0;
  for (const c of name) h = (h * 31 + c.charCodeAt(0)) % 360;
  return h;
}

export function initials(name) {
  return name
    .replace(/^Dr\.?\s+/i, '')
    .split(/\s+/)
    .slice(0, 2)
    .map((w) => w[0])
    .join('')
    .toUpperCase();
}

export function prefersReducedMotion() {
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

/** Local calendar day as YYYY-MM-DD, used to group slots by day. */
export function dayKey(iso) {
  return new Date(iso).toLocaleDateString('en-CA');
}

export function weekdayShort(iso) {
  return new Date(iso).toLocaleDateString([], { weekday: 'short' });
}

export function dayNumber(iso) {
  return new Date(iso).getDate();
}

export function monthShort(iso) {
  return new Date(iso).toLocaleDateString([], { month: 'short' });
}

export function dayLong(iso) {
  return new Date(iso).toLocaleDateString([], { weekday: 'long', day: 'numeric', month: 'long' });
}

export function minutesBetween(startIso, endIso) {
  return Math.round((new Date(endIso) - new Date(startIso)) / 60000);
}

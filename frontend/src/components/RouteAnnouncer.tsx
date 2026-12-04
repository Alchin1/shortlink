import { useEffect, useRef, useState } from 'react';
import { useLocation } from 'react-router';

/**
 * Client-side navigation is silent for screen readers and leaves keyboard focus on the link that
 * was activated. After each route change this moves focus to the main content and announces the
 * new page title, like a full page load would.
 */
export function RouteAnnouncer({ mainId = 'main' }: { mainId?: string }) {
  const { pathname } = useLocation();
  const [message, setMessage] = useState('');
  const first = useRef(true);

  useEffect(() => {
    if (first.current) {
      first.current = false;
      return;
    }
    // Give the new page (possibly lazy-loaded) a moment to set its title.
    const timer = window.setTimeout(() => {
      const main = document.getElementById(mainId);
      const active = document.activeElement;
      // Don't steal focus from a field the new page focused on purpose (e.g. autoFocus).
      if (main && (!active || active === document.body || !main.contains(active))) {
        main.focus({ preventScroll: true });
      }
      setMessage(document.title.replace(/ · Shortlink$/, ''));
    }, 150);
    return () => window.clearTimeout(timer);
  }, [pathname, mainId]);

  return (
    <p className="sr-only" aria-live="polite" aria-atomic="true" data-testid="route-announcer">
      {message}
    </p>
  );
}

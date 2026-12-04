import { useEffect } from 'react';

export function useDocumentTitle(title?: string) {
  useEffect(() => {
    document.title = title ? `${title} · Shortlink` : 'Shortlink: short links, QR codes and click analytics';
  }, [title]);
}

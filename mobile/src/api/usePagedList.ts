import { useCallback, useEffect, useRef, useState } from 'react';
import type { Page } from './client';
import { errorMessage } from './errorMessage';

/** Lista doczytywana stronami. `load` musi mieć stałą referencję. */
export function usePagedList<T extends { id: string }>(load: (page: number) => Promise<Page<T>>) {
  const [items, setItems] = useState<T[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [hasMore, setHasMore] = useState(false);
  const next = useRef<number | null>(null);
  const busy = useRef(false);
  // Numer zapytania: odświeżenie unieważnia odpowiedzi, które jeszcze nie wróciły.
  const request = useRef(0);

  const fetchPage = useCallback(
    async (page: number) => {
      const current = ++request.current;
      busy.current = true;
      setLoading(true);
      setError(null);
      try {
        const result = await load(page);
        if (current !== request.current) return;
        next.current = page + 1 < result.totalPages ? page + 1 : null;
        setHasMore(next.current !== null);
        setItems((old) => {
          if (page === 0) return result.content;
          // Nowe wpisy przesuwają strony, więc ten sam element może wrócić drugi raz.
          const known = new Set(old.map((item) => item.id));
          return [...old, ...result.content.filter((item) => !known.has(item.id))];
        });
      } catch (e) {
        if (current === request.current) setError(errorMessage(e));
      } finally {
        if (current === request.current) {
          busy.current = false;
          setLoading(false);
        }
      }
    },
    [load],
  );

  const refresh = useCallback(() => fetchPage(0), [fetchPage]);
  const loadMore = useCallback(() => {
    if (!busy.current && next.current !== null) void fetchPage(next.current);
  }, [fetchPage]);

  useEffect(() => {
    void refresh();
    return () => {
      request.current++;
    };
  }, [refresh]);

  return { items, loading, error, hasMore, refresh, loadMore };
}

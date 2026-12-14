import { createContext, useCallback, useMemo, useRef, useState } from 'react';

export const NotificationContext = createContext(null);

const TONES = {
  success: 'border-emerald-300 bg-emerald-50 text-emerald-800',
  error: 'border-red-300 bg-red-50 text-red-800',
  info: 'border-indigo-300 bg-indigo-50 text-indigo-800',
};

// Provides notify(message, tone) to every page. Toasts disappear after 4 seconds.
export function NotificationProvider({ children }) {
  const [items, setItems] = useState([]);
  const nextId = useRef(1);

  const dismiss = useCallback((id) => {
    setItems((prev) => prev.filter((item) => item.id !== id));
  }, []);

  const notify = useCallback(
    (message, tone = 'success') => {
      const id = nextId.current++;
      setItems((prev) => [...prev, { id, message, tone }]);
      setTimeout(() => dismiss(id), 4000);
    },
    [dismiss]
  );

  const value = useMemo(() => ({ notify, dismiss }), [notify, dismiss]);

  return (
    <NotificationContext.Provider value={value}>
      {children}
      <div className="fixed right-4 top-4 z-[60] flex w-80 flex-col gap-2">
        {items.map((item) => (
          <div
            key={item.id}
            className={`flex items-start justify-between gap-3 rounded-lg border px-4 py-3 text-sm shadow ${TONES[item.tone]}`}
          >
            <span>{item.message}</span>
            <button type="button" onClick={() => dismiss(item.id)} className="text-xs opacity-60 hover:opacity-100">
              Close
            </button>
          </div>
        ))}
      </div>
    </NotificationContext.Provider>
  );
}

import { useEffect } from 'react';

export default function Modal({
  title,
  onClose,
  children,
  footer,
  wide = false,
}) {
  useEffect(() => {
    const onKey = (event) => {
      if (event.key === 'Escape') onClose?.();
    };

    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    <div
      className="
        fixed inset-0 z-50 flex items-center justify-center
        bg-[#101f32]/55 p-4 backdrop-blur-[3px]
      "
      onMouseDown={onClose}
    >
      <div
        className={`
          flex max-h-[90vh] w-full flex-col overflow-hidden
          rounded-2xl border border-[#e1e7e5] bg-white
          shadow-2xl
          ${wide ? 'max-w-3xl' : 'max-w-lg'}
        `}
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="
          flex items-center justify-between
          border-b border-[#edf0ee] px-5 py-4
        ">
          <div>
            <p className="text-[10px] font-bold uppercase tracking-widest text-[#438f83]">
              TimeTrix
            </p>
            <h3 className="mt-1 font-bold text-[#172b45]">
              {title}
            </h3>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="
              rounded-lg px-3 py-2 text-[#718096]
              transition hover:bg-[#f1f5f3] hover:text-[#172b45]
            "
            aria-label="Close"
          >
            ✕
          </button>
        </div>

        <div className="overflow-y-auto p-5">
          {children}
        </div>

        {footer && (
          <div className="
            flex justify-end gap-2
            border-t border-[#edf0ee] px-5 py-4
          ">
            {footer}
          </div>
        )}
      </div>
    </div>
  );
}

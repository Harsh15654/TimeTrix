export default function Card({ title, actions, children, className = '' }) {
  return (
    <section
      className={`
        mb-6 overflow-hidden rounded-2xl
        border border-[#e1e7e5] bg-white
        shadow-[0_2px_8px_rgba(23,43,69,0.045)]
        transition-shadow duration-200
        hover:shadow-[0_5px_18px_rgba(23,43,69,0.065)]
        ${className}
      `}
    >
      {(title || actions) && (
        <header className="
          flex flex-wrap items-center justify-between gap-3
          border-b border-[#edf0ee] px-5 py-4
          sm:px-6
        ">
          {title && (
            <h2 className="text-base font-bold tracking-tight text-[#172b45]">
              {title}
            </h2>
          )}

          {actions && (
            <div className="flex flex-wrap items-center gap-2">
              {actions}
            </div>
          )}
        </header>
      )}

      <div className="p-5 sm:p-6">
        {children}
      </div>
    </section>
  );
}

export function StatCard({ label, value, hint }) {
  return (
    <div className="
      group rounded-2xl border border-[#e1e7e5] bg-white
      p-5 shadow-[0_2px_8px_rgba(23,43,69,0.04)]
      transition-all duration-200
      hover:-translate-y-1 hover:border-[#b8d5ce]
      hover:shadow-[0_8px_22px_rgba(23,43,69,0.08)]
    ">
      <div className="mb-3 flex items-center justify-between">
        <p className="text-sm font-semibold text-[#718096]">
          {label}
        </p>
        <span className="h-2.5 w-2.5 rounded-full bg-[#438f83]" />
      </div>

      <p className="text-3xl font-bold tracking-tight text-[#172b45]">
        {value ?? 0}
      </p>

      {hint && (
        <p className="mt-2 text-xs text-[#8997a5]">
          {hint}
        </p>
      )}
    </div>
  );
}
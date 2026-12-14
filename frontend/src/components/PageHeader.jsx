export default function PageHeader({ title, description, actions }) {
  return (
    <div className="
      mb-7 flex flex-wrap items-start justify-between gap-4
    ">
      <div className="max-w-3xl">
        <div className="mb-2 flex items-center gap-2">
          <span className="h-1 w-7 rounded-full bg-[#438f83]" />
          <span className="
            text-[10px] font-bold uppercase tracking-[0.19em]
            text-[#438f83]
          ">
            TimeTrix Academic Workspace
          </span>
        </div>

        <h1 className="
          text-2xl font-bold tracking-tight text-[#172b45]
          sm:text-[28px]
        ">
          {title}
        </h1>

        {description && (
          <p className="mt-2 text-sm leading-6 text-[#718096]">
            {description}
          </p>
        )}
      </div>

      {actions && (
        <div className="flex flex-wrap gap-2">
          {actions}
        </div>
      )}
    </div>
  );
}

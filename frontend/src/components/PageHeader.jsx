export default function PageHeader({ title, description, actions }) {
  return (
    <div className="tt-page-heading mb-7 flex flex-wrap items-end justify-between gap-5">
      <div className="max-w-3xl">
        <div className="mb-2.5 flex items-center gap-2">
          <span className="h-[3px] w-6 rounded-full bg-[#4C9485]" />
          <span className="text-[10px] font-bold uppercase tracking-[0.17em] text-[#4C887D]">
            Academic operations
          </span>
        </div>
        <h1 className="text-[29px] font-semibold leading-tight tracking-[-0.045em] text-[#172B45] sm:text-[32px]">
          {title}
        </h1>
        {description && (
          <p className="mt-2 max-w-2xl text-[14px] leading-6 text-[#718092]">
            {description}
          </p>
        )}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
    </div>
  );
}

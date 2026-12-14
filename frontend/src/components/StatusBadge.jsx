const STYLES = {
  ACTIVE: 'bg-[#e5f3ed] text-[#28745b]',
  INACTIVE: 'bg-[#eef1f3] text-[#687888]',
  SUCCESS: 'bg-[#e5f3ed] text-[#28745b]',
  FAILED: 'bg-[#fdeaea] text-[#bd3d3d]',
  INFEASIBLE: 'bg-[#fdeaea] text-[#bd3d3d]',
  VALIDATION_ERROR: 'bg-[#fdeaea] text-[#bd3d3d]',
  TIME_LIMIT: 'bg-[#fff3dc] text-[#986a1f]',
  RUNNING: 'bg-[#fff3dc] text-[#986a1f]',
  TEACHING: 'bg-[#e5f0f5] text-[#326b87]',
  BREAK: 'bg-[#eef1f3] text-[#687888]',
  LUNCH: 'bg-[#fff3dc] text-[#986a1f]',
  ARCHIVED: 'bg-[#eef1f3] text-[#687888]',
};

export default function StatusBadge({ status, label }) {
  return (
    <span
      className={`
        inline-flex items-center gap-1.5 rounded-full
        px-2.5 py-1 text-xs font-bold
        ${STYLES[status] ?? 'bg-slate-100 text-slate-700'}
      `}
    >
      <span className="h-1.5 w-1.5 rounded-full bg-current opacity-70" />
      {label ?? status}
    </span>
  );
}

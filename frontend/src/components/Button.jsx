const VARIANTS = {
  primary:
    'bg-[#438f83] text-white shadow-sm hover:bg-[#34796f] hover:shadow-md',
  secondary:
    'border border-[#d8e2df] bg-white text-[#263d53] hover:border-[#438f83] hover:bg-[#f3f8f6]',
  danger:
    'bg-red-600 text-white hover:bg-red-700',
  ghost:
    'text-[#52677b] hover:bg-[#edf4f1] hover:text-[#34796f]',
  dangerGhost:
    'text-red-600 hover:bg-red-50',
};

export default function Button({
  variant = 'primary',
  className = '',
  type = 'button',
  children,
  ...rest
}) {
  return (
    <button
      type={type}
      className={`
        inline-flex items-center justify-center gap-2
        rounded-lg px-4 py-2.5 text-sm font-semibold
        transition-all duration-200
        focus-visible:outline-none focus-visible:ring-2
        focus-visible:ring-[#438f83] focus-visible:ring-offset-2
        disabled:cursor-not-allowed disabled:opacity-50
        ${VARIANTS[variant] ?? VARIANTS.primary}
        ${className}
      `}
      {...rest}
    >
      {children}
    </button>
  );
}
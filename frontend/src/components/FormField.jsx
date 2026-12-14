export const inputClass = `
  w-full rounded-xl border border-[#dce5e1]
  bg-white px-3.5 py-2.5 text-sm text-[#172b45]
  shadow-sm transition-all duration-150
  placeholder:text-[#9aa6b2]
  hover:border-[#b9ccc5]
  focus:border-[#438f83] focus:ring-2
  focus:ring-[#438f83]/15 focus:outline-none
`;

export default function FormField({
  label,
  error,
  hint,
  required,
  children,
}) {
  return (
    <label className="block space-y-1.5">
      <span className="text-sm font-semibold text-[#40566b]">
        {label}
        {required && (
          <span className="ml-1 text-red-500">*</span>
        )}
      </span>

      {children}

      {error ? (
        <span className="block text-xs font-medium text-red-600">
          {error}
        </span>
      ) : hint ? (
        <span className="block text-xs text-[#8997a5]">
          {hint}
        </span>
      ) : null}
    </label>
  );
}
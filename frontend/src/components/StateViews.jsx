import Button from './Button.jsx';

export function Spinner({ label = 'Loading...' }) {
  return (
    <div className="flex items-center gap-3 py-10 text-sm font-medium text-[#718096]">
      <span className="
        h-5 w-5 animate-spin rounded-full
        border-2 border-[#438f83] border-t-transparent
      " />
      {label}
    </div>
  );
}

export function EmptyState({
  title = 'Nothing here yet',
  message,
}) {
  return (
    <div className="
      rounded-xl border border-dashed border-[#cbd8d3]
      bg-[#f8faf8] px-6 py-10 text-center
    ">
      <div className="
        mx-auto mb-3 flex h-11 w-11 items-center
        justify-center rounded-xl bg-[#e5f1ed]
        text-xl text-[#438f83]
      ">
        ◇
      </div>

      <p className="font-bold text-[#263d53]">
        {title}
      </p>

      {message && (
        <p className="mt-1 text-sm text-[#8997a5]">
          {message}
        </p>
      )}
    </div>
  );
}

export function ErrorState({ message, onRetry }) {
  return (
    <div className="
      rounded-xl border border-red-200
      bg-red-50 p-6
    ">
      <p className="font-bold text-red-700">
        Could not load data
      </p>

      <p className="mt-1 text-sm text-red-600">
        {message}
      </p>

      {onRetry && (
        <Button
          variant="secondary"
          className="mt-4"
          onClick={onRetry}
        >
          Retry
        </Button>
      )}
    </div>
  );
}
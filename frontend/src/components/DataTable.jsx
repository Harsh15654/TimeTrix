import { useState } from 'react';
import { inputClass } from './FormField.jsx';
import { EmptyState } from './StateViews.jsx';

const valueOf = (row, column) =>
  column.accessor ? column.accessor(row) : row[column.key];

export default function DataTable({
  columns,
  rows,
  showSearch = true,
  searchPlaceholder = 'Search records...',
  emptyTitle = 'No records found',
  emptyMessage,
}) {
  const [query, setQuery] = useState('');

  const q = query.trim().toLowerCase();

  const filtered = q
    ? rows.filter((row) =>
        columns.some(
          (column) =>
            column.searchable !== false &&
            String(valueOf(row, column) ?? '')
              .toLowerCase()
              .includes(q)
        )
      )
    : rows;

  return (
    <div className="space-y-4">
      {showSearch && (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <input
            className={`${inputClass} max-w-sm`}
            placeholder={searchPlaceholder}
            value={query}
            onChange={(event) => setQuery(event.target.value)}
          />

          <span className="text-xs font-medium text-[#8997a5]">
            {filtered.length} record{filtered.length === 1 ? '' : 's'}
          </span>
        </div>
      )}

      {filtered.length === 0 ? (
        <EmptyState
          title={emptyTitle}
          message={emptyMessage}
        />
      ) : (
        <div className="
          overflow-x-auto rounded-xl border border-[#e1e7e5]
          bg-white
        ">
          <table className="min-w-full divide-y divide-[#edf0ee] text-sm">
            <thead>
              <tr>
                {columns.map((column) => (
                  <th
                    key={column.key}
                    className="
                      whitespace-nowrap px-4 py-3.5
                      text-left text-xs font-bold uppercase
                      tracking-wide text-[#52677b]
                    "
                  >
                    {column.header}
                  </th>
                ))}
              </tr>
            </thead>

            <tbody className="divide-y divide-[#edf0ee]">
              {filtered.map((row, index) => (
                <tr
                  key={row.id ?? index}
                  className="transition-colors hover:bg-[#f5f9f7]"
                >
                  {columns.map((column) => (
                    <td
                      key={column.key}
                      className="
                        whitespace-nowrap px-4 py-4
                        align-middle text-[#40566b]
                      "
                    >
                      {column.render
                        ? column.render(row)
                        : valueOf(row, column) ?? '-'}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
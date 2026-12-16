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
            String(valueOf(row, column) ?? '').toLowerCase().includes(q)
        )
      )
    : rows;

  return (
    <div className="tt-data-table space-y-4">
      {showSearch && (
        <div className="tt-table-toolbar">
          <label className="tt-table-search">
            <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.8" cy="10.8" r="6.8"/><path d="m16 16 4.5 4.5"/></svg>
            <input
              className={inputClass}
              aria-label="Search records"
              placeholder={searchPlaceholder}
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            />
            {query && <button type="button" className="tt-search-clear" onClick={() => setQuery('')} aria-label="Clear search">×</button>}
          </label>
          <span className="tt-table-result-count"><strong>{filtered.length}</strong> of {rows.length} records</span>
        </div>
      )}

      {filtered.length === 0 ? (
        <EmptyState title={emptyTitle} message={emptyMessage} />
      ) : (
        <div className="tt-table-scroll">
          <table className="min-w-full divide-y divide-[#edf0ee] text-sm">
            <thead>
              <tr>
                {columns.map((column) => (
                  <th key={column.key} scope="col">{column.header}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {filtered.map((row, index) => (
                <tr key={row.id ?? index}>
                  {columns.map((column) => (
                    <td key={column.key}>
                      {column.render ? column.render(row) : valueOf(row, column) ?? '—'}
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

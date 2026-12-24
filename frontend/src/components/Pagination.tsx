export function Pagination({
  page,
  totalPages,
  totalElements,
  onChange,
}: {
  page: number
  totalPages: number
  totalElements: number
  onChange: (page: number) => void
}) {
  if (totalElements === 0) return null
  const pages = Math.max(totalPages, 1)
  const windowStart = Math.max(0, Math.min(page - 2, pages - 5))
  const windowEnd = Math.min(pages, windowStart + 5)
  const numbers = Array.from({ length: windowEnd - windowStart }, (_, index) => windowStart + index)

  return (
    <nav className="pagination" aria-label="Pagination">
      <button className="btn secondary" disabled={page <= 0} onClick={() => onChange(page - 1)}>Previous</button>
      <div className="pagination-pages">
        {numbers.map((value) => (
          <button
            key={value}
            className={`chip ${value === page ? 'active' : ''}`}
            onClick={() => onChange(value)}
            aria-current={value === page ? 'page' : undefined}
          >
            {value + 1}
          </button>
        ))}
      </div>
      <span className="muted">Page {page + 1} of {pages} · {totalElements} items</span>
      <button className="btn secondary" disabled={page >= pages - 1} onClick={() => onChange(page + 1)}>Next</button>
    </nav>
  )
}

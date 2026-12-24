import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '@/context/auth'
import { api } from '@/lib/api'
import type { DatabaseTable, DatabaseTablePage } from '@/types'

export function DatabasePage() {
  const { user } = useAuth()
  const [tables, setTables] = useState<DatabaseTable[]>([])
  const [selected, setSelected] = useState('posts')
  const [page, setPage] = useState(0)
  const [filter, setFilter] = useState('')
  const [data, setData] = useState<DatabaseTablePage | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    if (user?.userType !== 'ADMIN') return
    void api<DatabaseTable[]>('/api/v1/admin/db/tables')
      .then((items) => {
        setTables(items)
        if (items.length && !items.some((item) => item.name === selected)) {
          setSelected(items[0].name)
        }
        setError('')
      })
      .catch((err) => setError(err instanceof Error ? err.message : 'Could not load tables'))
  }, [user, selected])

  useEffect(() => {
    if (user?.userType !== 'ADMIN' || !selected) return
    void api<DatabaseTablePage>(`/api/v1/admin/db/tables/${encodeURIComponent(selected)}?page=${page}&size=25`)
      .then((result) => {
        setData(result)
        setError('')
      })
      .catch((err) => setError(err instanceof Error ? err.message : 'Could not load table rows'))
  }, [user, selected, page])

  const visibleTables = useMemo(() => {
    const query = filter.trim().toLowerCase()
    if (!query) return tables
    return tables.filter((table) => table.name.toLowerCase().includes(query))
  }, [filter, tables])

  if (user?.userType !== 'ADMIN') {
    return <div className="card empty"><h2>Admin access required</h2><Link className="btn" to="/">Back to the feed</Link></div>
  }

  return (
    <div className="stack">
      <div className="page-header db-hero">
        <p className="eyebrow">PostgreSQL</p>
        <h1>Database</h1>
        <p>Browse BIGID tables and rows in a read-only console. Passwords and tokens stay hidden. Adminer is also available at <a href="http://localhost:8085" target="_blank" rel="noreferrer">localhost:8085</a>.</p>
      </div>
      {error && <p className="error">{error}</p>}
      <div className="db-layout">
        <aside className="card db-tables">
          <div className="db-tables-head">
            <h2>Tables</h2>
            <span>{tables.length}</span>
          </div>
          <input
            value={filter}
            onChange={(event) => setFilter(event.target.value)}
            placeholder="Filter tables"
            aria-label="Filter tables"
          />
          {visibleTables.map((table) => (
            <button
              key={table.name}
              className={`db-table-btn ${selected === table.name ? 'active' : ''}`}
              onClick={() => { setSelected(table.name); setPage(0) }}
            >
              <strong>{table.name}</strong>
              <span>{table.rowCount} rows</span>
            </button>
          ))}
        </aside>
        <section className="card db-rows">
          <div className="db-rows-head">
            <div>
              <p className="eyebrow">Table</p>
              <h2>{selected}</h2>
            </div>
            <p className="muted">{data ? `${data.totalElements} rows` : 'Loading rows...'}</p>
          </div>
          {data && (
            <div className="db-scroll">
              <table className="db-grid">
                <thead>
                  <tr>
                    {data.columns.map((column) => <th key={column}>{column}</th>)}
                  </tr>
                </thead>
                <tbody>
                  {data.rows.map((row, index) => (
                    <tr key={`${selected}-${index}`}>
                      {data.columns.map((column) => <td key={column}>{row[column] ?? ''}</td>)}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          {data && data.totalPages > 1 && (
            <div className="actions">
              <button className="btn secondary" disabled={page === 0} onClick={() => setPage((value) => value - 1)}>Previous</button>
              <span className="muted">Page {page + 1} of {data.totalPages}</span>
              <button className="btn secondary" disabled={page + 1 >= data.totalPages} onClick={() => setPage((value) => value + 1)}>Next</button>
            </div>
          )}
        </section>
      </div>
    </div>
  )
}

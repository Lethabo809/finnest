import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import { money } from '../format'
import '../app.css'
import '../subs.css'
import '../bank.css'
import RecurringSection from './RecurringSection'

type Tx = {
  id: string
  importId: string
  date: string
  description: string
  amount: number
  currency: string
  balance: number | null
}

type Imp = {
  id: string
  filename: string
  bank: string | null
  totalRows: number
  imported: number
  duplicatesSkipped: number
  errorCount: number
  errors: string[]
  createdAt: string
}

export default function Bank() {
  const { logout } = useAuth()
  const [txs, setTxs] = useState<Tx[]>([])
  const [imports, setImports] = useState<Imp[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [bank, setBank] = useState('')
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState<Imp | null>(null)

  const fail = useCallback(
    (err: unknown, fallback: string) => {
      if (err instanceof ApiError && err.status === 401) {
        logout()
        return
      }
      setError(fallback)
    },
    [logout],
  )

  const load = useCallback(async () => {
    try {
      const [t, i] = await Promise.all([
        api<Tx[]>('/api/bank/transactions?limit=200'),
        api<Imp[]>('/api/bank/imports'),
      ])
      setTxs(t)
      setImports(i)
    } catch (err) {
      fail(err, 'Could not load your bank data.')
    } finally {
      setLoading(false)
    }
  }, [fail])

  useEffect(() => {
    load()
  }, [load])

  async function upload(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = e.currentTarget
    if (!file) {
      setError('Choose a CSV file first')
      return
    }
    setError('')
    setResult(null)
    setBusy(true)
    try {
      const data = new FormData()
      data.append('file', file)
      if (bank.trim()) data.append('bank', bank.trim())
      setResult(await api<Imp>('/api/bank/imports', { method: 'POST', body: data }))
      setFile(null)
      setBank('')
      form.reset()
      await load()
    } catch (err) {
      if (err instanceof ApiError && err.status === 400) {
        setError('That file could not be read. Use a CSV with Date, Description and Amount columns.')
      } else {
        fail(err, 'Could not import that file.')
      }
    } finally {
      setBusy(false)
    }
  }

  async function removeImport(i: Imp) {
    if (!window.confirm('Delete ' + i.filename + ' and its ' + i.imported + ' transactions?')) {
      return
    }
    setError('')
    try {
      await api('/api/bank/imports/' + i.id, { method: 'DELETE' })
      await load()
    } catch (err) {
      fail(err, 'Could not delete that import.')
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Bank statements</h1>
          <p className="main-sub">Import a CSV statement. Importing the same file twice will not create duplicates.</p>
        </div>
      </div>
      {error && <p className="auth-error">{error}</p>}

      <form className="card bank-upload" onSubmit={upload}>
        <label className="field">
          Statement (.csv)
          <input type="file" accept=".csv,text/csv" onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
        </label>
        <label className="field">
          Bank (optional)
          <input value={bank} onChange={(e) => setBank(e.target.value)} placeholder="Capitec, FNB..." />
        </label>
        <button className="btn btn-blue" type="submit" disabled={busy}>
          {busy ? 'Importing...' : 'Import'}
        </button>
      </form>

      {result && (
        <div className="card bank-result">
          <b>Imported {result.imported} transactions</b>
          {result.duplicatesSkipped > 0 && (
            <small>{result.duplicatesSkipped} were already imported and skipped</small>
          )}
        </div>
      )}

      {imports.length > 0 && <h2>Imports</h2>}
      {imports.map((i) => (
        <div key={i.id} className="card bank-imp">
          <div>
            <b>{i.filename}</b>
            <small>
              {i.bank ? i.bank + ' · ' : ''}
              {i.imported} imported · {i.duplicatesSkipped} duplicates ·{' '}
              {new Date(i.createdAt).toLocaleDateString('en-ZA')}
            </small>
          </div>
          <button className="btn btn-danger btn-sm" onClick={() => removeImport(i)}>
            Delete
          </button>
        </div>
      ))}

      <RecurringSection key={imports.length} />

      <h2>Transactions</h2>
      {!loading && txs.length === 0 && <p className="empty">No transactions yet. Import a statement above.</p>}
      {txs.length > 0 && (
        <div className="card">
          {txs.map((t) => (
            <div key={t.id} className="bank-tx">
              <span>{t.date}</span>
              <span>{t.description}</span>
              <b className={t.amount < 0 ? 'out' : 'in'}>{money(t.amount, t.currency)}</b>
            </div>
          ))}
        </div>
      )}
    </>
  )
}

import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { api, ApiError, getToken } from '../api'
import { useAuth } from '../auth'
import { money } from '../format'
import ReceiptProtection, { ProtectionSummary } from '../ReceiptProtection'
import '../app.css'
import '../subs.css'
import '../receipts.css'

type Receipt = {
  id: string
  originalFilename: string
  contentType: string
  sizeBytes: number
  retailer: string | null
  purchaseDate: string | null
  totalAmount: number | null
  currency: string
  category: string | null
  extractionStatus: 'PENDING' | 'EXTRACTED' | 'FAILED'
  warrantyExpiry: string | null
  returnDeadline: string | null
}

function statusBadge(s: Receipt['extractionStatus']) {
  if (s === 'EXTRACTED') return <span className="badge ok">Read automatically</span>
  if (s === 'FAILED') return <span className="badge bad">Could not read</span>
  return <span className="badge wait">Reading</span>
}

export default function Receipts() {
  const { logout } = useAuth()
  const fileRef = useRef<HTMLInputElement>(null)
  const camRef = useRef<HTMLInputElement>(null)
  const [items, setItems] = useState<Receipt[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [note, setNote] = useState('')
  const [uploading, setUploading] = useState(false)
  const [q, setQ] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [busyId, setBusyId] = useState<string | null>(null)
  const [editId, setEditId] = useState<string | null>(null)
  const [protId, setProtId] = useState<string | null>(null)
  const [eRetailer, setERetailer] = useState('')
  const [eDate, setEDate] = useState('')
  const [eAmount, setEAmount] = useState('')
  const [eCategory, setECategory] = useState('')
  const [eCurrency, setECurrency] = useState('ZAR')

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

  const load = useCallback(
    async (query: string, fromDate: string, toDate: string) => {
      const p = new URLSearchParams()
      if (query.trim()) p.set('q', query.trim())
      if (fromDate) p.set('from', fromDate)
      if (toDate) p.set('to', toDate)
      p.set('size', '100')
      try {
        setItems(await api<Receipt[]>('/api/receipts?' + p.toString()))
      } catch (err) {
        fail(err, 'Could not load your receipts.')
      } finally {
        setLoading(false)
      }
    },
    [fail],
  )

  useEffect(() => {
    load('', '', '')
  }, [load])

  async function upload(file: File | undefined) {
    if (!file) return
    setError('')
    setNote('')
    setUploading(true)
    const form = new FormData()
    form.append('file', file)
    try {
      const r = await api<Receipt>('/api/receipts', { method: 'POST', body: form })
      setNote(
        r.extractionStatus === 'EXTRACTED'
          ? 'Saved and read. Check the details below and fix anything that looks off.'
          : 'Saved. We could not read it automatically, so add the details by hand with Edit.',
      )
      await load(q, from, to)
    } catch (err) {
      if (err instanceof ApiError && err.status === 415) {
        setError('Only JPEG, PNG and PDF files are allowed')
      } else if (err instanceof ApiError && err.status === 413) {
        setError('That file is too big. The limit is 15 MB.')
      } else {
        fail(err, 'Could not upload that file.')
      }
    } finally {
      setUploading(false)
      if (fileRef.current) fileRef.current.value = ''
      if (camRef.current) camRef.current.value = ''
    }
  }

  function search(e: FormEvent) {
    e.preventDefault()
    setError('')
    load(q, from, to)
  }

  function clear() {
    setQ('')
    setFrom('')
    setTo('')
    load('', '', '')
  }

  function startEdit(r: Receipt) {
    setProtId(null)
    setEditId(r.id)
    setERetailer(r.retailer ?? '')
    setEDate(r.purchaseDate ?? '')
    setEAmount(r.totalAmount === null ? '' : String(r.totalAmount))
    setECategory(r.category ?? '')
    setECurrency(r.currency)
  }

  async function saveEdit(e: FormEvent, id: string) {
    e.preventDefault()
    setError('')
    setBusyId(id)
    try {
      await api('/api/receipts/' + id, {
        method: 'PUT',
        body: JSON.stringify({
          retailer: eRetailer,
          purchaseDate: eDate || null,
          totalAmount: eAmount === '' ? null : Number(eAmount),
          category: eCategory,
          currency: eCurrency,
        }),
      })
      setEditId(null)
      await load(q, from, to)
    } catch (err) {
      fail(err, 'Could not save those changes.')
    } finally {
      setBusyId(null)
    }
  }

  async function readAgain(id: string) {
    setError('')
    setNote('')
    setBusyId(id)
    try {
      await api('/api/receipts/' + id + '/extract', { method: 'POST' })
      await load(q, from, to)
    } catch (err) {
      fail(err, 'Could not read that receipt again.')
    } finally {
      setBusyId(null)
    }
  }

  async function viewOriginal(id: string) {
    setError('')
    const win = window.open('', '_blank')
    try {
      const res = await fetch('/api/receipts/' + id + '/file', {
        headers: { Authorization: 'Bearer ' + getToken() },
      })
      if (!res.ok) {
        throw new ApiError(res.status, 'Request failed')
      }
      const url = URL.createObjectURL(await res.blob())
      if (win) {
        win.location.href = url
      } else {
        window.location.href = url
      }
    } catch (err) {
      win?.close()
      fail(err, 'Could not open the original.')
    }
  }

  async function remove(r: Receipt) {
    if (!window.confirm('Delete this receipt and its original file? This cannot be undone.')) {
      return
    }
    setError('')
    try {
      await api('/api/receipts/' + r.id, { method: 'DELETE' })
      await load(q, from, to)
    } catch (err) {
      fail(err, 'Could not delete that receipt.')
    }
  }

  return (
    <>
      <h1>Receipts</h1>
      <p className="main-sub">Snap it once. We keep the original, read the details and make it searchable.</p>

      {error && <p className="auth-error">{error}</p>}
      {note && <p className="note">{note}</p>}

      <div className="upload-box">
        <div>
          <b>Add a receipt</b>
          <p>Take a photo or choose a JPEG, PNG or PDF, up to 15 MB. A flat, well-lit photo reads best.</p>
        </div>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center' }}>
          <button className="btn btn-amber btn-sm" type="button" disabled={uploading} onClick={() => camRef.current?.click()}>
            Take photo
          </button>
          <button className="btn btn-blue btn-sm" type="button" disabled={uploading} onClick={() => fileRef.current?.click()}>
            Choose file
          </button>
          {uploading && <b>Uploading and reading...</b>}
        </div>
        <input
          ref={camRef}
          type="file"
          accept="image/*"
          capture="environment"
          hidden
          onChange={(e) => upload(e.target.files?.[0])}
        />
        <input
          ref={fileRef}
          type="file"
          accept="image/jpeg,image/png,application/pdf"
          hidden
          onChange={(e) => upload(e.target.files?.[0])}
        />
      </div>

      <form className="filters" onSubmit={search}>
        <label className="field">
          Search
          <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Retailer, category or text on the slip" />
        </label>
        <label className="field">
          From
          <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
        </label>
        <label className="field">
          To
          <input type="date" value={to} onChange={(e) => setTo(e.target.value)} />
        </label>
        <div style={{ display: 'flex', gap: 8 }}>
          <button className="btn btn-blue btn-sm" type="submit">
            Search
          </button>
          <button className="btn btn-ghost btn-sm" type="button" onClick={clear}>
            Clear
          </button>
        </div>
      </form>

      {!loading && items.length === 0 && <p className="empty">No receipts found. Add your first one above.</p>}

      {items.map((r) => (
        <div key={r.id} className={'card rc' + (r.extractionStatus === 'FAILED' ? ' bad' : '')}>
          <div className="rc-top">
            <div>
              <b>{r.retailer || r.originalFilename}</b>
              {statusBadge(r.extractionStatus)}
              <small>
                {r.purchaseDate || 'No date'}
                {r.category ? ' · ' + r.category : ''}
                {' · ' + r.originalFilename}
              </small>
            </div>
            <div className="rc-amount">{r.totalAmount === null ? 'No amount' : money(r.totalAmount, r.currency)}</div>
          </div>

          <ProtectionSummary returnDeadline={r.returnDeadline} warrantyExpiry={r.warrantyExpiry} />

          <div className="rc-actions">
            <button className="btn btn-ghost btn-sm" onClick={() => viewOriginal(r.id)}>
              View original
            </button>
            <button className="btn btn-ghost btn-sm" onClick={() => (editId === r.id ? setEditId(null) : startEdit(r))}>
              {editId === r.id ? 'Close' : 'Edit'}
            </button>
            <button
              className="btn btn-ghost btn-sm"
              onClick={() => {
                setEditId(null)
                setProtId(protId === r.id ? null : r.id)
              }}
            >
              {protId === r.id ? 'Close dates' : 'Return and warranty'}
            </button>
            <button className="btn btn-ghost btn-sm" disabled={busyId === r.id} onClick={() => readAgain(r.id)}>
              {busyId === r.id ? 'Working...' : 'Read again'}
            </button>
            <button className="btn btn-danger btn-sm" onClick={() => remove(r)}>
              Delete
            </button>
          </div>

          {editId === r.id && (
            <form className="edit-form" onSubmit={(e) => saveEdit(e, r.id)}>
              <div className="form-grid">
                <label className="field">
                  Retailer
                  <input value={eRetailer} onChange={(e) => setERetailer(e.target.value)} maxLength={255} />
                </label>
                <label className="field">
                  Purchase date
                  <input type="date" value={eDate} onChange={(e) => setEDate(e.target.value)} />
                </label>
                <label className="field">
                  Total (R)
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={eAmount}
                    onChange={(e) => setEAmount(e.target.value)}
                  />
                </label>
                <label className="field">
                  Category
                  <input value={eCategory} onChange={(e) => setECategory(e.target.value)} maxLength={100} />
                </label>
              </div>
              <button className="btn btn-blue btn-sm" type="submit" disabled={busyId === r.id}>
                Save changes
              </button>
            </form>
          )}

          {protId === r.id && (
            <ReceiptProtection
              receiptId={r.id}
              purchaseDate={r.purchaseDate}
              returnDeadline={r.returnDeadline}
              warrantyExpiry={r.warrantyExpiry}
              onSaved={() => {
                setProtId(null)
                load(q, from, to)
              }}
            />
          )}
        </div>
      ))}
    </>
  )
}
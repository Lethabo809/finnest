import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import '../app.css'
import '../subs.css'
import '../bank.css'
import '../setup.css'

type Period = { start: string; end: string }

type AccountStatus = {
  id: string
  bankName: string
  nickname: string
  covered: boolean
  missing: Period[]
  importCount: number
  shortHistory: boolean
}

type Unassigned = {
  id: string
  filename: string
  periodStart: string | null
  periodEnd: string | null
}

type Status = {
  declaredAccountCount: number | null
  windowStart: string
  windowEnd: string
  accounts: AccountStatus[]
  unassignedImports: Unassigned[]
  readyCount: number
  allReady: boolean
}

type Imp = { imported: number; duplicatesSkipped: number }

type Fail = (err: unknown, fallback: string) => void

const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']

function day(iso: string) {
  const [y, m, d] = iso.split('-').map(Number)
  return d + ' ' + MONTHS[m - 1] + ' ' + y
}

function AccountCard({
  acct,
  windowStart,
  windowEnd,
  onChanged,
  onRemove,
  onShortHistory,
  fail,
  setError,
}: {
  acct: AccountStatus
  windowStart: string
  windowEnd: string
  onChanged: () => Promise<void>
  onRemove: (a: AccountStatus) => void
  onShortHistory: (a: AccountStatus, value: boolean) => Promise<void>
  fail: Fail
  setError: (m: string) => void
}) {
  const [file, setFile] = useState<File | null>(null)
  const [busy, setBusy] = useState(false)
  const [note, setNote] = useState('')
  const start = acct.shortHistory ? windowEnd.slice(0, 8) + '01' : windowStart

  async function upload(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = e.currentTarget
    if (!file) {
      setError('Choose a Capitec CSV statement first')
      return
    }
    setError('')
    setNote('')
    setBusy(true)
    try {
      const data = new FormData()
      data.append('file', file)
      data.append('bank', acct.bankName)
      data.append('accountId', acct.id)
      const r = await api<Imp>('/api/bank/imports', { method: 'POST', body: data })
      setNote(
        'Imported ' +
          r.imported +
          ' transactions' +
          (r.duplicatesSkipped > 0 ? ', ' + r.duplicatesSkipped + ' were already imported' : ''),
      )
      setFile(null)
      form.reset()
      await onChanged()
    } catch (err) {
      if (err instanceof ApiError && err.status === 400) {
        setError('That file could not be read. Use the CSV statement from Capitec.')
      } else {
        fail(err, 'Could not import that file.')
      }
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="card setup-acct">
      <div className="setup-acct-head">
        <div>
          <b>{acct.nickname}</b>
          <small>{acct.bankName}</small>
        </div>
        <span className={'setup-pill ' + (acct.covered ? 'ok' : 'warn')}>
          {acct.covered ? 'Ready' : 'Needs statements'}
        </span>
      </div>

      {acct.covered ? (
        <small>
          Statements cover {day(start)} to {day(windowEnd)}.
        </small>
      ) : acct.importCount === 0 ? (
        <small>
          Upload a statement covering {day(start)} to {day(windowEnd)}.
        </small>
      ) : (
        <small>
          Still missing: {acct.missing.map((m) => day(m.start) + ' to ' + day(m.end)).join(', ')}.
        </small>
      )}

      <label className="setup-short">
        <input
          type="checkbox"
          checked={acct.shortHistory}
          onChange={(e) => onShortHistory(acct, e.target.checked)}
        />
        <span>This account is newer than 3 months (only the last full month is needed)</span>
      </label>

      <form className="setup-upload" onSubmit={upload}>
        <label className="field">
          Capitec statement (.csv)
          <input type="file" accept=".csv,text/csv" onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
        </label>
        <button className="btn btn-blue" type="submit" disabled={busy}>
          {busy ? 'Importing...' : 'Upload statement'}
        </button>
        <button className="btn btn-danger btn-sm" type="button" onClick={() => onRemove(acct)}>
          Remove account
        </button>
      </form>
      {note && <small>{note}</small>}
    </div>
  )
}

function AddAccount({
  position,
  total,
  onAdd,
}: {
  position: number
  total: number
  onAdd: (nickname: string) => Promise<void>
}) {
  const [nickname, setNickname] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (!nickname.trim()) return
    setBusy(true)
    try {
      await onAdd(nickname.trim())
      setNickname('')
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="card setup-acct setup-count" onSubmit={submit}>
      <label className="field">
        Account {position} of {total}: give it a nickname
        <input value={nickname} onChange={(e) => setNickname(e.target.value)} placeholder="Main, Savings..." />
      </label>
      <button className="btn btn-blue" type="submit" disabled={busy || !nickname.trim()}>
        {busy ? 'Adding...' : 'Add Capitec account'}
      </button>
    </form>
  )
}

function UnassignedRow({
  item,
  accounts,
  onAssign,
}: {
  item: Unassigned
  accounts: AccountStatus[]
  onAssign: (importId: string, accountId: string) => Promise<void>
}) {
  const [target, setTarget] = useState('')
  const [busy, setBusy] = useState(false)

  async function assign() {
    if (!target) return
    setBusy(true)
    try {
      await onAssign(item.id, target)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="card bank-imp">
      <div>
        <b>{item.filename}</b>
        <small>
          {item.periodStart && item.periodEnd
            ? day(item.periodStart) + ' to ' + day(item.periodEnd)
            : 'Period unknown'}
        </small>
      </div>
      {accounts.length === 0 ? (
        <small>Add an account first.</small>
      ) : (
        <div className="setup-assign">
          <select value={target} onChange={(e) => setTarget(e.target.value)}>
            <option value="">Choose account</option>
            {accounts.map((a) => (
              <option key={a.id} value={a.id}>
                {a.nickname}
              </option>
            ))}
          </select>
          <button className="btn btn-blue btn-sm" onClick={assign} disabled={!target || busy}>
            Assign
          </button>
        </div>
      )}
    </div>
  )
}

export default function AccountsStep() {
  const { logout } = useAuth()
  const [status, setStatus] = useState<Status | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [count, setCount] = useState(1)
  const [busy, setBusy] = useState(false)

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
      const s = await api<Status>('/api/onboarding')
      setStatus(s)
      if (s.declaredAccountCount) setCount(s.declaredAccountCount)
    } catch (err) {
      fail(err, 'Could not load your setup.')
    } finally {
      setLoading(false)
    }
  }, [fail])

  useEffect(() => {
    load()
  }, [load])

  async function saveCount() {
    setError('')
    setBusy(true)
    try {
      setStatus(
        await api<Status>('/api/onboarding/account-count', {
          method: 'PUT',
          body: JSON.stringify({ count }),
        }),
      )
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        setError('You already have more accounts than that. Remove one first.')
      } else {
        fail(err, 'Could not save the number of accounts.')
      }
    } finally {
      setBusy(false)
    }
  }

  async function addAccount(nickname: string) {
    setError('')
    try {
      await api('/api/bank/accounts', {
        method: 'POST',
        body: JSON.stringify({ bankName: 'Capitec', nickname }),
      })
      await load()
    } catch (err) {
      fail(err, 'Could not add that account.')
    }
  }

  async function removeAccount(a: AccountStatus) {
    if (!window.confirm('Remove ' + a.nickname + '? Its statements stay, but will no longer be linked to an account.')) {
      return
    }
    setError('')
    try {
      await api('/api/bank/accounts/' + a.id, { method: 'DELETE' })
      await load()
    } catch (err) {
      fail(err, 'Could not remove that account.')
    }
  }

  async function setShortHistory(a: AccountStatus, value: boolean) {
    setError('')
    try {
      await api('/api/onboarding/accounts/' + a.id + '/short-history', {
        method: 'PATCH',
        body: JSON.stringify({ shortHistory: value }),
      })
      await load()
    } catch (err) {
      fail(err, 'Could not update that account.')
    }
  }

  async function assign(importId: string, accountId: string) {
    setError('')
    try {
      setStatus(
        await api<Status>('/api/onboarding/imports/' + importId + '/account', {
          method: 'PUT',
          body: JSON.stringify({ accountId }),
        }),
      )
    } catch (err) {
      fail(err, 'Could not link that statement.')
    }
  }

  const declared = status?.declaredAccountCount ?? null
  const accounts = status?.accounts ?? []

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Bank accounts and statements</h1>
          <p className="main-sub">
            We need the last three full months for every account you use. Download your
            statement from your Capitec app or online banking as a CSV file, then upload it here.
          </p>
        </div>
      </div>
      {error && <p className="auth-error">{error}</p>}
      {loading && <p className="empty">Loading...</p>}

      {status && (
        <>
          <div className="card setup-block setup-count">
            <label className="field">
              How many active bank accounts do you use?
              <select value={count} onChange={(e) => setCount(Number(e.target.value))}>
                {Array.from({ length: 10 }, (_, i) => i + 1).map((n) => (
                  <option key={n} value={n}>
                    {n}
                  </option>
                ))}
              </select>
            </label>
            <button className="btn btn-blue" onClick={saveCount} disabled={busy}>
              {busy ? 'Saving...' : declared ? 'Update' : 'Save'}
            </button>
          </div>

          {declared && (
            <>
              <p className="setup-progress">
                {status.readyCount} of {declared} accounts ready
              </p>
              {status.allReady && (
                <p className="setup-done">
                  All your accounts are covered for {day(status.windowStart)} to {day(status.windowEnd)}. Next:
                  review and finish.
                </p>
              )}
              {accounts.map((a) => (
                <AccountCard
                  key={a.id}
                  acct={a}
                  windowStart={status.windowStart}
                  windowEnd={status.windowEnd}
                  onChanged={load}
                  onRemove={removeAccount}
                  onShortHistory={setShortHistory}
                  fail={fail}
                  setError={setError}
                />
              ))}
              {accounts.length < declared && (
                <AddAccount position={accounts.length + 1} total={declared} onAdd={addAccount} />
              )}
            </>
          )}

          {status.unassignedImports.length > 0 && (
            <>
              <h2>Statements not linked to an account</h2>
              <p className="main-sub">Link each one to the account it belongs to, so it counts towards that account.</p>
              {status.unassignedImports.map((u) => (
                <UnassignedRow key={u.id} item={u} accounts={accounts} onAssign={assign} />
              ))}
            </>
          )}
        </>
      )}
    </>
  )
}

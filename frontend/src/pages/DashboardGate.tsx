import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, ApiError } from '../api'
import { useAuth } from '../auth'
import '../app.css'
import '../setup.css'
import Dashboard from './Dashboard'

export default function DashboardGate() {
  const { user, logout } = useAuth()
  const [completed, setCompleted] = useState<boolean | null>(null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    api<{ completed: boolean }>('/api/onboarding/completed')
      .then((r) => setCompleted(r.completed))
      .catch((err) => {
        if (err instanceof ApiError && err.status === 401) {
          logout()
        } else {
          setFailed(true)
        }
      })
  }, [logout])

  if (failed) {
    return <p className="auth-error">Could not load your dashboard.</p>
  }
  if (completed === null) {
    return <p className="empty">Loading...</p>
  }
  if (completed) {
    return <Dashboard />
  }

  const first = user?.fullName.split(' ')[0] ?? ''
  return (
    <div className="welcome">
      <h1>Welcome{first ? ', ' + first : ''}</h1>
      <p className="main-sub">Your dashboard is empty for now. FinNest needs a few details about your money first.</p>
      <div className="card welcome-card">
        <b>To get started</b>
        <p>
          Tell us your income and expenses, then upload your bank statements. Once that is done, we build your
          dashboard and start analysing everything.
        </p>
        <Link className="btn btn-blue" to="/app/setup">
          Set up your profile
        </Link>
      </div>
    </div>
  )
}

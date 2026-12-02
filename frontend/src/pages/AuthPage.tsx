import { useState, type FormEvent } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { ApiError } from '../api'
import { useAuth } from '../auth'
import '../app.css'

export default function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const isRegister = mode === 'register'
  const { token, login, register } = useAuth()
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  if (token) {
    return <Navigate to="/app" replace />
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError('')
    if (isRegister && password.length < 8) {
      setError('Password must be at least 8 characters')
      return
    }
    setBusy(true)
    try {
      if (isRegister) {
        await register(fullName, email, password)
      } else {
        await login(email, password)
      }
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        setError('Wrong email or password')
      } else if (err instanceof ApiError && err.status === 409) {
        setError('That email is already registered')
      } else if (err instanceof ApiError && err.status === 400) {
        setError('Check your details and try again')
      } else {
        setError('Could not reach FinNest. Check the backend is running.')
      }
      setBusy(false)
    }
  }

  return (
    <main className="auth-page">
      <form className="auth-card" onSubmit={submit}>
        <h1>{isRegister ? 'Create your home' : 'Welcome back'}</h1>
        <p className="auth-sub">
          {isRegister ? 'Your entire financial life. One home.' : 'Log in to see what is coming up.'}
        </p>
        {error && <p className="auth-error">{error}</p>}
        {isRegister && (
          <label className="field">
            Full name
            <input value={fullName} onChange={(e) => setFullName(e.target.value)} required maxLength={255} />
          </label>
        )}
        <label className="field">
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </label>
        <label className="field">
          Password
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            minLength={isRegister ? 8 : undefined}
          />
        </label>
        <button className="btn btn-blue" type="submit" disabled={busy}>
          {busy ? 'One moment...' : isRegister ? 'Create account' : 'Log in'}
        </button>
        <p className="auth-switch">
          {isRegister ? (
            <>
              Already have an account? <Link to="/login">Log in</Link>
            </>
          ) : (
            <>
              New here? <Link to="/register">Create an account</Link>
            </>
          )}
        </p>
      </form>
    </main>
  )
}
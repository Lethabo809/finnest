import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from './auth'
import './app.css'
import './subs.css'

function linkClass({ isActive }: { isActive: boolean }) {
  return 'side-link' + (isActive ? ' on' : '')
}

export default function Layout() {
  const { user, logout } = useAuth()

  return (
    <div className="shell">
      <aside className="side">
        <div className="side-logo">FinNest</div>
        <NavLink to="/app" end className={linkClass}>
          Dashboard
        </NavLink>
        <NavLink to="/app/setup" className={linkClass}>
          Set up profile
        </NavLink>
        <NavLink to="/app/subscriptions" className={linkClass}>
          Subscriptions
        </NavLink>
        <NavLink to="/app/receipts" className={linkClass}>
          Receipts
        </NavLink>
        <NavLink to="/app/bank" className={linkClass}>
          Bank statements
        </NavLink>
        <NavLink to="/app/matches" className={linkClass}>
          Receipt matches
        </NavLink>
        <NavLink to="/app/reminders" className={linkClass}>
          Reminders
        </NavLink>
        <NavLink to="/app/debts" className={linkClass}>
          Debts
        </NavLink>
        <div className="side-foot">
          {user?.email}
          <div>
            <button onClick={logout}>Log out</button>
          </div>
        </div>
      </aside>
      <main className="main">
        <Outlet />
      </main>
    </div>
  )
}
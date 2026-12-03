import type { ReactElement } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth'
import Landing from './Landing'
import Layout from './Layout'
import AuthPage from './pages/AuthPage'
import Bank from './pages/Bank'
import DashboardGate from './pages/DashboardGate'
import Debts from './pages/Debts'
import Receipts from './pages/Receipts'
import Matches from './pages/Matches'
import Reminders from './pages/Reminders'
import Setup from './pages/Setup'
import Subscriptions from './pages/Subscriptions'

function Protected({ children }: { children: ReactElement }) {
  const { token } = useAuth()
  return token ? children : <Navigate to="/login" replace />
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<Landing />} />
          <Route path="/login" element={<AuthPage mode="login" />} />
          <Route path="/register" element={<AuthPage mode="register" />} />
          <Route
            path="/app"
            element={
              <Protected>
                <Layout />
              </Protected>
            }
          >
            <Route index element={<DashboardGate />} />
            <Route path="subscriptions" element={<Subscriptions />} />
            <Route path="receipts" element={<Receipts />} />
            <Route path="matches" element={<Matches />} />
            <Route path="reminders" element={<Reminders />} />
            <Route path="bank" element={<Bank />} />
            <Route path="debts" element={<Debts />} />
            <Route path="setup" element={<Setup />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
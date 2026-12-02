import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { login, register } from '../lib/liveClient'
import { useAuth } from '../store/auth'
import { Panel } from '../components/Panel'
import { Field } from '../components/Field'
import { Button } from '../components/Button'

export default function Login() {
  const [mode, setMode] = useState<'login' | 'register'>('login')
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const setAuth = useAuth((s) => s.setAuth)
  const navigate = useNavigate()

  async function submit() {
    setError(null)
    setBusy(true)
    try {
      const fn = mode === 'login' ? login : register
      const res = await fn(username.trim(), password)
      setAuth(res.token, res.username)
      navigate('/live')
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Something went wrong')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="mx-auto mt-10 max-w-[420px]">
      <header className="mb-5 text-center">
        <h1 className="text-[22px] font-semibold">Live Auctions</h1>
        <p className="mt-1 text-[13px] text-muted">Sign in to join a campaign auction and bid in real time</p>
      </header>

      <Panel title={mode === 'login' ? 'Sign in' : 'Create account'}>
        <div className="mb-3 flex gap-1 rounded-lg bg-bg p-1">
          {(['login', 'register'] as const).map((m) => (
            <button
              key={m}
              onClick={() => { setMode(m); setError(null) }}
              className={`flex-1 rounded-md px-3 py-1.5 text-[12.5px] font-medium transition ${
                mode === m ? 'bg-accent-grad text-white' : 'text-muted hover:text-text'
              }`}
            >
              {m === 'login' ? 'Sign in' : 'Register'}
            </button>
          ))}
        </div>

        <div className="flex flex-col gap-3">
          <Field label="Username" value={username} onChange={setUsername} placeholder="e.g. alice" />
          <label className="block">
            <span className="mb-1.5 block text-[11px] uppercase tracking-wide text-muted">Password</span>
            <input
              type="password"
              className="w-full rounded-lg border border-border bg-bg px-3 py-2 text-sm text-text outline-none focus:border-accent"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Enter' && username && password) submit() }}
              placeholder="••••••"
            />
          </label>
        </div>

        {error && <p className="mt-3 text-[12px] text-danger">{error}</p>}

        <div className="mt-4">
          <Button onClick={submit} disabled={busy || !username || !password} className="w-full">
            {busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account & join'}
          </Button>
        </div>
      </Panel>
    </div>
  )
}

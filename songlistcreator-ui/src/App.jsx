import { useState } from 'react'
import { BrowserRouter as Router, Routes, Route, Link } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext'
import { useAuth } from './context/useAuth'
import GoogleSignInButton from './components/GoogleSignInButton'
import Modal from './components/Modal'
import SongList from './components/SongList'
import SongEditor from './components/SongEditor'
import SongViewer from './components/SongViewer'
import SetListList from './components/SetListList'
import SetListEditor from './components/SetListEditor'
import SetListViewer from './components/SetListViewer'
import ArrangerCatalog from './components/ArrangerCatalog'
import ManagePage from './components/ManagePage'

const ROLE_BADGE_MAP = {
  VIEWER: { label: 'View Only', classes: 'bg-gray-500/20 text-gray-300 border-gray-500/30' },
  EDITOR: { label: 'Editor', classes: 'bg-amber-500/20 text-amber-300 border-amber-500/30' },
  ADMIN: { label: 'Admin', classes: 'bg-emerald-500/20 text-emerald-300 border-emerald-500/30' }
}

const DEV_ROLES = [
  { role: 'ANONYMOUS', label: 'Guest' },
  { role: 'VIEWER', label: 'Viewer' },
  { role: 'EDITOR', label: 'Editor' },
  { role: 'ADMIN', label: 'Admin' }
]

function GuardedRoute({ allowed, loading, title, message, children }) {
  if (loading) {
    return <div className="text-center mt-10 text-amber-200/60">Checking permissions...</div>
  }
  if (!allowed) {
    return (
      <div className="max-w-lg mx-auto glass-panel text-center py-10 space-y-3">
        <h2 className="text-2xl font-heading font-bold text-amber-100">{title}</h2>
        <p className="text-sm text-gray-400">{message}</p>
        <div className="pt-2">
          <Link to="/" className="btn-secondary text-sm">Back to Songs</Link>
        </div>
      </div>
    )
  }
  return children
}

function AppShell() {
  const [menuOpen, setMenuOpen] = useState(false)
  const [signInOpen, setSignInOpen] = useState(false)
  const [signInError, setSignInError] = useState(null)

  const {
    user,
    role,
    isAuthenticated,
    isEditor,
    isAdmin,
    devMode,
    googleClientId,
    loading,
    loginWithGoogle,
    devLogin,
    logout
  } = useAuth()

  const badge = ROLE_BADGE_MAP[role]
  const userInitial = (user?.name || user?.email || 'G').charAt(0).toUpperCase()

  const handleGoogleCredential = async (credential) => {
    setSignInError(null)
    try {
      await loginWithGoogle(credential)
      setSignInOpen(false)
    } catch (err) {
      console.error('Google login failed:', err)
      setSignInError(err.response?.data?.error || 'Sign-in failed. Please try again.')
    }
  }

  return (
    <Router>
      <div className="min-h-screen text-white font-body w-full max-w-full overflow-x-hidden">
        {/* ── Navigation ── */}
        <nav className="glass-panel mb-4 sm:mb-8 !rounded-none sm:!rounded-xl">
          <div className="flex justify-between items-center gap-2">
            {/* Left: auth badge + brand */}
            <div className="flex items-center gap-2.5 sm:gap-5 min-w-0">
              {isAuthenticated && user ? (
                <div className="flex items-center gap-2 pl-1 sm:pl-1.5 pr-2 sm:pr-3 py-1 bg-white/5 border border-amber-900/20 rounded-full shrink-0">
                  {user.picture ? (
                    <img
                      src={user.picture}
                      alt={user.name || user.email}
                      className="w-7 h-7 sm:w-8 sm:h-8 rounded-full object-cover border border-amber-500/30"
                      referrerPolicy="no-referrer"
                    />
                  ) : (
                    <div className="w-7 h-7 sm:w-8 sm:h-8 rounded-full bg-gradient-to-tr from-amber-600 to-yellow-500 flex items-center justify-center shadow-lg">
                      <span className="font-bold text-xs sm:text-sm text-navy-900">{userInitial}</span>
                    </div>
                  )}
                  <div className="text-left hidden sm:block max-w-[150px]">
                    <p className="text-xs font-medium leading-none truncate">{user.name || user.email}</p>
                    {badge && (
                      <span className={`inline-block mt-1 text-[10px] px-1.5 py-0.5 rounded border leading-none ${badge.classes}`}>
                        {badge.label}
                      </span>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={logout}
                    className="text-[11px] text-gray-400 hover:text-amber-300 transition-colors pl-1 border-l border-amber-900/30"
                    title="Sign out"
                  >
                    Sign Out
                  </button>
                </div>
              ) : (
                <div className="flex items-center gap-2 pl-1.5 pr-2 py-1 bg-white/5 border border-amber-900/20 rounded-full shrink-0">
                  <div className="w-7 h-7 rounded-full bg-white/10 flex items-center justify-center">
                    <span className="font-bold text-xs text-gray-300">G</span>
                  </div>
                  <span className="text-xs text-gray-300 hidden sm:inline">Guest</span>
                  <button
                    type="button"
                    onClick={() => {
                      setSignInError(null)
                      setSignInOpen(true)
                    }}
                    className="text-xs font-medium text-amber-300 hover:text-amber-200 px-2 py-0.5 rounded-full bg-amber-500/15 border border-amber-500/30 transition-colors"
                  >
                    Sign In
                  </button>
                </div>
              )}

              <Link to="/" className="font-heading text-lg sm:text-2xl font-bold bg-clip-text text-transparent bg-gradient-to-r from-amber-400 via-yellow-300 to-amber-500 truncate flex items-center gap-2">
                <span className="text-2xl sm:text-3xl" aria-hidden="true">𝄞</span>
                <span className="hidden sm:inline">SongList Creator</span>
                <span className="sm:hidden">SLC</span>
              </Link>
            </div>

            {/* Right: desktop nav links */}
            <div className="hidden md:flex items-center gap-4">
              {devMode && (
                <div className="flex items-center gap-1 bg-navy-950/60 border border-amber-900/30 rounded-lg p-1" title="Local Dev Role Switcher">
                  <span className="text-[10px] font-mono text-gray-400 px-1.5">DEV</span>
                  {DEV_ROLES.map(item => (
                    <button
                      key={item.role}
                      type="button"
                      onClick={() => devLogin(item.role)}
                      className={`px-2 py-0.5 rounded text-[11px] font-medium transition-colors ${role === item.role
                          ? 'bg-amber-500/25 text-amber-200 border border-amber-400/40'
                          : 'text-gray-400 hover:text-gray-200'
                        }`}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
              )}
              <Link to="/" className="text-gray-300 hover:text-amber-400 transition-colors text-sm font-medium">Songs</Link>
              <Link to="/setlists" className="text-gray-300 hover:text-amber-400 transition-colors text-sm font-medium">Set Lists</Link>
              <Link to="/arrangers" className="text-gray-300 hover:text-amber-400 transition-colors text-sm font-medium">Arrangers</Link>
              {isEditor && (
                <Link to="/new" className="btn-primary">New Song</Link>
              )}
            </div>

            {/* Right: mobile hamburger */}
            <button
              type="button"
              className="md:hidden flex flex-col gap-1.5 p-2 rounded-lg hover:bg-white/10 transition-colors"
              onClick={() => setMenuOpen(!menuOpen)}
              aria-label="Toggle menu"
              aria-expanded={menuOpen}
            >
              <span className={`block w-5 h-0.5 bg-amber-400 transition-all duration-200 ${menuOpen ? 'rotate-45 translate-y-2' : ''}`} />
              <span className={`block w-5 h-0.5 bg-amber-400 transition-all duration-200 ${menuOpen ? 'opacity-0' : ''}`} />
              <span className={`block w-5 h-0.5 bg-amber-400 transition-all duration-200 ${menuOpen ? '-rotate-45 -translate-y-2' : ''}`} />
            </button>
          </div>

          {/* Mobile dropdown menu */}
          {menuOpen && (
            <div className="md:hidden mt-4 pt-4 border-t border-amber-900/20 flex flex-col gap-3">
              {devMode && (
                <div className="flex flex-wrap items-center gap-1.5 bg-navy-950/60 border border-amber-900/30 rounded-lg p-1.5">
                  <span className="text-[10px] font-mono text-gray-400 px-1">DEV:</span>
                  {DEV_ROLES.map(item => (
                    <button
                      key={item.role}
                      type="button"
                      onClick={() => devLogin(item.role)}
                      className={`px-2 py-1 rounded text-xs font-medium transition-colors ${role === item.role
                          ? 'bg-amber-500/25 text-amber-200 border border-amber-400/40'
                          : 'text-gray-400 hover:text-gray-200'
                        }`}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
              )}
              <Link to="/" onClick={() => setMenuOpen(false)} className="text-gray-300 hover:text-amber-400 transition-colors py-2 text-sm font-medium">Songs</Link>
              <Link to="/setlists" onClick={() => setMenuOpen(false)} className="text-gray-300 hover:text-amber-400 transition-colors py-2 text-sm font-medium">Set Lists</Link>
              <Link to="/arrangers" onClick={() => setMenuOpen(false)} className="text-gray-300 hover:text-amber-400 transition-colors py-2 text-sm font-medium">Arrangers</Link>
              {isEditor && (
                <Link to="/new" onClick={() => setMenuOpen(false)} className="btn-primary text-center">New Song</Link>
              )}
            </div>
          )}
        </nav>

        {/* ── Routes ── */}
        <Routes>
          <Route path="/" element={<SongList />} />
          <Route
            path="/new"
            element={
              <GuardedRoute
                allowed={isEditor}
                loading={loading}
                title="Editor Access Required"
                message="Please sign in with an allowlisted Google account to create or edit songs."
              >
                <SongEditor />
              </GuardedRoute>
            }
          />
          <Route
            path="/edit/:id"
            element={
              <GuardedRoute
                allowed={isEditor}
                loading={loading}
                title="Editor Access Required"
                message="Please sign in with an allowlisted Google account to edit songs."
              >
                <SongEditor />
              </GuardedRoute>
            }
          />
          <Route path="/song/:id" element={<SongViewer />} />
          <Route path="/setlists" element={<SetListList />} />
          <Route path="/setlists/new" element={<SetListEditor />} />
          <Route path="/setlists/view" element={<SetListViewer />} />
          <Route path="/setlists/:id" element={<SetListViewer />} />
          <Route
            path="/setlists/:id/edit"
            element={
              <GuardedRoute
                allowed={isEditor}
                loading={loading}
                title="Editor Access Required"
                message="Please sign in with an allowlisted Google account to edit saved set lists."
              >
                <SetListEditor />
              </GuardedRoute>
            }
          />
          <Route path="/arrangers" element={<ArrangerCatalog />} />
          <Route
            path="/manage"
            element={
              <GuardedRoute
                allowed={isAdmin}
                loading={loading}
                title="Access Denied"
                message="This management area is restricted to configured administrators."
              >
                <ManagePage />
              </GuardedRoute>
            }
          />
          <Route
            path="*"
            element={
              <div className="max-w-lg mx-auto glass-panel text-center py-12 space-y-3">
                <h2 className="text-2xl font-heading font-bold text-amber-100">Page Not Found</h2>
                <p className="text-sm text-gray-400">The page you are looking for does not exist.</p>
                <div className="pt-2">
                  <Link to="/" className="btn-primary text-sm">Back to Songs</Link>
                </div>
              </div>
            }
          />
        </Routes>

        {/* ── Sign In Modal ── */}
        {signInOpen && (
          <Modal
            onClose={() => setSignInOpen(false)}
            labelledBy="sign-in-dialog-title"
            maxWidthClass="max-w-sm"
            panelClassName="p-6 space-y-4 text-center relative"
          >
            <button
              type="button"
              onClick={() => setSignInOpen(false)}
              className="absolute top-3 right-3 text-gray-400 hover:text-white text-lg leading-none px-2 py-1"
              aria-label="Close sign in dialog"
            >
              ✕
            </button>
            <h3 id="sign-in-dialog-title" className="text-xl font-heading font-bold text-amber-100">Sign In</h3>
            <p className="text-xs text-gray-400">
              Sign in with your Google account. Allowlisted users can create and edit shared songs and set lists.
            </p>

            {signInError && (
              <div className="p-2.5 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs">
                {signInError}
              </div>
            )}

            {googleClientId ? (
              <div className="py-2 flex justify-center">
                <GoogleSignInButton
                  clientId={googleClientId}
                  onCredential={handleGoogleCredential}
                  onError={(msg) => setSignInError(msg)}
                />
              </div>
            ) : devMode ? (
              <div className="space-y-2 pt-1">
                <p className="text-xs text-amber-200/80">Local Dev Mode — select a test role:</p>
                <div className="grid grid-cols-2 gap-2">
                  {DEV_ROLES.filter(r => r.role !== 'ANONYMOUS').map(item => (
                    <button
                      key={item.role}
                      type="button"
                      onClick={async () => {
                        await devLogin(item.role)
                        setSignInOpen(false)
                      }}
                      className="btn-secondary text-xs py-2"
                    >
                      Sign in as {item.label}
                    </button>
                  ))}
                </div>
              </div>
            ) : (
              <p className="text-xs text-gray-400 py-2">
                Google Sign-In is not configured on this server yet.
              </p>
            )}
          </Modal>
        )}
      </div>
    </Router>
  )
}

function App() {
  return (
    <AuthProvider>
      <AppShell />
    </AuthProvider>
  )
}

export default App

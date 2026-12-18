import { useState } from 'react';
import type { FormEvent } from 'react';
import { fetchClaims, toBasicAuthorization } from './api';
import type { ClaimSummary } from './api';
import './App.css';

const companyName = 'Sahyadri General Insurance';

function BrandMark() {
  return (
    <div className="brand-mark" aria-hidden="true">
      <span>CF</span>
    </div>
  );
}

function LockIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" className="lock-icon">
      <rect x="5" y="10" width="14" height="11" rx="2.2" />
      <path d="M8 10V7a4 4 0 0 1 8 0v3" />
      <path d="M12 14v3" />
    </svg>
  );
}

function ArrowIcon() {
  return (
    <svg viewBox="0 0 20 20" aria-hidden="true" className="arrow-icon">
      <path d="M3.5 10h12m-5-5 5 5-5 5" />
    </svg>
  );
}

function EmptyClaimsIcon() {
  return (
    <svg viewBox="0 0 112 96" aria-hidden="true" className="empty-illustration">
      <rect x="19" y="10" width="63" height="76" rx="10" fill="#fff" stroke="#d9e4e8" strokeWidth="2" />
      <path d="M32 29h36M32 40h24M32 51h18" stroke="#d9e4e8" strokeWidth="4" strokeLinecap="round" />
      <circle cx="75" cy="66" r="22" fill="#e9f5f2" stroke="#fff" strokeWidth="5" />
      <path d="m66 66 6 6 12-14" fill="none" stroke="#247a70" strokeWidth="3.5" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

function LoginScreen({ onLogin }: { onLogin: (username: string, password: string) => Promise<void> }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError('');
    setIsSubmitting(true);

    try {
      await onLogin(username.trim(), password);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Sign in failed. Please try again.');
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <main className="login-layout">
      <section className="welcome-panel" aria-label="ClaimFlow introduction">
        <div className="brand-lockup">
          <BrandMark />
          <span>ClaimFlow</span>
        </div>

        <div className="welcome-copy">
          <p className="eyebrow eyebrow-light">MOTOR CLAIMS WORKSPACE</p>
          <h1>Claims, clearly in view.</h1>
          <p className="welcome-description">
            A calm, connected workspace for the people who help every claim move forward.
          </p>
        </div>

        <div className="welcome-footer">
          <span className="status-dot" />
          <span>Secure workspace</span>
          <span className="footer-divider">·</span>
          <span>Release 1.0</span>
        </div>
        <div className="welcome-orbit orbit-one" />
        <div className="welcome-orbit orbit-two" />
      </section>

      <section className="login-panel">
        <div className="login-card">
          <div className="mobile-brand-lockup">
            <BrandMark />
            <span>ClaimFlow</span>
          </div>
          <div className="login-heading">
            <div className="login-icon-wrap"><LockIcon /></div>
            <p className="eyebrow">WELCOME BACK</p>
            <h2>Sign in to your workspace</h2>
            <p className="login-subtitle">Use your team account to continue.</p>
          </div>

          <form className="login-form" onSubmit={handleSubmit}>
            <label htmlFor="username">Username</label>
            <input
              autoComplete="username"
              id="username"
              name="username"
              onChange={(event) => setUsername(event.target.value)}
              placeholder="Enter your username"
              required
              value={username}
            />

            <div className="password-label-row">
              <label htmlFor="password">Password</label>
            </div>
            <input
              autoComplete="current-password"
              id="password"
              name="password"
              onChange={(event) => setPassword(event.target.value)}
              placeholder="Enter your password"
              required
              type="password"
              value={password}
            />

            {error && <p className="form-error" role="alert">{error}</p>}

            <button className="primary-button login-button" disabled={isSubmitting} type="submit">
              <span>{isSubmitting ? 'Signing in…' : 'Sign in'}</span>
              {!isSubmitting && <ArrowIcon />}
            </button>
          </form>

          <div className="login-security-note">
            <LockIcon />
            <span>Your sign-in is protected by your organization.</span>
          </div>
        </div>
        <footer className="login-panel-footer">© 2026 ClaimFlow · Claims Core</footer>
      </section>
    </main>
  );
}

function ClaimsWorkspace({
  claims,
  username,
  onLogout,
}: {
  claims: ClaimSummary[];
  username: string;
  onLogout: () => void;
}) {
  return (
    <main className="workspace-shell">
      <aside className="sidebar">
        <div className="brand-lockup sidebar-brand">
          <BrandMark />
          <span>ClaimFlow</span>
        </div>
        <div className="sidebar-section-label">WORKSPACE</div>
        <div className="sidebar-nav-item active">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <rect x="4" y="4" width="16" height="16" rx="3" />
            <path d="M8 9h8M8 13h8M8 17h4" />
          </svg>
          <span>Claims</span>
          <span className="nav-count">{claims.length}</span>
        </div>
        <div className="sidebar-bottom">
          <div className="sidebar-tenant-badge">SG</div>
          <div className="sidebar-tenant-copy">
            <strong>{companyName}</strong>
            <span>Claims workspace</span>
          </div>
        </div>
      </aside>

      <section className="workspace-main">
        <header className="topbar">
          <div className="breadcrumb"><span>Workspace</span><span>/</span><strong>Claims</strong></div>
          <div className="account-menu">
            <div className="avatar" aria-hidden="true">{username.slice(0, 1).toUpperCase()}</div>
            <span className="account-name">{username}</span>
            <button className="text-button" onClick={onLogout} type="button">Sign out</button>
          </div>
        </header>

        <div className="page-content">
          <div className="page-heading-row">
            <div>
              <p className="eyebrow">{companyName.toUpperCase()}</p>
              <h1>Claims</h1>
              <p className="page-subtitle">View and manage your company’s motor claims.</p>
            </div>
            <div className="claims-total"><span className="total-dot" />{claims.length} total</div>
          </div>

          <section className="claims-card" aria-label="Claims list">
            <div className="claims-card-heading">
              <div>
                <h2>All claims</h2>
                <p>Your company’s claims appear here.</p>
              </div>
              <div className="list-filter-label">ALL STATUS</div>
            </div>

            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Claim number</th>
                    <th>Policy number</th>
                    <th>Date of loss</th>
                    <th>Stage</th>
                  </tr>
                </thead>
                <tbody>
                  {claims.map((claim) => (
                    <tr key={claim.claimNumber}>
                      <td className="claim-number">{claim.claimNumber}</td>
                      <td>{claim.policyNumber}</td>
                      <td>{claim.dateOfLoss}</td>
                      <td><span className="stage-pill">{claim.stage.replaceAll('_', ' ')}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {claims.length === 0 && (
              <div className="empty-state">
                <EmptyClaimsIcon />
                <h3>No claims yet</h3>
                <p>When a claim is registered for your company, it will appear here.</p>
              </div>
            )}

            <div className="claims-card-footer">
              <span>Showing {claims.length} {claims.length === 1 ? 'claim' : 'claims'}</span>
              <span className="company-scope"><span className="scope-dot" />Company data only</span>
            </div>
          </section>
          <p className="workspace-footnote">Claim information is limited to your organization and assigned access.</p>
        </div>
      </section>
    </main>
  );
}

export default function App() {
  const [authorization, setAuthorization] = useState<string | null>(null);
  const [username, setUsername] = useState('');
  const [claims, setClaims] = useState<ClaimSummary[]>([]);

  async function handleLogin(loginName: string, password: string) {
    const credentials = toBasicAuthorization(loginName, password);
    const result = await fetchClaims(credentials);
    setUsername(loginName);
    setClaims(result);
    setAuthorization(credentials);
  }

  function handleLogout() {
    setAuthorization(null);
    setUsername('');
    setClaims([]);
  }

  if (!authorization) {
    return <LoginScreen onLogin={handleLogin} />;
  }

  return <ClaimsWorkspace claims={claims} onLogout={handleLogout} username={username} />;
}

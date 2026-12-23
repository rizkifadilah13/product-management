import { useState, type FormEvent } from 'react';
import { ApiError, apiRequest } from '../api';
import type { LoginResponse, User } from '../types';

interface Props {
  message: string;
  onLogin: (session: LoginResponse) => void;
}

export default function AuthForm({ message, onLogin }: Props) {
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [notice, setNotice] = useState('');

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setFieldErrors({});
    setNotice('');
    try {
      const options = {
        method: 'POST',
        body: JSON.stringify({ email: email.trim(), password }),
      };
      if (mode === 'register') {
        await apiRequest<User>('/auth/register', options);
        setMode('login');
        setPassword('');
        setNotice('Account created. Please log in.');
      } else {
        const result = await apiRequest<LoginResponse>('/auth/login', options);
        onLogin(result);
      }
    } catch (error) {
      setError(error instanceof Error ? error.message : 'Something went wrong.');
      if (error instanceof ApiError) setFieldErrors(error.errors);
    } finally {
      setBusy(false);
    }
  }

  function switchMode() {
    setMode(mode === 'login' ? 'register' : 'login');
    setPassword('');
    setError('');
    setFieldErrors({});
    setNotice('');
  }

  return (
    <section className="auth-form">
      <h2>{mode === 'login' ? 'Login' : 'Register'}</h2>
      {(notice || message) && <p role="status">{notice || message}</p>}
      {error && <p role="alert" className="error">{error}</p>}
      <form onSubmit={submit}>
        <fieldset disabled={busy}>
          <label htmlFor="email">Email</label>
          <input id="email" type="email" autoComplete="email" required maxLength={254}
            value={email} onChange={(event) => setEmail(event.target.value)}
            aria-invalid={Boolean(fieldErrors.email)} aria-describedby="email-error" />
          <small id="email-error" className="error">{fieldErrors.email}</small>

          <label htmlFor="password">Password</label>
          <input id="password" type="password" required maxLength={64}
            minLength={mode === 'register' ? 8 : undefined}
            autoComplete={mode === 'register' ? 'new-password' : 'current-password'}
            value={password} onChange={(event) => setPassword(event.target.value)}
            aria-invalid={Boolean(fieldErrors.password)} aria-describedby="password-help password-error" />
          <small id="password-help">{mode === 'register' ? 'Use 8 to 64 characters (up to 72 UTF-8 bytes).' : ''}</small>
          <small id="password-error" className="error">{fieldErrors.password}</small>

          <div className="actions">
            <button type="submit">{busy ? 'Please wait...' : mode === 'login' ? 'Login' : 'Register'}</button>
            <button type="button" onClick={switchMode}>
              {mode === 'login' ? 'Create account' : 'Back to login'}
            </button>
          </div>
        </fieldset>
      </form>
      <p className="hint">You will need to log in again after reloading this page.</p>
    </section>
  );
}

import { useState } from 'react';
import AuthForm from './components/AuthForm';
import ProductsPage from './components/ProductsPage';
import type { LoginResponse } from './types';

export default function App() {
  // Keep the token in memory. Reloading the page clears the login.
  const [session, setSession] = useState<LoginResponse | null>(null);
  const [message, setMessage] = useState('');

  function logout(reason = 'You have logged out.') {
    setSession(null);
    setMessage(reason);
  }

  return (
    <main>
      <header>
        <h1>Product Management</h1>
        {session && (
          <div>
            <span>{session.user.email}</span>{' '}
            <button type="button" onClick={() => logout()}>Logout</button>
          </div>
        )}
      </header>

      {session ? (
        <ProductsPage
          token={session.accessToken}
          onSessionExpired={() => logout('Your session has expired. Please log in again.')}
        />
      ) : (
        <AuthForm
          message={message}
          onLogin={(result) => {
            setMessage('');
            setSession(result);
          }}
        />
      )}
    </main>
  );
}

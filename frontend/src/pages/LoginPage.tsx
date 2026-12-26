import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Button, Card, FormField, InlineAlert, fieldInputClass } from '../components';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage, extractFieldErrors } from '../services/api';

interface LocationState {
  from?: { pathname?: string };
  registered?: boolean;
  email?: string;
}

export function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { login } = useAuth();
  const state = (location.state as LocationState | null) ?? null;

  const [email, setEmail] = useState(state?.email ?? '');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const errors: Record<string, string> = {};
    if (!email.trim()) {
      errors.email = 'Email is required.';
    }
    if (!password) {
      errors.password = 'Password is required.';
    }
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setFormError('Please correct the highlighted fields and try again.');
      return;
    }

    setSubmitting(true);
    setFieldErrors({});
    setFormError(null);
    try {
      await login({ email: email.trim(), password });
      const redirectTo = state?.from?.pathname || '/';
      navigate(redirectTo, { replace: true });
    } catch (err) {
      setFieldErrors(extractFieldErrors(err));
      setFormError(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Card className="p-6 sm:p-8">
      <div className="mb-6">
        <h1 className="text-[28px] font-semibold leading-tight tracking-tight text-ink">
          Sign in
        </h1>
        <p className="mt-1.5 text-sm text-secondary">
          Access your WasteTrade AI business account.
        </p>
      </div>

      <div className="space-y-4">
        {state?.registered && !formError && (
          <InlineAlert tone="success" title="Account created">
            Your business account is ready. Sign in with your email and password.
          </InlineAlert>
        )}

        {formError && (
          <InlineAlert tone="error" title="Could not sign in">
            {formError}
          </InlineAlert>
        )}

        <form onSubmit={handleSubmit} noValidate className="space-y-4">
          <FormField id="login-email" label="Work email" required error={fieldErrors.email}>
            <input
              id="login-email"
              type="email"
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              aria-invalid={Boolean(fieldErrors.email)}
              aria-describedby={fieldErrors.email ? 'login-email-error' : undefined}
              placeholder="name@company.com"
              className={fieldInputClass}
            />
          </FormField>

          <FormField id="login-password" label="Password" required error={fieldErrors.password}>
            <input
              id="login-password"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              aria-invalid={Boolean(fieldErrors.password)}
              aria-describedby={fieldErrors.password ? 'login-password-error' : undefined}
              className={fieldInputClass}
            />
          </FormField>

          <Button type="submit" isLoading={submitting} className="w-full">
            Sign in
          </Button>
        </form>

        <p className="pt-2 text-center text-sm text-secondary">
          New to WasteTrade AI?{' '}
          <Link to="/register" className="font-medium text-forest hover:underline">
            Register your business
          </Link>
        </p>
      </div>
    </Card>
  );
}

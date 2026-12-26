import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Button, Card, FormField, InlineAlert, fieldInputClass } from '../components';
import { extractErrorMessage, extractFieldErrors } from '../services/api';
import { registerAccount } from '../services/authService';

interface FormState {
  name: string;
  email: string;
  password: string;
  businessName: string;
  address: string;
  city: string;
  state: string;
  postalCode: string;
  latitude: string;
  longitude: string;
}

const initialForm: FormState = {
  name: '',
  email: '',
  password: '',
  businessName: '',
  address: '',
  city: '',
  state: '',
  postalCode: '',
  latitude: '',
  longitude: '',
};

export function RegisterPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState<FormState>(initialForm);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const updateField = (key: keyof FormState, value: string) => {
    setForm((prev) => ({ ...prev, [key]: value }));
  };

  const validate = (): Record<string, string> => {
    const errors: Record<string, string> = {};
    if (!form.name.trim()) errors.name = 'Full name is required.';
    if (!form.email.trim()) errors.email = 'Email is required.';
    if (form.password.length < 8) errors.password = 'Password must be at least 8 characters.';
    if (!form.businessName.trim()) errors.businessName = 'Business name is required.';
    if (!form.address.trim()) errors.address = 'Address is required.';
    if (!form.city.trim()) errors.city = 'City is required.';
    if (!form.state.trim()) errors.state = 'State is required.';
    if (!form.postalCode.trim()) errors.postalCode = 'Postal code is required.';

    const hasLat = form.latitude.trim().length > 0;
    const hasLon = form.longitude.trim().length > 0;
    if (hasLat !== hasLon) {
      errors.latitude = 'Enter both latitude and longitude, or leave both blank.';
      errors.longitude = 'Enter both latitude and longitude, or leave both blank.';
    }
    return errors;
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const errors = validate();
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setFormError('Please review the highlighted fields and try again.');
      return;
    }

    setSubmitting(true);
    setFieldErrors({});
    setFormError(null);
    try {
      await registerAccount({
        name: form.name.trim(),
        email: form.email.trim(),
        password: form.password,
        businessName: form.businessName.trim(),
        address: form.address.trim(),
        city: form.city.trim(),
        state: form.state.trim(),
        postalCode: form.postalCode.trim(),
        latitude: form.latitude.trim() || null,
        longitude: form.longitude.trim() || null,
      });
      navigate('/login', {
        replace: true,
        state: { registered: true, email: form.email.trim() },
      });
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
          Register your business
        </h1>
        <p className="mt-1.5 text-sm text-secondary">
          Create your account and company profile to start trading industrial materials.
        </p>
      </div>

      {formError && (
        <div className="mb-4">
          <InlineAlert tone="error" title="Could not complete registration">
            {formError}
          </InlineAlert>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="space-y-6">
        <fieldset className="space-y-4">
          <legend className="text-sm font-semibold text-ink">Your account</legend>
          <FormField id="reg-name" label="Full name" required error={fieldErrors.name}>
            <input
              id="reg-name"
              type="text"
              autoComplete="name"
              value={form.name}
              onChange={(e) => updateField('name', e.target.value)}
              aria-invalid={Boolean(fieldErrors.name)}
              className={fieldInputClass}
            />
          </FormField>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField id="reg-email" label="Work email" required error={fieldErrors.email}>
              <input
                id="reg-email"
                type="email"
                autoComplete="email"
                value={form.email}
                onChange={(e) => updateField('email', e.target.value)}
                aria-invalid={Boolean(fieldErrors.email)}
                placeholder="name@company.com"
                className={fieldInputClass}
              />
            </FormField>
            <FormField
              id="reg-password"
              label="Password"
              required
              hint="Minimum 8 characters"
              error={fieldErrors.password}
            >
              <input
                id="reg-password"
                type="password"
                autoComplete="new-password"
                value={form.password}
                onChange={(e) => updateField('password', e.target.value)}
                aria-invalid={Boolean(fieldErrors.password)}
                className={fieldInputClass}
              />
            </FormField>
          </div>
        </fieldset>

        <fieldset className="space-y-4 border-t border-border-subtle pt-5">
          <legend className="text-sm font-semibold text-ink">Business details</legend>
          <FormField
            id="reg-business-name"
            label="Business name"
            required
            error={fieldErrors.businessName}
          >
            <input
              id="reg-business-name"
              type="text"
              autoComplete="organization"
              value={form.businessName}
              onChange={(e) => updateField('businessName', e.target.value)}
              aria-invalid={Boolean(fieldErrors.businessName)}
              className={fieldInputClass}
            />
          </FormField>

          <FormField id="reg-address" label="Address" required error={fieldErrors.address}>
            <input
              id="reg-address"
              type="text"
              autoComplete="street-address"
              value={form.address}
              onChange={(e) => updateField('address', e.target.value)}
              aria-invalid={Boolean(fieldErrors.address)}
              className={fieldInputClass}
            />
          </FormField>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <FormField id="reg-city" label="City" required error={fieldErrors.city}>
              <input
                id="reg-city"
                type="text"
                value={form.city}
                onChange={(e) => updateField('city', e.target.value)}
                aria-invalid={Boolean(fieldErrors.city)}
                className={fieldInputClass}
              />
            </FormField>
            <FormField id="reg-state" label="State" required error={fieldErrors.state}>
              <input
                id="reg-state"
                type="text"
                value={form.state}
                onChange={(e) => updateField('state', e.target.value)}
                aria-invalid={Boolean(fieldErrors.state)}
                className={fieldInputClass}
              />
            </FormField>
            <FormField
              id="reg-postal"
              label="Postal code"
              required
              error={fieldErrors.postalCode}
            >
              <input
                id="reg-postal"
                type="text"
                value={form.postalCode}
                onChange={(e) => updateField('postalCode', e.target.value)}
                aria-invalid={Boolean(fieldErrors.postalCode)}
                className={fieldInputClass}
              />
            </FormField>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField
              id="reg-latitude"
              label="Latitude"
              hint="Optional, e.g. 18.520430"
              error={fieldErrors.latitude}
            >
              <input
                id="reg-latitude"
                type="text"
                inputMode="decimal"
                value={form.latitude}
                onChange={(e) => updateField('latitude', e.target.value)}
                aria-invalid={Boolean(fieldErrors.latitude)}
                className={fieldInputClass}
              />
            </FormField>
            <FormField
              id="reg-longitude"
              label="Longitude"
              hint="Optional, e.g. 73.856743"
              error={fieldErrors.longitude}
            >
              <input
                id="reg-longitude"
                type="text"
                inputMode="decimal"
                value={form.longitude}
                onChange={(e) => updateField('longitude', e.target.value)}
                aria-invalid={Boolean(fieldErrors.longitude)}
                className={fieldInputClass}
              />
            </FormField>
          </div>
        </fieldset>

        <Button type="submit" isLoading={submitting} className="w-full">
          Create account
        </Button>

        <p className="text-center text-sm text-secondary">
          Already have an account?{' '}
          <Link to="/login" className="font-medium text-forest hover:underline">
            Sign in
          </Link>
        </p>
      </form>
    </Card>
  );
}

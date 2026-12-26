import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Loader2 } from 'lucide-react';
import { Button, Card, FormField, InlineAlert, PageHeader, fieldInputClass } from '../components';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage, extractFieldErrors } from '../services/api';
import { fetchBusiness, updateBusiness } from '../services/businessService';
import { updateCurrentUser } from '../services/userService';
import type { BusinessResponse } from '../types/auth';

export function ProfilePage() {
  const { user, setUser } = useAuth();

  // User profile form state
  const [userName, setUserName] = useState(user?.name ?? '');
  const [userSaving, setUserSaving] = useState(false);
  const [userError, setUserError] = useState<string | null>(null);
  const [userFieldErrors, setUserFieldErrors] = useState<Record<string, string>>({});
  const [userSuccess, setUserSuccess] = useState<string | null>(null);

  // Business profile form state
  const [business, setBusiness] = useState<BusinessResponse | null>(null);
  const [businessLoading, setBusinessLoading] = useState(true);
  const [businessLoadError, setBusinessLoadError] = useState<string | null>(null);
  const [businessForm, setBusinessForm] = useState({
    name: '',
    address: '',
    city: '',
    state: '',
    postalCode: '',
    latitude: '',
    longitude: '',
  });
  const [businessSaving, setBusinessSaving] = useState(false);
  const [businessError, setBusinessError] = useState<string | null>(null);
  const [businessFieldErrors, setBusinessFieldErrors] = useState<Record<string, string>>({});
  const [businessSuccess, setBusinessSuccess] = useState<string | null>(null);

  useEffect(() => {
    if (user) {
      setUserName(user.name);
    }
  }, [user]);

  const loadBusiness = useCallback(async () => {
    if (!user?.businessId) return;
    setBusinessLoading(true);
    setBusinessLoadError(null);
    try {
      const data = await fetchBusiness(user.businessId);
      setBusiness(data);
      setBusinessForm({
        name: data.name,
        address: data.address,
        city: data.city,
        state: data.state,
        postalCode: data.postalCode,
        latitude: data.latitude ?? '',
        longitude: data.longitude ?? '',
      });
    } catch (err) {
      setBusinessLoadError(extractErrorMessage(err));
    } finally {
      setBusinessLoading(false);
    }
  }, [user?.businessId]);

  useEffect(() => {
    void loadBusiness();
  }, [loadBusiness]);

  const handleSaveUser = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setUserSuccess(null);
    setUserError(null);
    setUserFieldErrors({});
    if (!userName.trim()) {
      setUserFieldErrors({ name: 'Full name is required.' });
      setUserError('Please review the highlighted field.');
      return;
    }
    setUserSaving(true);
    try {
      const updated = await updateCurrentUser({ name: userName.trim() });
      setUser(updated);
      setUserSuccess('Your profile has been updated.');
    } catch (err) {
      setUserFieldErrors(extractFieldErrors(err));
      setUserError(extractErrorMessage(err));
    } finally {
      setUserSaving(false);
    }
  };

  const handleSaveBusiness = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!user?.businessId) return;
    setBusinessSuccess(null);
    setBusinessError(null);
    setBusinessFieldErrors({});

    const errors: Record<string, string> = {};
    if (!businessForm.name.trim()) errors.name = 'Business name is required.';
    if (!businessForm.address.trim()) errors.address = 'Address is required.';
    if (!businessForm.city.trim()) errors.city = 'City is required.';
    if (!businessForm.state.trim()) errors.state = 'State is required.';
    if (!businessForm.postalCode.trim()) errors.postalCode = 'Postal code is required.';

    const hasLat = businessForm.latitude.trim().length > 0;
    const hasLon = businessForm.longitude.trim().length > 0;
    if (hasLat !== hasLon) {
      errors.latitude = 'Enter both latitude and longitude, or leave both blank.';
      errors.longitude = 'Enter both latitude and longitude, or leave both blank.';
    }

    if (Object.keys(errors).length > 0) {
      setBusinessFieldErrors(errors);
      setBusinessError('Please review the highlighted fields.');
      return;
    }

    setBusinessSaving(true);
    try {
      const updated = await updateBusiness(user.businessId, {
        name: businessForm.name.trim(),
        address: businessForm.address.trim(),
        city: businessForm.city.trim(),
        state: businessForm.state.trim(),
        postalCode: businessForm.postalCode.trim(),
        latitude: businessForm.latitude.trim() || null,
        longitude: businessForm.longitude.trim() || null,
      });
      setBusiness(updated);
      setUser({ ...user, businessName: updated.name });
      setBusinessSuccess('Business details have been updated.');
    } catch (err) {
      setBusinessFieldErrors(extractFieldErrors(err));
      setBusinessError(extractErrorMessage(err));
    } finally {
      setBusinessSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Profile"
        description="Manage your account details and company profile."
      />

      {/* User profile card */}
      <Card>
        <h2 className="text-lg font-semibold text-ink">Your account</h2>
        <p className="mt-1 text-sm text-secondary">Update the name shown on your activity.</p>

        <div className="mt-4 space-y-4">
          {userSuccess && <InlineAlert tone="success">{userSuccess}</InlineAlert>}
          {userError && <InlineAlert tone="error">{userError}</InlineAlert>}

          <form onSubmit={handleSaveUser} noValidate className="space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <FormField id="profile-name" label="Full name" required error={userFieldErrors.name}>
                <input
                  id="profile-name"
                  type="text"
                  value={userName}
                  onChange={(e) => setUserName(e.target.value)}
                  aria-invalid={Boolean(userFieldErrors.name)}
                  className={fieldInputClass}
                />
              </FormField>

              <FormField id="profile-email" label="Work email" hint="Email cannot be changed here.">
                <input
                  id="profile-email"
                  type="email"
                  value={user?.email ?? ''}
                  disabled
                  className={fieldInputClass}
                />
              </FormField>
            </div>

            <div className="flex justify-end">
              <Button type="submit" isLoading={userSaving}>
                Save account
              </Button>
            </div>
          </form>
        </div>
      </Card>

      {/* Business profile card */}
      <Card>
        <h2 className="text-lg font-semibold text-ink">Business profile</h2>
        <p className="mt-1 text-sm text-secondary">
          Keep your company address and optional coordinates accurate for buyers and suppliers.
        </p>

        <div className="mt-4 space-y-4">
          {businessLoading && (
            <div role="status" className="flex items-center gap-2 py-4 text-sm text-secondary">
              <Loader2 className="h-4 w-4 animate-spin text-forest" aria-hidden="true" />
              <span>Loading business details…</span>
            </div>
          )}

          {!businessLoading && businessLoadError && (
            <InlineAlert
              tone="error"
              title="Could not load business profile"
              action={
                <Button variant="secondary" onClick={() => void loadBusiness()}>
                  Retry
                </Button>
              }
            >
              {businessLoadError}
            </InlineAlert>
          )}

          {!businessLoading && business && (
            <>
              {businessSuccess && <InlineAlert tone="success">{businessSuccess}</InlineAlert>}
              {businessError && <InlineAlert tone="error">{businessError}</InlineAlert>}

              <form onSubmit={handleSaveBusiness} noValidate className="space-y-4">
                <FormField
                  id="biz-name"
                  label="Business name"
                  required
                  error={businessFieldErrors.name}
                >
                  <input
                    id="biz-name"
                    type="text"
                    value={businessForm.name}
                    onChange={(e) =>
                      setBusinessForm((prev) => ({ ...prev, name: e.target.value }))
                    }
                    aria-invalid={Boolean(businessFieldErrors.name)}
                    className={fieldInputClass}
                  />
                </FormField>

                <FormField
                  id="biz-address"
                  label="Address"
                  required
                  error={businessFieldErrors.address}
                >
                  <input
                    id="biz-address"
                    type="text"
                    value={businessForm.address}
                    onChange={(e) =>
                      setBusinessForm((prev) => ({ ...prev, address: e.target.value }))
                    }
                    aria-invalid={Boolean(businessFieldErrors.address)}
                    className={fieldInputClass}
                  />
                </FormField>

                <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                  <FormField
                    id="biz-city"
                    label="City"
                    required
                    error={businessFieldErrors.city}
                  >
                    <input
                      id="biz-city"
                      type="text"
                      value={businessForm.city}
                      onChange={(e) =>
                        setBusinessForm((prev) => ({ ...prev, city: e.target.value }))
                      }
                      aria-invalid={Boolean(businessFieldErrors.city)}
                      className={fieldInputClass}
                    />
                  </FormField>
                  <FormField
                    id="biz-state"
                    label="State"
                    required
                    error={businessFieldErrors.state}
                  >
                    <input
                      id="biz-state"
                      type="text"
                      value={businessForm.state}
                      onChange={(e) =>
                        setBusinessForm((prev) => ({ ...prev, state: e.target.value }))
                      }
                      aria-invalid={Boolean(businessFieldErrors.state)}
                      className={fieldInputClass}
                    />
                  </FormField>
                  <FormField
                    id="biz-postal"
                    label="Postal code"
                    required
                    error={businessFieldErrors.postalCode}
                  >
                    <input
                      id="biz-postal"
                      type="text"
                      value={businessForm.postalCode}
                      onChange={(e) =>
                        setBusinessForm((prev) => ({ ...prev, postalCode: e.target.value }))
                      }
                      aria-invalid={Boolean(businessFieldErrors.postalCode)}
                      className={fieldInputClass}
                    />
                  </FormField>
                </div>

                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <FormField
                    id="biz-lat"
                    label="Latitude"
                    hint="Optional, e.g. 18.520430"
                    error={businessFieldErrors.latitude}
                  >
                    <input
                      id="biz-lat"
                      type="text"
                      inputMode="decimal"
                      value={businessForm.latitude}
                      onChange={(e) =>
                        setBusinessForm((prev) => ({ ...prev, latitude: e.target.value }))
                      }
                      aria-invalid={Boolean(businessFieldErrors.latitude)}
                      className={fieldInputClass}
                    />
                  </FormField>
                  <FormField
                    id="biz-lon"
                    label="Longitude"
                    hint="Optional, e.g. 73.856743"
                    error={businessFieldErrors.longitude}
                  >
                    <input
                      id="biz-lon"
                      type="text"
                      inputMode="decimal"
                      value={businessForm.longitude}
                      onChange={(e) =>
                        setBusinessForm((prev) => ({ ...prev, longitude: e.target.value }))
                      }
                      aria-invalid={Boolean(businessFieldErrors.longitude)}
                      className={fieldInputClass}
                    />
                  </FormField>
                </div>

                <div className="flex justify-end">
                  <Button type="submit" isLoading={businessSaving}>
                    Save business
                  </Button>
                </div>
              </form>
            </>
          )}
        </div>
      </Card>
    </div>
  );
}

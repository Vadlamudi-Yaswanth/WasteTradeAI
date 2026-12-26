import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Building2, Loader2, MapPin } from 'lucide-react';
import { Button, Card, InlineAlert, PageHeader } from '../components';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/api';
import { fetchBusiness } from '../services/businessService';
import type { BusinessResponse } from '../types/auth';

export function BusinessDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();

  const [business, setBusiness] = useState<BusinessResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadBusiness = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    setError(null);
    try {
      const data = await fetchBusiness(id);
      setBusiness(data);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    void loadBusiness();
  }, [loadBusiness]);

  const isOwnBusiness = Boolean(business && user?.businessId === business.id);

  return (
    <div className="space-y-6">
      <PageHeader
        title={business?.name ?? 'Business profile'}
        description={business ? `${business.city}, ${business.state}` : undefined}
        action={
          <div className="flex flex-wrap gap-2">
            <Link to="/marketplace">
              <Button variant="secondary" icon={<ArrowLeft className="h-4 w-4" />}>
                Back to Marketplace
              </Button>
            </Link>
            {isOwnBusiness && (
              <Link to="/profile">
                <Button>Edit profile</Button>
              </Link>
            )}
          </div>
        }
      />

      {loading && (
        <div role="status" className="flex items-center gap-2 py-12 text-sm text-secondary">
          <Loader2 className="h-5 w-5 animate-spin text-forest" aria-hidden="true" />
          <span>Loading business details…</span>
        </div>
      )}

      {!loading && error && (
        <InlineAlert
          tone="error"
          title="Could not load business profile"
          action={
            <Button variant="secondary" onClick={() => void loadBusiness()}>
              Retry
            </Button>
          }
        >
          {error}
        </InlineAlert>
      )}

      {!loading && business && (
        <Card className="max-w-2xl space-y-5">
          <div className="flex items-center gap-2.5">
            <div className="flex h-10 w-10 items-center justify-center rounded-[10px] bg-mint text-forest">
              <Building2 className="h-5 w-5" aria-hidden="true" />
            </div>
            <div>
              <h2 className="text-lg font-semibold text-ink">{business.name}</h2>
              <p className="text-sm text-secondary">Registered business</p>
            </div>
          </div>

          <dl className="grid grid-cols-1 gap-4 border-t border-border-subtle pt-4 text-sm sm:grid-cols-2">
            <div className="sm:col-span-2">
              <dt className="flex items-center gap-1.5 font-medium text-secondary">
                <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Address</span>
              </dt>
              <dd className="mt-1 text-ink">{business.address}</dd>
            </div>

            <div>
              <dt className="font-medium text-secondary">City</dt>
              <dd className="mt-1 text-ink">{business.city}</dd>
            </div>

            <div>
              <dt className="font-medium text-secondary">State</dt>
              <dd className="mt-1 text-ink">{business.state}</dd>
            </div>

            <div>
              <dt className="font-medium text-secondary">Postal code</dt>
              <dd className="mt-1 text-ink">{business.postalCode}</dd>
            </div>

            {business.latitude && business.longitude && (
              <div>
                <dt className="font-medium text-secondary">Coordinates</dt>
                <dd className="mt-1 text-ink">
                  {business.latitude}, {business.longitude}
                </dd>
              </div>
            )}
          </dl>
        </Card>
      )}
    </div>
  );
}

import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { ArrowLeft, Building2, Loader2, MapPin, Pencil } from 'lucide-react';
import {
  Button,
  Card,
  InlineAlert,
  PageHeader,
  StatusBadge,
  type BadgeTone,
} from '../components';
import { ListingImage } from '../components/ListingImage';
import { OfferTermsForm } from '../components/OfferTermsForm';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage, extractFieldErrors } from '../services/api';
import { fetchListing } from '../services/listingService';
import { createOffer } from '../services/offerService';
import type { ListingStatus } from '../types/api';
import type { ListingResponse } from '../types/trade';
import { formatDateTime, formatInr, formatQuantity } from '../utils/format';

const statusTone: Record<ListingStatus, BadgeTone> = {
  DRAFT: 'neutral',
  ACTIVE: 'success',
  PAUSED: 'warning',
  CLOSED: 'neutral',
  REMOVED: 'error',
};

export function ListingDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [searchParams] = useSearchParams();
  const requirementId = searchParams.get('requirementId');
  const { user } = useAuth();
  const navigate = useNavigate();

  const [listing, setListing] = useState<ListingResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [showOfferForm, setShowOfferForm] = useState(searchParams.get('offer') === '1');
  const [offerSubmitting, setOfferSubmitting] = useState(false);
  const [offerError, setOfferError] = useState<string | null>(null);
  const [offerFieldErrors, setOfferFieldErrors] = useState<Record<string, string>>({});

  const loadListing = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    setError(null);
    try {
      const data = await fetchListing(id);
      setListing(data);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    void loadListing();
  }, [loadListing]);

  const isOwner = Boolean(listing && user?.businessId === listing.businessId);
  const canMakeOffer = Boolean(listing && !isOwner && listing.status === 'ACTIVE');
  const backPath = isOwner ? '/listings' : '/marketplace';
  const backLabel = isOwner ? 'Back to My Listings' : 'Back to Marketplace';

  const handleOfferSubmit = async (values: { quantity: string; pricePerUnit: string }) => {
    if (!listing) return;
    setOfferSubmitting(true);
    setOfferError(null);
    setOfferFieldErrors({});
    try {
      const created = await createOffer({
        listingId: listing.id,
        requirementId: requirementId || null,
        quantity: values.quantity,
        pricePerUnit: values.pricePerUnit,
      });
      navigate(`/offers/${created.id}`);
    } catch (err) {
      setOfferFieldErrors(extractFieldErrors(err));
      setOfferError(extractErrorMessage(err));
    } finally {
      setOfferSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title={listing?.material ?? 'Listing details'}
        description={
          listing ? `${listing.category} · Grade ${listing.quality}` : undefined
        }
        action={
          <div className="flex flex-wrap gap-2">
            <Link to={backPath}>
              <Button variant="secondary" icon={<ArrowLeft className="h-4 w-4" />}>
                {backLabel}
              </Button>
            </Link>
            {isOwner &&
              listing &&
              listing.status !== 'CLOSED' &&
              listing.status !== 'REMOVED' && (
                <Link to={`/listings/${listing.id}/edit`}>
                  <Button icon={<Pencil className="h-4 w-4" />}>Edit listing</Button>
                </Link>
              )}
          </div>
        }
      />

      {loading && (
        <div role="status" className="flex items-center gap-2 py-12 text-sm text-secondary">
          <Loader2 className="h-5 w-5 animate-spin text-forest" aria-hidden="true" />
          <span>Loading listing details…</span>
        </div>
      )}

      {!loading && error && (
        <InlineAlert
          tone="error"
          title="Could not load listing"
          action={
            <Button variant="secondary" onClick={() => void loadListing()}>
              Retry
            </Button>
          }
        >
          {error}
        </InlineAlert>
      )}

      {!loading && listing && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          <div className="space-y-6 lg:col-span-2">
            <Card padded={false} className="overflow-hidden">
              <ListingImage
                listingId={listing.id}
                hasImage={listing.hasImage}
                alt={listing.material}
                version={listing.updatedAt}
              />
            </Card>

            <Card className="space-y-3">
              <h2 className="text-lg font-semibold text-ink">Description</h2>
              <p className="whitespace-pre-line text-sm leading-relaxed text-ink">
                {listing.description}
              </p>
            </Card>
          </div>

          <div className="space-y-6">
            <Card className="space-y-4">
              <div className="flex items-center justify-between gap-2">
                <span className="text-sm font-medium text-secondary">Status</span>
                <StatusBadge label={listing.status} tone={statusTone[listing.status]} />
              </div>

              <div className="border-t border-border-subtle pt-4">
                <p className="text-xs font-medium uppercase tracking-wide text-secondary">
                  Price per unit
                </p>
                <p className="mt-1 text-2xl font-semibold text-forest">
                  {formatInr(listing.pricePerUnit)}{' '}
                  <span className="text-sm font-normal text-secondary">
                    / {listing.unit}
                  </span>
                </p>
              </div>

              <dl className="space-y-2.5 border-t border-border-subtle pt-4 text-sm">
                <div className="flex items-center justify-between gap-2">
                  <dt className="text-secondary">Available quantity</dt>
                  <dd className="font-medium text-ink">
                    {formatQuantity(listing.availableQuantity, listing.unit)}
                  </dd>
                </div>
                {isOwner && (
                  <>
                    <div className="flex items-center justify-between gap-2">
                      <dt className="text-secondary">Reserved quantity</dt>
                      <dd className="font-medium text-ink">
                        {formatQuantity(listing.reservedQuantity, listing.unit)}
                      </dd>
                    </div>
                    <div className="flex items-center justify-between gap-2">
                      <dt className="text-secondary">Remaining stock</dt>
                      <dd className="font-medium text-ink">
                        {formatQuantity(listing.remainingQuantity, listing.unit)}
                      </dd>
                    </div>
                  </>
                )}
                <div className="flex items-center justify-between gap-2">
                  <dt className="text-secondary">Quality grade</dt>
                  <dd className="font-medium text-ink">Grade {listing.quality}</dd>
                </div>
                <div className="flex items-start justify-between gap-2">
                  <dt className="flex items-center gap-1 text-secondary">
                    <MapPin className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                    <span>Location</span>
                  </dt>
                  <dd className="text-right font-medium text-ink">{listing.location}</dd>
                </div>
                <div className="flex items-center justify-between gap-2">
                  <dt className="text-secondary">Last updated</dt>
                  <dd className="text-ink">{formatDateTime(listing.updatedAt)}</dd>
                </div>
              </dl>
            </Card>

            <Card className="space-y-3">
              <div className="flex items-center gap-2 text-ink">
                <Building2 className="h-4 w-4 text-forest" aria-hidden="true" />
                <h2 className="text-base font-semibold">Supplier</h2>
              </div>
              <p className="text-sm font-medium text-ink">{listing.businessName}</p>
              <Link to={`/businesses/${listing.businessId}`} className="block">
                <Button variant="secondary" className="w-full">
                  View supplier
                </Button>
              </Link>
              {canMakeOffer && !showOfferForm && (
                <Button className="w-full" onClick={() => setShowOfferForm(true)}>
                  Express interest
                </Button>
              )}
            </Card>

            {canMakeOffer && showOfferForm && (
              <Card className="space-y-3">
                <h2 className="text-base font-semibold text-ink">Make an offer</h2>
                <p className="text-xs text-secondary">
                  Propose your quantity and unit price in INR.
                </p>
                <OfferTermsForm
                  unit={listing.unit}
                  initialPrice={listing.pricePerUnit}
                  submitLabel="Send offer"
                  isLoading={offerSubmitting}
                  error={offerError}
                  fieldErrors={offerFieldErrors}
                  onSubmit={handleOfferSubmit}
                  onCancel={() => {
                    setShowOfferForm(false);
                    setOfferError(null);
                    setOfferFieldErrors({});
                  }}
                />
              </Card>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

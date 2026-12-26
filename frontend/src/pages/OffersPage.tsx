import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Loader2 } from 'lucide-react';
import {
  Button,
  Card,
  InlineAlert,
  PageHeader,
  Pagination,
  StatusBadge,
  type BadgeTone,
} from '../components';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/api';
import { fetchOffers } from '../services/offerService';
import type { OfferStatus, PageResponse } from '../types/api';
import type { OfferDirection, OfferResponse } from '../types/negotiation';
import { formatDateTime, formatInr, formatQuantity } from '../utils/format';

const statusTone: Record<OfferStatus, BadgeTone> = {
  PENDING: 'warning',
  SUPERSEDED: 'neutral',
  ACCEPTED: 'success',
  REJECTED: 'error',
  WITHDRAWN: 'neutral',
};

const tabs: { value: OfferDirection; label: string }[] = [
  { value: 'all', label: 'All' },
  { value: 'received', label: 'Received' },
  { value: 'sent', label: 'Sent' },
];

export function OffersPage() {
  const { user } = useAuth();
  const [direction, setDirection] = useState<OfferDirection>('all');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<OfferResponse> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadOffers = useCallback(
    async (dir: OfferDirection, targetPage: number, signal?: AbortSignal) => {
      setLoading(true);
      setError(null);
      try {
        const response = await fetchOffers(dir, targetPage, 12, signal);
        setData(response);
      } catch (err) {
        if (signal?.aborted) return;
        setError(extractErrorMessage(err));
      } finally {
        if (!signal?.aborted) {
          setLoading(false);
        }
      }
    },
    []
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadOffers(direction, page, controller.signal);
    return () => controller.abort();
  }, [direction, page, loadOffers]);

  const handleTabChange = (next: OfferDirection) => {
    setDirection(next);
    setPage(0);
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Offers"
        description="Review sent and received proposals and continue active negotiations."
      />

      <div
        role="tablist"
        aria-label="Filter offers"
        className="flex flex-wrap gap-2"
      >
        {tabs.map((tab) => {
          const selected = direction === tab.value;
          return (
            <button
              key={tab.value}
              type="button"
              role="tab"
              aria-selected={selected}
              onClick={() => handleTabChange(tab.value)}
              className={`inline-flex min-h-[40px] items-center rounded-full border px-4 py-1.5 text-sm font-medium transition-colors cursor-pointer ${
                selected
                  ? 'border-emerald/30 bg-mint text-forest'
                  : 'border-border-subtle bg-white text-secondary hover:bg-canvas hover:text-ink'
              }`}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      {error && (
        <InlineAlert
          tone="error"
          title="Could not load offers"
          action={
            <Button variant="secondary" onClick={() => void loadOffers(direction, page)}>
              Retry
            </Button>
          }
        >
          {error}
        </InlineAlert>
      )}

      {loading && (
        <div role="status" className="flex items-center gap-2 py-12 text-sm text-secondary">
          <Loader2 className="h-5 w-5 animate-spin text-forest" aria-hidden="true" />
          <span>Loading offers…</span>
        </div>
      )}

      {!loading && !error && data && data.items.length === 0 && (
        <Card className="flex flex-col items-start gap-3 py-10">
          <h2 className="text-lg font-semibold text-ink">No offers yet</h2>
          <p className="text-sm text-secondary">
            Browse the marketplace to express interest in an active listing.
          </p>
          <Link to="/marketplace">
            <Button variant="secondary">Browse marketplace</Button>
          </Link>
        </Card>
      )}

      {!loading && data && data.items.length > 0 && (
        <div className="space-y-4">
          {data.items.map((offer) => {
            const isSentByMe = user?.businessId === offer.createdByBusinessId;
            const counterpartyName =
              user?.businessId === offer.buyerBusinessId
                ? offer.supplierBusinessName
                : offer.buyerBusinessName;

            return (
              <Card key={offer.id} className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <div className="min-w-0 space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-base font-semibold text-ink">{offer.listingMaterial}</h2>
                    <StatusBadge label={offer.status} tone={statusTone[offer.status]} />
                    <StatusBadge label={isSentByMe ? 'Sent' : 'Received'} tone="mint" />
                  </div>
                  <p className="text-sm text-secondary">
                    With <strong className="font-medium text-ink">{counterpartyName}</strong> ·{' '}
                    {formatDateTime(offer.createdAt)}
                  </p>
                  <p className="text-sm text-ink">
                    <span className="font-medium">
                      {formatQuantity(offer.quantity, offer.listingUnit)}
                    </span>{' '}
                    at{' '}
                    <span className="font-semibold text-forest">
                      {formatInr(offer.pricePerUnit)} / {offer.listingUnit}
                    </span>{' '}
                    <span className="text-secondary">
                      (Total {formatInr(offer.totalValue)})
                    </span>
                  </p>
                </div>

                <div className="flex shrink-0 flex-wrap gap-2">
                  {offer.dealId && (
                    <Link to={`/deals/${offer.dealId}`}>
                      <Button variant="secondary">View deal</Button>
                    </Link>
                  )}
                  <Link to={`/offers/${offer.id}`}>
                    <Button>{offer.status === 'PENDING' && !isSentByMe ? 'Respond' : 'View history'}</Button>
                  </Link>
                </div>
              </Card>
            );
          })}

          <Pagination
            page={data.page}
            size={data.size}
            totalElements={data.totalElements}
            onPageChange={setPage}
          />
        </div>
      )}
    </div>
  );
}

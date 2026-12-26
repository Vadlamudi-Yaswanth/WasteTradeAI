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
import { fetchDeals } from '../services/dealService';
import type { DealStatus, PageResponse } from '../types/api';
import type { DealResponse } from '../types/negotiation';
import { formatDateTime, formatInr, formatQuantity } from '../utils/format';

const statusTone: Record<DealStatus, BadgeTone> = {
  CONFIRMED: 'warning',
  COMPLETED: 'success',
  CANCELLED: 'neutral',
};

export function DealsPage() {
  const { user } = useAuth();
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<DealResponse> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadDeals = useCallback(async (targetPage: number, signal?: AbortSignal) => {
    setLoading(true);
    setError(null);
    try {
      const response = await fetchDeals(targetPage, 12, signal);
      setData(response);
    } catch (err) {
      if (signal?.aborted) return;
      setError(extractErrorMessage(err));
    } finally {
      if (!signal?.aborted) {
        setLoading(false);
      }
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    void loadDeals(page, controller.signal);
    return () => controller.abort();
  }, [page, loadDeals]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Deals"
        description="Track confirmed, completed, and cancelled agreements."
      />

      {error && (
        <InlineAlert
          tone="error"
          title="Could not load deals"
          action={
            <Button variant="secondary" onClick={() => void loadDeals(page)}>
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
          <span>Loading deals…</span>
        </div>
      )}

      {!loading && !error && data && data.items.length === 0 && (
        <Card className="flex flex-col items-start gap-3 py-10">
          <h2 className="text-lg font-semibold text-ink">No deals yet</h2>
          <p className="text-sm text-secondary">
            Accepted offers automatically become confirmed deals here.
          </p>
          <Link to="/offers">
            <Button variant="secondary">View offers</Button>
          </Link>
        </Card>
      )}

      {!loading && data && data.items.length > 0 && (
        <div className="space-y-4">
          {data.items.map((deal) => {
            const roleLabel =
              user?.businessId === deal.buyerBusinessId ? 'Buyer' : 'Supplier';
            const counterpartyName =
              user?.businessId === deal.buyerBusinessId
                ? deal.supplierBusinessName
                : deal.buyerBusinessName;

            return (
              <Card
                key={deal.id}
                className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between"
              >
                <div className="min-w-0 space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-base font-semibold text-ink">{deal.listingMaterial}</h2>
                    <StatusBadge label={deal.status} tone={statusTone[deal.status]} />
                    <StatusBadge label={roleLabel} tone="mint" />
                  </div>
                  <p className="text-sm text-secondary">
                    With <strong className="font-medium text-ink">{counterpartyName}</strong> ·
                    Confirmed {formatDateTime(deal.createdAt)}
                  </p>
                  <p className="text-sm text-ink">
                    <span className="font-medium">
                      {formatQuantity(deal.quantity, deal.listingUnit)}
                    </span>{' '}
                    at{' '}
                    <span className="font-semibold text-forest">
                      {formatInr(deal.pricePerUnit)} / {deal.listingUnit}
                    </span>{' '}
                    <span className="text-secondary">
                      (Total {formatInr(deal.totalValue)})
                    </span>
                  </p>
                </div>

                <Link to={`/deals/${deal.id}`} className="shrink-0">
                  <Button variant={deal.status === 'CONFIRMED' ? 'primary' : 'secondary'}>
                    View deal
                  </Button>
                </Link>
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

import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Loader2 } from 'lucide-react';
import {
  Button,
  Card,
  ConfirmDialog,
  InlineAlert,
  PageHeader,
  StatusBadge,
  type BadgeTone,
} from '../components';
import { extractErrorMessage } from '../services/api';
import { cancelDeal, completeDeal, fetchDeal } from '../services/dealService';
import type { DealStatus } from '../types/api';
import type { DealResponse } from '../types/negotiation';
import { formatDateTime, formatInr, formatQuantity } from '../utils/format';

const statusTone: Record<DealStatus, BadgeTone> = {
  CONFIRMED: 'warning',
  COMPLETED: 'success',
  CANCELLED: 'neutral',
};

type DealAction = 'complete' | 'cancel' | null;

export function DealDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [deal, setDeal] = useState<DealResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [pendingAction, setPendingAction] = useState<DealAction>(null);
  const [actionBusy, setActionBusy] = useState(false);

  const loadDeal = useCallback(async (dealId: string, signal?: AbortSignal) => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchDeal(dealId, signal);
      setDeal(data);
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
    if (!id) return;
    const controller = new AbortController();
    void loadDeal(id, controller.signal);
    return () => controller.abort();
  }, [id, loadDeal]);

  const executeAction = async () => {
    if (!deal || !pendingAction) return;
    setActionBusy(true);
    setError(null);
    setFeedback(null);
    try {
      const updated =
        pendingAction === 'complete'
          ? await completeDeal(deal.id)
          : await cancelDeal(deal.id);
      setDeal(updated);
      setPendingAction(null);
      setFeedback(
        pendingAction === 'complete'
          ? 'Deal marked as completed and stock updated.'
          : 'Deal cancelled and reserved stock released.'
      );
    } catch (err) {
      setError(extractErrorMessage(err));
      setPendingAction(null);
    } finally {
      setActionBusy(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title={deal?.listingMaterial ?? 'Deal details'}
        description={deal ? `${deal.buyerBusinessName} ↔ ${deal.supplierBusinessName}` : undefined}
        action={
          <div className="flex flex-wrap gap-2">
            <Link to="/deals">
              <Button variant="secondary" icon={<ArrowLeft className="h-4 w-4" />}>
                Back to Deals
              </Button>
            </Link>
            {deal && (
              <Link to={`/offers/${deal.offerId}`}>
                <Button variant="secondary">Negotiation history</Button>
              </Link>
            )}
          </div>
        }
      />

      {feedback && <InlineAlert tone="success">{feedback}</InlineAlert>}

      {loading && (
        <div role="status" className="flex items-center gap-2 py-12 text-sm text-secondary">
          <Loader2 className="h-5 w-5 animate-spin text-forest" aria-hidden="true" />
          <span>Loading deal details…</span>
        </div>
      )}

      {!loading && error && (
        <InlineAlert
          tone="error"
          title="Could not update deal"
          action={
            id ? (
              <Button variant="secondary" onClick={() => void loadDeal(id)}>
                Retry
              </Button>
            ) : undefined
          }
        >
          {error}
        </InlineAlert>
      )}

      {!loading && deal && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          <Card className="space-y-4 lg:col-span-2">
            <div className="flex items-center justify-between gap-2">
              <h2 className="text-lg font-semibold text-ink">Agreed terms</h2>
              <StatusBadge label={deal.status} tone={statusTone[deal.status]} />
            </div>

            <dl className="grid grid-cols-1 gap-4 border-t border-border-subtle pt-4 text-sm sm:grid-cols-2">
              <div>
                <dt className="text-secondary">Material</dt>
                <dd className="mt-1 font-medium text-ink">{deal.listingMaterial}</dd>
              </div>
              <div>
                <dt className="text-secondary">Category</dt>
                <dd className="mt-1 font-medium text-ink">{deal.listingCategory}</dd>
              </div>
              <div>
                <dt className="text-secondary">Agreed quantity</dt>
                <dd className="mt-1 font-medium text-ink">
                  {formatQuantity(deal.quantity, deal.listingUnit)}
                </dd>
              </div>
              <div>
                <dt className="text-secondary">Agreed unit price</dt>
                <dd className="mt-1 font-semibold text-forest">
                  {formatInr(deal.pricePerUnit)} / {deal.listingUnit}
                </dd>
              </div>
              <div>
                <dt className="text-secondary">Total value</dt>
                <dd className="mt-1 text-lg font-semibold text-forest">
                  {formatInr(deal.totalValue)}
                </dd>
              </div>
              <div>
                <dt className="text-secondary">Listing status</dt>
                <dd className="mt-1 font-medium text-ink">{deal.listingStatus}</dd>
              </div>
              <div>
                <dt className="text-secondary">Supplier</dt>
                <dd className="mt-1">
                  <Link
                    to={`/businesses/${deal.supplierBusinessId}`}
                    className="font-medium text-forest hover:underline"
                  >
                    {deal.supplierBusinessName}
                  </Link>
                </dd>
              </div>
              <div>
                <dt className="text-secondary">Buyer</dt>
                <dd className="mt-1">
                  <Link
                    to={`/businesses/${deal.buyerBusinessId}`}
                    className="font-medium text-forest hover:underline"
                  >
                    {deal.buyerBusinessName}
                  </Link>
                </dd>
              </div>
              <div>
                <dt className="text-secondary">Confirmed at</dt>
                <dd className="mt-1 text-ink">{formatDateTime(deal.createdAt)}</dd>
              </div>
              <div>
                <dt className="text-secondary">Last updated</dt>
                <dd className="mt-1 text-ink">{formatDateTime(deal.updatedAt)}</dd>
              </div>
            </dl>

            {deal.status === 'CONFIRMED' && (
              <div className="flex flex-wrap gap-2 border-t border-border-subtle pt-4">
                <Button onClick={() => setPendingAction('complete')}>Mark completed</Button>
                <Button variant="danger" onClick={() => setPendingAction('cancel')}>
                  Cancel deal
                </Button>
              </div>
            )}
          </Card>

          <Card className="space-y-4">
            <h2 className="text-base font-semibold text-ink">Listing stock summary</h2>
            <dl className="space-y-2.5 text-sm">
              <div className="flex items-center justify-between gap-2">
                <dt className="text-secondary">Available stock</dt>
                <dd className="font-semibold text-forest">
                  {formatQuantity(deal.availableQuantity, deal.listingUnit)}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-2">
                <dt className="text-secondary">Reserved (confirmed)</dt>
                <dd className="font-medium text-ink">
                  {formatQuantity(deal.reservedQuantity, deal.listingUnit)}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-2">
                <dt className="text-secondary">Remaining stock</dt>
                <dd className="font-medium text-ink">
                  {formatQuantity(deal.remainingQuantity, deal.listingUnit)}
                </dd>
              </div>
            </dl>
            <Link to={`/listings/${deal.listingId}`} className="block">
              <Button variant="secondary" className="w-full">
                View listing
              </Button>
            </Link>
          </Card>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(pendingAction)}
        title={pendingAction === 'complete' ? 'Complete deal' : 'Cancel deal'}
        description={
          pendingAction === 'complete' && deal
            ? `Confirm completion of ${formatQuantity(deal.quantity, deal.listingUnit)}? Remaining stock will be reduced permanently.`
            : 'Cancel this confirmed deal? Reserved stock will be released back to available quantity.'
        }
        confirmLabel={pendingAction === 'complete' ? 'Complete deal' : 'Cancel deal'}
        destructive={pendingAction === 'cancel'}
        isLoading={actionBusy}
        onConfirm={() => void executeAction()}
        onCancel={() => setPendingAction(null)}
      />
    </div>
  );
}

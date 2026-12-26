import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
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
import { OfferTermsForm } from '../components/OfferTermsForm';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage, extractFieldErrors } from '../services/api';
import {
  acceptOffer,
  counterOffer,
  fetchOfferHistory,
  rejectOffer,
  withdrawOffer,
} from '../services/offerService';
import type { OfferStatus } from '../types/api';
import type { OfferHistoryResponse } from '../types/negotiation';
import { formatDateTime, formatInr, formatQuantity } from '../utils/format';

const statusTone: Record<OfferStatus, BadgeTone> = {
  PENDING: 'warning',
  SUPERSEDED: 'neutral',
  ACCEPTED: 'success',
  REJECTED: 'error',
  WITHDRAWN: 'neutral',
};

type PendingAction = 'accept' | 'reject' | 'withdraw' | null;

export function OfferHistoryPage() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  const navigate = useNavigate();

  const [history, setHistory] = useState<OfferHistoryResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);

  const [showCounterForm, setShowCounterForm] = useState(false);
  const [counterSubmitting, setCounterSubmitting] = useState(false);
  const [counterError, setCounterError] = useState<string | null>(null);
  const [counterFieldErrors, setCounterFieldErrors] = useState<Record<string, string>>({});

  const [pendingAction, setPendingAction] = useState<PendingAction>(null);
  const [actionLoading, setActionLoading] = useState(false);

  const loadHistory = useCallback(async (offerId: string, signal?: AbortSignal) => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchOfferHistory(offerId, signal);
      setHistory(data);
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
    void loadHistory(id, controller.signal);
    return () => controller.abort();
  }, [id, loadHistory]);

  const latest = history?.revisions[history.revisions.length - 1] ?? null;
  const isProposer = Boolean(latest && user?.businessId === latest.createdByBusinessId);
  const canRespond = Boolean(latest && latest.status === 'PENDING' && !isProposer);
  const canWithdraw = Boolean(latest && latest.status === 'PENDING' && isProposer);

  const handleCounterSubmit = async (values: { quantity: string; pricePerUnit: string }) => {
    if (!latest) return;
    setCounterSubmitting(true);
    setCounterError(null);
    setCounterFieldErrors({});
    setFeedback(null);
    try {
      const created = await counterOffer(latest.id, values);
      setShowCounterForm(false);
      setFeedback('Counteroffer submitted.');
      navigate(`/offers/${created.id}`, { replace: true });
      await loadHistory(created.id);
    } catch (err) {
      setCounterFieldErrors(extractFieldErrors(err));
      setCounterError(extractErrorMessage(err));
    } finally {
      setCounterSubmitting(false);
    }
  };

  const executeAction = async () => {
    if (!latest || !pendingAction) return;
    setActionLoading(true);
    setError(null);
    setFeedback(null);
    try {
      if (pendingAction === 'accept') {
        const deal = await acceptOffer(latest.id);
        setPendingAction(null);
        navigate(`/deals/${deal.id}`, { replace: true });
        return;
      }
      if (pendingAction === 'reject') {
        await rejectOffer(latest.id);
        setFeedback('Offer rejected.');
      } else {
        await withdrawOffer(latest.id);
        setFeedback('Offer withdrawn.');
      }
      setPendingAction(null);
      await loadHistory(latest.id);
    } catch (err) {
      setError(extractErrorMessage(err));
      setPendingAction(null);
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title={history?.listingMaterial ?? 'Offer negotiation'}
        description={
          history
            ? `${history.buyerBusinessName} ↔ ${history.supplierBusinessName}`
            : undefined
        }
        action={
          <div className="flex flex-wrap gap-2">
            <Link to="/offers">
              <Button variant="secondary" icon={<ArrowLeft className="h-4 w-4" />}>
                Back to Offers
              </Button>
            </Link>
            {history && (
              <Link to={`/listings/${history.listingId}`}>
                <Button variant="secondary">View listing</Button>
              </Link>
            )}
          </div>
        }
      />

      {feedback && <InlineAlert tone="success">{feedback}</InlineAlert>}

      {loading && (
        <div role="status" className="flex items-center gap-2 py-12 text-sm text-secondary">
          <Loader2 className="h-5 w-5 animate-spin text-forest" aria-hidden="true" />
          <span>Loading negotiation history…</span>
        </div>
      )}

      {!loading && error && (
        <InlineAlert
          tone="error"
          title="Could not update offer"
          action={
            id ? (
              <Button variant="secondary" onClick={() => void loadHistory(id)}>
                Retry
              </Button>
            ) : undefined
          }
        >
          {error}
        </InlineAlert>
      )}

      {!loading && history && latest && (
        <div className="space-y-6">
          {/* Chronological revision list */}
          <Card className="space-y-4">
            <h2 className="text-lg font-semibold text-ink">Negotiation history</h2>
            <ol className="space-y-3">
              {history.revisions.map((rev, index) => {
                const isMine = user?.businessId === rev.createdByBusinessId;
                const isLatest = index === history.revisions.length - 1;
                return (
                  <li
                    key={rev.id}
                    className={`rounded-[10px] border p-4 ${
                      isLatest
                        ? 'border-emerald/40 bg-mint/30'
                        : 'border-border-subtle bg-canvas'
                    }`}
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="text-sm font-semibold text-ink">
                          Revision {index + 1} · {rev.createdByBusinessName}
                        </span>
                        <span className="text-xs text-secondary">
                          ({isMine ? 'You' : 'Counterparty'} — {rev.createdByName})
                        </span>
                      </div>
                      <StatusBadge label={rev.status} tone={statusTone[rev.status]} />
                    </div>

                    <div className="mt-2 flex flex-wrap items-baseline justify-between gap-2 text-sm">
                      <p className="text-ink">
                        <strong className="font-semibold">
                          {formatQuantity(rev.quantity, rev.listingUnit)}
                        </strong>{' '}
                        at{' '}
                        <strong className="font-semibold text-forest">
                          {formatInr(rev.pricePerUnit)} / {rev.listingUnit}
                        </strong>{' '}
                        <span className="text-secondary">
                          (Total {formatInr(rev.totalValue)})
                        </span>
                      </p>
                      <span className="text-xs text-secondary">
                        {formatDateTime(rev.createdAt)}
                      </span>
                    </div>

                    {rev.dealId && (
                      <div className="mt-3">
                        <Link to={`/deals/${rev.dealId}`}>
                          <Button variant="secondary">Open confirmed deal</Button>
                        </Link>
                      </div>
                    )}
                  </li>
                );
              })}
            </ol>
          </Card>

          {/* Actions for latest pending offer */}
          {(canRespond || canWithdraw) && (
            <Card className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-lg font-semibold text-ink">
                  {canRespond ? 'Respond to latest terms' : 'Manage your pending offer'}
                </h2>
                <StatusBadge label="PENDING" tone="warning" />
              </div>

              {canRespond && !showCounterForm && (
                <div className="flex flex-wrap gap-2">
                  <Button onClick={() => setPendingAction('accept')}>Accept offer</Button>
                  <Button variant="secondary" onClick={() => setShowCounterForm(true)}>
                    Counteroffer
                  </Button>
                  <Button variant="danger" onClick={() => setPendingAction('reject')}>
                    Reject
                  </Button>
                </div>
              )}

              {canRespond && showCounterForm && (
                <div className="border-t border-border-subtle pt-4">
                  <h3 className="mb-3 text-sm font-semibold text-ink">Propose counteroffer terms</h3>
                  <OfferTermsForm
                    unit={history.listingUnit}
                    initialQuantity={latest.quantity}
                    initialPrice={latest.pricePerUnit}
                    submitLabel="Send counteroffer"
                    isLoading={counterSubmitting}
                    error={counterError}
                    fieldErrors={counterFieldErrors}
                    onSubmit={handleCounterSubmit}
                    onCancel={() => {
                      setShowCounterForm(false);
                      setCounterError(null);
                      setCounterFieldErrors({});
                    }}
                  />
                </div>
              )}

              {canWithdraw && (
                <div className="flex flex-wrap gap-2">
                  <Button variant="secondary" onClick={() => setPendingAction('withdraw')}>
                    Withdraw offer
                  </Button>
                </div>
              )}
            </Card>
          )}
        </div>
      )}

      <ConfirmDialog
        open={Boolean(pendingAction)}
        title={
          pendingAction === 'accept'
            ? 'Accept offer and create deal'
            : pendingAction === 'reject'
              ? 'Reject offer'
              : 'Withdraw offer'
        }
        description={
          pendingAction === 'accept' && latest
            ? `Accept ${formatQuantity(latest.quantity, latest.listingUnit)} at ${formatInr(latest.pricePerUnit)} / ${latest.listingUnit} (Total ${formatInr(latest.totalValue)})? This reserves the stock and creates a confirmed deal.`
            : pendingAction === 'reject'
              ? 'Reject this pending offer? This negotiation thread cannot be reopened.'
              : 'Withdraw your pending offer?'
        }
        confirmLabel={
          pendingAction === 'accept'
            ? 'Accept & reserve'
            : pendingAction === 'reject'
              ? 'Reject offer'
              : 'Withdraw'
        }
        destructive={pendingAction === 'reject'}
        isLoading={actionLoading}
        onConfirm={() => void executeAction()}
        onCancel={() => setPendingAction(null)}
      />
    </div>
  );
}

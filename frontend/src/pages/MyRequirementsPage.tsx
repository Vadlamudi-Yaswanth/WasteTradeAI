import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Loader2, Plus } from 'lucide-react';
import {
  Button,
  Card,
  ConfirmDialog,
  InlineAlert,
  PageHeader,
  Pagination,
  StatusBadge,
  type BadgeTone,
} from '../components';
import { extractErrorMessage } from '../services/api';
import {
  closeRequirement,
  fetchMyRequirements,
  publishRequirement,
} from '../services/requirementService';
import type { PageResponse, RequirementStatus } from '../types/api';
import type { RequirementResponse } from '../types/trade';
import { formatInr, formatQuantity } from '../utils/format';

const statusTone: Record<RequirementStatus, BadgeTone> = {
  DRAFT: 'neutral',
  ACTIVE: 'success',
  CLOSED: 'neutral',
};

type PendingAction =
  | { type: 'publish'; requirement: RequirementResponse }
  | { type: 'close'; requirement: RequirementResponse };

export function MyRequirementsPage() {
  const [data, setData] = useState<PageResponse<RequirementResponse> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [pendingAction, setPendingAction] = useState<PendingAction | null>(null);

  const loadRequirements = useCallback(async (targetPage: number) => {
    setLoading(true);
    setError(null);
    try {
      const response = await fetchMyRequirements(targetPage, 12);
      setData(response);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadRequirements(page);
  }, [loadRequirements, page]);

  const executePendingAction = async () => {
    if (!pendingAction) return;
    const { type, requirement } = pendingAction;
    setBusyId(requirement.id);
    setError(null);
    setFeedback(null);
    try {
      if (type === 'publish') {
        await publishRequirement(requirement.id);
        setFeedback('Requirement published.');
      } else {
        await closeRequirement(requirement.id);
        setFeedback('Requirement closed.');
      }
      setPendingAction(null);
      await loadRequirements(page);
    } catch (err) {
      setError(extractErrorMessage(err));
      setPendingAction(null);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="My Requirements"
        description="Manage the materials your business is looking to buy."
        action={
          <Link to="/requirements/new">
            <Button icon={<Plus className="h-4 w-4" />}>Create requirement</Button>
          </Link>
        }
      />

      {feedback && <InlineAlert tone="success">{feedback}</InlineAlert>}
      {error && (
        <InlineAlert
          tone="error"
          action={
            <Button variant="secondary" onClick={() => void loadRequirements(page)}>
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
          <span>Loading your requirements…</span>
        </div>
      )}

      {!loading && data && data.items.length === 0 && (
        <Card className="flex flex-col items-start gap-3 py-10">
          <h2 className="text-lg font-semibold text-ink">No requirements yet</h2>
          <p className="text-sm text-secondary">
            Post a material requirement with your target quantity, quality, and INR price range.
          </p>
          <Link to="/requirements/new">
            <Button icon={<Plus className="h-4 w-4" />}>Create requirement</Button>
          </Link>
        </Card>
      )}

      {!loading && data && data.items.length > 0 && (
        <>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            {data.items.map((req) => (
              <Card key={req.id} className="flex flex-col gap-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <p className="text-xs font-medium uppercase tracking-wide text-secondary">
                      {req.category} · Min Grade {req.minimumQuality}
                    </p>
                    <h2 className="truncate text-base font-semibold text-ink">{req.material}</h2>
                  </div>
                  <StatusBadge label={req.status} tone={statusTone[req.status]} />
                </div>

                <p className="truncate text-sm text-secondary">{req.location}</p>

                <div className="flex flex-wrap items-baseline justify-between gap-2 border-t border-border-subtle pt-3 text-sm">
                  <span className="font-medium text-ink">
                    {formatQuantity(req.quantity, req.unit)}
                  </span>
                  <span className="font-semibold text-forest">
                    {formatInr(req.minPrice)} – {formatInr(req.maxPrice)} / {req.unit}
                  </span>
                </div>

                <div className="mt-auto flex flex-wrap gap-2 pt-2">
                  <Link to={`/matches?requirementId=${req.id}`}>
                    <Button variant="secondary">Find matches</Button>
                  </Link>
                  {req.status !== 'CLOSED' && (
                    <Link to={`/requirements/${req.id}/edit`}>
                      <Button variant="secondary">Edit</Button>
                    </Link>
                  )}
                  {req.status === 'DRAFT' && (
                    <Button
                      onClick={() => setPendingAction({ type: 'publish', requirement: req })}
                      disabled={busyId === req.id}
                    >
                      Publish
                    </Button>
                  )}
                  {req.status !== 'CLOSED' && (
                    <Button
                      variant="ghost"
                      onClick={() => setPendingAction({ type: 'close', requirement: req })}
                      disabled={busyId === req.id}
                    >
                      Close
                    </Button>
                  )}
                </div>
              </Card>
            ))}
          </div>

          <Pagination
            page={data.page}
            size={data.size}
            totalElements={data.totalElements}
            onPageChange={setPage}
          />
        </>
      )}

      <ConfirmDialog
        open={Boolean(pendingAction)}
        title={pendingAction?.type === 'publish' ? 'Publish requirement' : 'Close requirement'}
        description={
          pendingAction?.type === 'publish'
            ? `Publish your requirement for "${pendingAction.requirement.material}"?`
            : `Close "${pendingAction?.requirement.material}"? Closed requirements cannot be reopened.`
        }
        confirmLabel={pendingAction?.type === 'publish' ? 'Publish' : 'Close requirement'}
        isLoading={Boolean(pendingAction && busyId === pendingAction.requirement.id)}
        onConfirm={() => void executePendingAction()}
        onCancel={() => setPendingAction(null)}
      />
    </div>
  );
}

import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Loader2, Plus } from 'lucide-react';
import {
  Button,
  Card,
  FormField,
  InlineAlert,
  MatchCard,
  PageHeader,
  Pagination,
  fieldInputClass,
} from '../components';
import { extractErrorMessage } from '../services/api';
import { fetchMatches } from '../services/matchingService';
import { fetchMyRequirements } from '../services/requirementService';
import type { PageResponse } from '../types/api';
import type { MatchResponse } from '../types/matching';
import type { RequirementResponse } from '../types/trade';
import { formatInr, formatQuantity } from '../utils/format';

export function MatchesPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const paramRequirementId = searchParams.get('requirementId') ?? '';

  const [requirements, setRequirements] = useState<RequirementResponse[]>([]);
  const [requirementsLoading, setRequirementsLoading] = useState(true);
  const [requirementsError, setRequirementsError] = useState<string | null>(null);

  const [selectedId, setSelectedId] = useState(paramRequirementId);
  const [page, setPage] = useState(0);
  const [matchesData, setMatchesData] = useState<PageResponse<MatchResponse> | null>(null);
  const [matchesLoading, setMatchesLoading] = useState(false);
  const [matchesError, setMatchesError] = useState<string | null>(null);

  const loadRequirements = useCallback(async () => {
    setRequirementsLoading(true);
    setRequirementsError(null);
    try {
      const response = await fetchMyRequirements(0, 50);
      setRequirements(response.items);
      if (response.items.length > 0) {
        const exists = paramRequirementId && response.items.some((r) => r.id === paramRequirementId);
        if (exists) {
          setSelectedId(paramRequirementId);
        } else {
          const preferred = response.items.find((r) => r.status === 'ACTIVE') ?? response.items[0];
          setSelectedId(preferred.id);
          setSearchParams({ requirementId: preferred.id }, { replace: true });
        }
      }
    } catch (err) {
      setRequirementsError(extractErrorMessage(err));
    } finally {
      setRequirementsLoading(false);
    }
  }, [paramRequirementId, setSearchParams]);

  useEffect(() => {
    void loadRequirements();
  }, [loadRequirements]);

  const loadMatches = useCallback(
    async (reqId: string, targetPage: number, signal?: AbortSignal) => {
      if (!reqId) return;
      setMatchesLoading(true);
      setMatchesError(null);
      try {
        const response = await fetchMatches(reqId, targetPage, 12, signal);
        setMatchesData(response);
      } catch (err) {
        if (signal?.aborted) return;
        setMatchesError(extractErrorMessage(err));
      } finally {
        if (!signal?.aborted) {
          setMatchesLoading(false);
        }
      }
    },
    []
  );

  useEffect(() => {
    if (!selectedId) return;
    const controller = new AbortController();
    void loadMatches(selectedId, page, controller.signal);
    return () => controller.abort();
  }, [selectedId, page, loadMatches]);

  const handleRequirementChange = (nextId: string) => {
    setSelectedId(nextId);
    setPage(0);
    setMatchesData(null);
    setSearchParams({ requirementId: nextId }, { replace: true });
  };

  const selectedRequirement = requirements.find((r) => r.id === selectedId) ?? null;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Matches"
        description="Compare eligible supplier listings ranked against your saved buyer requirements."
      />

      {requirementsLoading && (
        <div role="status" className="flex items-center gap-2 py-12 text-sm text-secondary">
          <Loader2 className="h-5 w-5 animate-spin text-forest" aria-hidden="true" />
          <span>Loading your requirements…</span>
        </div>
      )}

      {!requirementsLoading && requirementsError && (
        <InlineAlert
          tone="error"
          title="Could not load requirements"
          action={
            <Button variant="secondary" onClick={() => void loadRequirements()}>
              Retry
            </Button>
          }
        >
          {requirementsError}
        </InlineAlert>
      )}

      {!requirementsLoading && !requirementsError && requirements.length === 0 && (
        <Card className="flex flex-col items-start gap-3 py-10">
          <h2 className="text-lg font-semibold text-ink">No requirements yet</h2>
          <p className="text-sm text-secondary">
            Create a buyer requirement to find and rank matching industrial supply.
          </p>
          <Link to="/requirements/new">
            <Button icon={<Plus className="h-4 w-4" />}>Create requirement</Button>
          </Link>
        </Card>
      )}

      {!requirementsLoading && requirements.length > 0 && (
        <>
          <Card className="space-y-3">
            <FormField id="match-requirement-select" label="Select a requirement">
              <select
                id="match-requirement-select"
                value={selectedId}
                onChange={(e) => handleRequirementChange(e.target.value)}
                className={fieldInputClass}
              >
                {requirements.map((req) => (
                  <option key={req.id} value={req.id}>
                    {req.material} — {formatQuantity(req.quantity, req.unit)} ({req.status})
                  </option>
                ))}
              </select>
            </FormField>

            {selectedRequirement && (
              <p className="text-sm text-secondary">
                Looking for <strong className="font-medium text-ink">{selectedRequirement.category}</strong> ·
                Min Grade <strong className="font-medium text-ink">{selectedRequirement.minimumQuality}</strong> ·
                Budget{' '}
                <strong className="font-medium text-ink">
                  {formatInr(selectedRequirement.minPrice)} – {formatInr(selectedRequirement.maxPrice)}
                </strong>{' '}
                / {selectedRequirement.unit}
              </p>
            )}
          </Card>

          {matchesError && (
            <InlineAlert
              tone="error"
              title="Could not load matches"
              action={
                <Button variant="secondary" onClick={() => void loadMatches(selectedId, page)}>
                  Retry
                </Button>
              }
            >
              {matchesError}
            </InlineAlert>
          )}

          {matchesLoading && (
            <div role="status" className="flex items-center gap-2 py-12 text-sm text-secondary">
              <Loader2 className="h-5 w-5 animate-spin text-forest" aria-hidden="true" />
              <span>Finding matching listings…</span>
            </div>
          )}

          {!matchesLoading && !matchesError && matchesData && matchesData.items.length === 0 && (
            <Card className="flex flex-col items-start gap-3 py-10">
              <h2 className="text-lg font-semibold text-ink">No matching listings found</h2>
              <p className="text-sm text-secondary">
                No active listings from other businesses currently meet this requirement&apos;s
                material, unit, quantity, and quality grade.
              </p>
              <Link to="/marketplace">
                <Button variant="secondary">Browse marketplace</Button>
              </Link>
            </Card>
          )}

          {!matchesLoading && matchesData && matchesData.items.length > 0 && (
            <div className="space-y-4">
              <p className="text-sm text-secondary" aria-live="polite">
                Found <strong className="font-medium text-ink">{matchesData.totalElements}</strong>{' '}
                eligible {matchesData.totalElements === 1 ? 'listing' : 'listings'}
              </p>

              <div className="space-y-4">
                {matchesData.items.map((match) => (
                  <MatchCard key={match.listing.id} match={match} requirementId={selectedId} />
                ))}
              </div>

              <Pagination
                page={matchesData.page}
                size={matchesData.size}
                totalElements={matchesData.totalElements}
                onPageChange={setPage}
              />
            </div>
          )}
        </>
      )}
    </div>
  );
}

import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Building2, ChevronDown, ChevronUp, MapPin, Sparkles } from 'lucide-react';
import { Button } from './Button';
import { Card } from './Card';
import { InlineAlert } from './InlineAlert';
import { ListingImage } from './ListingImage';
import { StatusBadge, type BadgeTone } from './StatusBadge';
import { extractErrorMessage } from '../services/api';
import { explainMatch } from '../services/aiService';
import type { MatchResponse } from '../types/matching';
import { formatInr, formatQuantity } from '../utils/format';

export interface MatchCardProps {
  match: MatchResponse;
  requirementId?: string;
}

function getScoreTone(score: number): BadgeTone {
  if (score >= 85) return 'success';
  if (score >= 65) return 'warning';
  return 'neutral';
}

export function MatchCard({ match, requirementId }: MatchCardProps) {
  const [expanded, setExpanded] = useState(false);
  const [explaining, setExplaining] = useState(false);
  const [explanation, setExplanation] = useState<string | null>(null);
  const [explainError, setExplainError] = useState<string | null>(null);
  const { listing, score, distanceKm, distanceKnown, factors } = match;
  const outsideBudget = factors.some(
    (f) => f.key === 'price' && f.detail.toLowerCase().includes('outside budget')
  );

  const handleExplain = async () => {
    if (!requirementId) return;
    setExplaining(true);
    setExplainError(null);
    setExpanded(true);
    try {
      const result = await explainMatch({ requirementId, listingId: listing.id });
      setExplanation(result.explanation);
    } catch (err) {
      setExplainError(extractErrorMessage(err));
    } finally {
      setExplaining(false);
    }
  };

  return (
    <Card padded={false} className="overflow-hidden">
      <div className="grid grid-cols-1 sm:grid-cols-[200px_1fr]">
        <div className="sm:h-full">
          <ListingImage
            listingId={listing.id}
            hasImage={listing.hasImage}
            alt={listing.material}
            version={listing.updatedAt}
            className="sm:h-full sm:aspect-auto"
          />
        </div>

        <div className="flex flex-col gap-3 p-4 sm:p-5">
          <div className="flex flex-wrap items-start justify-between gap-2">
            <div className="min-w-0">
              <p className="text-xs font-medium uppercase tracking-wide text-secondary">
                {listing.category} · Grade {listing.quality}
              </p>
              <h2 className="mt-0.5 text-lg font-semibold text-ink">{listing.material}</h2>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              {outsideBudget && <StatusBadge label="Outside budget" tone="warning" />}
              <StatusBadge label={`${score}% match`} tone={getScoreTone(score)} />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-2 text-sm sm:grid-cols-2 lg:grid-cols-4">
            <div>
              <p className="text-xs text-secondary">Supplier</p>
              <p className="truncate font-medium text-ink">{listing.businessName}</p>
            </div>
            <div>
              <p className="text-xs text-secondary">Available quantity</p>
              <p className="font-medium text-ink">
                {formatQuantity(listing.availableQuantity, listing.unit)}
              </p>
            </div>
            <div>
              <p className="text-xs text-secondary">Price per unit</p>
              <p className="font-semibold text-forest">
                {formatInr(listing.pricePerUnit)} / {listing.unit}
              </p>
            </div>
            <div>
              <p className="text-xs text-secondary">Distance</p>
              <p className="flex items-center gap-1 font-medium text-ink">
                <MapPin className="h-3.5 w-3.5 shrink-0 text-secondary" aria-hidden="true" />
                <span>{distanceKnown && distanceKm ? `${distanceKm} km away` : 'Distance unknown'}</span>
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border-subtle pt-3">
            <div className="flex flex-wrap items-center gap-1">
              <button
                type="button"
                aria-expanded={expanded}
                onClick={() => setExpanded((prev) => !prev)}
                className="inline-flex min-h-[40px] items-center gap-1.5 rounded-lg px-2 text-sm font-medium text-forest hover:bg-mint/60 cursor-pointer"
              >
                <span>{expanded ? 'Hide score breakdown' : 'Show score breakdown'}</span>
                {expanded ? (
                  <ChevronUp className="h-4 w-4" aria-hidden="true" />
                ) : (
                  <ChevronDown className="h-4 w-4" aria-hidden="true" />
                )}
              </button>
              {requirementId && (
                <Button
                  variant="ghost"
                  isLoading={explaining}
                  icon={<Sparkles className="h-4 w-4" />}
                  onClick={() => void handleExplain()}
                >
                  Explain match
                </Button>
              )}
            </div>

            <div className="flex flex-wrap gap-2">
              <Link to={`/businesses/${listing.businessId}`}>
                <Button variant="secondary" icon={<Building2 className="h-4 w-4" />}>
                  View supplier
                </Button>
              </Link>
              <Link to={`/listings/${listing.id}`}>
                <Button variant="secondary">View listing</Button>
              </Link>
              <Link
                to={
                  requirementId
                    ? `/listings/${listing.id}?offer=1&requirementId=${encodeURIComponent(requirementId)}`
                    : `/listings/${listing.id}?offer=1`
                }
              >
                <Button>Express interest</Button>
              </Link>
            </div>
          </div>

          {expanded && (
            <div className="space-y-3 rounded-[10px] border border-border-subtle bg-canvas p-4">
              {explainError && <InlineAlert tone="error">{explainError}</InlineAlert>}
              {explanation && (
                <div className="rounded-[10px] border border-emerald/30 bg-mint/50 p-3 text-sm text-ink">
                  <p className="mb-1 flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-forest">
                    <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
                    <span>Match explanation</span>
                  </p>
                  <p className="leading-relaxed">{explanation}</p>
                </div>
              )}
              <h3 className="text-xs font-semibold uppercase tracking-wide text-secondary">
                Score factors
              </h3>
              <ul className="mt-3 divide-y divide-border-subtle text-sm">
                {factors.map((factor) => (
                  <li
                    key={factor.key}
                    className="flex flex-col gap-0.5 py-2 sm:flex-row sm:items-center sm:justify-between"
                  >
                    <div className="min-w-0">
                      <span className="font-medium text-ink">{factor.label}</span>
                      <span className="ml-2 text-xs text-secondary">{factor.detail}</span>
                    </div>
                    <span className="shrink-0 font-medium text-forest">
                      {factor.included ? `${factor.points} / ${factor.maxPoints}` : 'Omitted'}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      </div>
    </Card>
  );
}

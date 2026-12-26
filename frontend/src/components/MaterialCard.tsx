import { Link } from 'react-router-dom';
import { MapPin } from 'lucide-react';
import { Button } from './Button';
import { Card } from './Card';
import { ListingImage } from './ListingImage';
import { StatusBadge } from './StatusBadge';
import type { ListingSummary } from '../types/marketplace';
import { formatInr, formatQuantity } from '../utils/format';

export interface MaterialCardProps {
  listing: ListingSummary;
  isOwnBusiness?: boolean;
}

export function MaterialCard({ listing, isOwnBusiness = false }: MaterialCardProps) {
  return (
    <Card padded={false} className="flex flex-col overflow-hidden">
      <ListingImage
        listingId={listing.id}
        hasImage={listing.hasImage}
        alt={listing.material}
        version={listing.updatedAt}
      />
      <div className="flex flex-1 flex-col gap-3 p-4">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <p className="text-xs font-medium uppercase tracking-wide text-secondary">
              {listing.category} · Grade {listing.quality}
            </p>
            <h2 className="mt-0.5 truncate text-base font-semibold text-ink">
              {listing.material}
            </h2>
          </div>
          {isOwnBusiness && <StatusBadge label="Your listing" tone="mint" />}
        </div>

        <p className="flex items-center gap-1.5 truncate text-sm text-secondary">
          <MapPin className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
          <span className="truncate">{listing.location}</span>
        </p>

        <div className="flex flex-wrap items-baseline justify-between gap-2 border-t border-border-subtle pt-3 text-sm">
          <span className="font-medium text-ink">
            {formatQuantity(listing.availableQuantity, listing.unit)}
          </span>
          <span className="font-semibold text-forest">
            {formatInr(listing.pricePerUnit)} / {listing.unit}
          </span>
        </div>

        <p className="truncate text-xs text-secondary">{listing.businessName}</p>

        <div className="mt-auto pt-1">
          <Link to={`/listings/${listing.id}`} className="block">
            <Button variant="secondary" className="w-full">
              View listing
            </Button>
          </Link>
        </div>
      </div>
    </Card>
  );
}

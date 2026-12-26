import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowLeftRight,
  ClipboardList,
  Handshake,
  Loader2,
  Package,
  Plus,
  Sparkles,
} from 'lucide-react';
import { Button, Card, InlineAlert, PageHeader, StatusBadge } from '../components';
import { extractErrorMessage } from '../services/api';
import { fetchDashboard } from '../services/dashboardService';
import type { DashboardResponse } from '../types/dashboard';
import { formatDateTime, formatInr, formatQuantity } from '../utils/format';

type DashboardView = 'supplier' | 'buyer';

export function DashboardPage() {
  const [view, setView] = useState<DashboardView>('supplier');
  const [data, setData] = useState<DashboardResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadDashboard = useCallback(async (signal?: AbortSignal) => {
    setLoading(true);
    setError(null);
    try {
      const response = await fetchDashboard(signal);
      setData(response);
      // Default to buyer view when the business has buyer activity and no listings yet
      if (
        response.supplier.totalListings === 0 &&
        response.buyer.activeRequirements > 0
      ) {
        setView('buyer');
      }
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
    void loadDashboard(controller.signal);
    return () => controller.abort();
  }, [loadDashboard]);

  const primaryAction =
    view === 'supplier' ? (
      <Link to="/listings/new">
        <Button icon={<Plus className="h-4 w-4" />}>Create listing</Button>
      </Link>
    ) : (
      <Link to="/requirements/new">
        <Button icon={<Plus className="h-4 w-4" />}>Create requirement</Button>
      </Link>
    );

  return (
    <div className="space-y-6">
      <PageHeader
        title="Dashboard"
        description="Track your business listings, requirements, offers, and deals."
        action={primaryAction}
      />

      {/* Supplier / Buyer view switcher */}
      <div
        role="tablist"
        aria-label="Dashboard view"
        className="flex flex-wrap gap-2"
      >
        <button
          type="button"
          role="tab"
          aria-selected={view === 'supplier'}
          onClick={() => setView('supplier')}
          className={`inline-flex min-h-[40px] items-center rounded-full border px-4 py-1.5 text-sm font-medium transition-colors cursor-pointer ${
            view === 'supplier'
              ? 'border-emerald/30 bg-mint text-forest'
              : 'border-border-subtle bg-white text-secondary hover:bg-canvas hover:text-ink'
          }`}
        >
          Supplier view
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={view === 'buyer'}
          onClick={() => setView('buyer')}
          className={`inline-flex min-h-[40px] items-center rounded-full border px-4 py-1.5 text-sm font-medium transition-colors cursor-pointer ${
            view === 'buyer'
              ? 'border-emerald/30 bg-mint text-forest'
              : 'border-border-subtle bg-white text-secondary hover:bg-canvas hover:text-ink'
          }`}
        >
          Buyer view
        </button>
      </div>

      {error && (
        <InlineAlert
          tone="error"
          title="Could not load dashboard"
          action={
            <Button variant="secondary" onClick={() => void loadDashboard()}>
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
          <span>Loading your dashboard…</span>
        </div>
      )}

      {!loading && data && view === 'supplier' && (
        <div className="space-y-6">
          {/* At most 4 summary cards */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Link to="/listings" className="block rounded-[12px] focus-visible:outline-none">
              <Card className="h-full transition-colors hover:border-emerald/50">
                <div className="flex items-center justify-between text-sm text-secondary">
                  <span>Active listings</span>
                  <Package className="h-4 w-4 text-emerald" aria-hidden="true" />
                </div>
                <p className="mt-2 text-2xl font-semibold text-ink">
                  {data.supplier.activeListings}
                </p>
                <p className="mt-1 text-xs text-secondary">
                  {data.supplier.totalListings} total listings
                </p>
              </Card>
            </Link>

            <Link to="/listings" className="block rounded-[12px] focus-visible:outline-none">
              <Card className="h-full transition-colors hover:border-emerald/50">
                <div className="flex items-center justify-between text-sm text-secondary">
                  <span>Available stock</span>
                  <Package className="h-4 w-4 text-emerald" aria-hidden="true" />
                </div>
                {data.supplier.availableQuantityByUnit.length === 0 ? (
                  <p className="mt-2 text-2xl font-semibold text-ink">0</p>
                ) : (
                  <ul className="mt-2 space-y-1">
                    {data.supplier.availableQuantityByUnit.map((entry) => (
                      <li key={entry.unit} className="text-base font-semibold text-ink">
                        {formatQuantity(entry.availableQuantity, entry.unit)}
                      </li>
                    ))}
                  </ul>
                )}
                <p className="mt-1 text-xs text-secondary">Grouped by unit</p>
              </Card>
            </Link>

            <Link to="/offers" className="block rounded-[12px] focus-visible:outline-none">
              <Card className="h-full transition-colors hover:border-emerald/50">
                <div className="flex items-center justify-between text-sm text-secondary">
                  <span>Pending offers</span>
                  <ArrowLeftRight className="h-4 w-4 text-emerald" aria-hidden="true" />
                </div>
                <p className="mt-2 text-2xl font-semibold text-ink">
                  {data.supplier.receivedPendingOffers}
                </p>
                <p className="mt-1 text-xs text-secondary">Received and awaiting reply</p>
              </Card>
            </Link>

            <Link to="/deals" className="block rounded-[12px] focus-visible:outline-none">
              <Card className="h-full transition-colors hover:border-emerald/50">
                <div className="flex items-center justify-between text-sm text-secondary">
                  <span>Active deals</span>
                  <Handshake className="h-4 w-4 text-emerald" aria-hidden="true" />
                </div>
                <p className="mt-2 text-2xl font-semibold text-ink">
                  {data.supplier.confirmedDeals}
                </p>
                <p className="mt-1 text-xs text-secondary">
                  {data.supplier.completedDeals} completed
                </p>
              </Card>
            </Link>
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            {/* Recent listings */}
            <Card className="space-y-4">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-lg font-semibold text-ink">Recent listings</h2>
                <Link to="/listings" className="text-sm font-medium text-forest hover:underline">
                  View all
                </Link>
              </div>
              {data.supplier.recentListings.length === 0 ? (
                <div className="space-y-3 py-2">
                  <p className="text-sm text-secondary">No listings created yet.</p>
                  <Link to="/listings/new">
                    <Button variant="secondary" icon={<Plus className="h-4 w-4" />}>
                      Create listing
                    </Button>
                  </Link>
                </div>
              ) : (
                <ul className="divide-y divide-border-subtle">
                  {data.supplier.recentListings.map((item) => (
                    <li key={item.id} className="flex items-center justify-between gap-3 py-3">
                      <div className="min-w-0">
                        <Link
                          to={`/listings/${item.id}`}
                          className="truncate text-sm font-semibold text-ink hover:text-forest hover:underline"
                        >
                          {item.material}
                        </Link>
                        <p className="text-xs text-secondary">
                          {formatQuantity(item.availableQuantity, item.unit)} ·{' '}
                          {formatInr(item.pricePerUnit)} / {item.unit}
                        </p>
                      </div>
                      <StatusBadge label={`Grade ${item.quality}`} tone="neutral" />
                    </li>
                  ))}
                </ul>
              )}
            </Card>

            {/* Pending received offers */}
            <Card className="space-y-4">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-lg font-semibold text-ink">Pending offers</h2>
                <Link to="/offers" className="text-sm font-medium text-forest hover:underline">
                  View all
                </Link>
              </div>
              {data.supplier.recentPendingOffers.length === 0 ? (
                <p className="py-2 text-sm text-secondary">
                  No pending offers awaiting your response.
                </p>
              ) : (
                <ul className="divide-y divide-border-subtle">
                  {data.supplier.recentPendingOffers.map((offer) => (
                    <li key={offer.id} className="flex items-center justify-between gap-3 py-3">
                      <div className="min-w-0">
                        <Link
                          to={`/offers/${offer.id}`}
                          className="truncate text-sm font-semibold text-ink hover:text-forest hover:underline"
                        >
                          {offer.listingMaterial}
                        </Link>
                        <p className="text-xs text-secondary">
                          {offer.buyerBusinessName} ·{' '}
                          {formatQuantity(offer.quantity, offer.listingUnit)} at{' '}
                          {formatInr(offer.pricePerUnit)}
                        </p>
                      </div>
                      <StatusBadge label="PENDING" tone="warning" />
                    </li>
                  ))}
                </ul>
              )}
            </Card>
          </div>

          {/* Active deals */}
          <Card className="space-y-4">
            <div className="flex items-center justify-between gap-2">
              <h2 className="text-lg font-semibold text-ink">Active deals</h2>
              <Link to="/deals" className="text-sm font-medium text-forest hover:underline">
                View all
              </Link>
            </div>
            {data.supplier.recentActiveDeals.length === 0 ? (
              <p className="py-2 text-sm text-secondary">No confirmed deals right now.</p>
            ) : (
              <ul className="divide-y divide-border-subtle">
                {data.supplier.recentActiveDeals.map((deal) => (
                  <li key={deal.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                    <div className="min-w-0">
                      <Link
                        to={`/deals/${deal.id}`}
                        className="text-sm font-semibold text-ink hover:text-forest hover:underline"
                      >
                        {deal.listingMaterial}
                      </Link>
                      <p className="text-xs text-secondary">
                        Buyer: {deal.buyerBusinessName} ·{' '}
                        {formatQuantity(deal.quantity, deal.listingUnit)} ·{' '}
                        {formatInr(deal.totalValue)} · {formatDateTime(deal.createdAt)}
                      </p>
                    </div>
                    <StatusBadge label={deal.status} tone="warning" />
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
      )}

      {!loading && data && view === 'buyer' && (
        <div className="space-y-6">
          {/* At most 4 summary cards */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Link to="/requirements" className="block rounded-[12px] focus-visible:outline-none">
              <Card className="h-full transition-colors hover:border-emerald/50">
                <div className="flex items-center justify-between text-sm text-secondary">
                  <span>Active requirements</span>
                  <ClipboardList className="h-4 w-4 text-emerald" aria-hidden="true" />
                </div>
                <p className="mt-2 text-2xl font-semibold text-ink">
                  {data.buyer.activeRequirements}
                </p>
                <p className="mt-1 text-xs text-secondary">Published buying needs</p>
              </Card>
            </Link>

            <Link to="/matches" className="block rounded-[12px] focus-visible:outline-none">
              <Card className="h-full transition-colors hover:border-emerald/50">
                <div className="flex items-center justify-between text-sm text-secondary">
                  <span>Eligible matches</span>
                  <Sparkles className="h-4 w-4 text-emerald" aria-hidden="true" />
                </div>
                <p className="mt-2 text-2xl font-semibold text-ink">
                  {data.buyer.distinctEligibleMatches}
                </p>
                <p className="mt-1 text-xs text-secondary">Distinct supplier listings</p>
              </Card>
            </Link>

            <Link to="/offers" className="block rounded-[12px] focus-visible:outline-none">
              <Card className="h-full transition-colors hover:border-emerald/50">
                <div className="flex items-center justify-between text-sm text-secondary">
                  <span>Pending offers</span>
                  <ArrowLeftRight className="h-4 w-4 text-emerald" aria-hidden="true" />
                </div>
                <p className="mt-2 text-2xl font-semibold text-ink">
                  {data.buyer.receivedPendingOffers}
                </p>
                <p className="mt-1 text-xs text-secondary">Received counteroffers</p>
              </Card>
            </Link>

            <Link to="/deals" className="block rounded-[12px] focus-visible:outline-none">
              <Card className="h-full transition-colors hover:border-emerald/50">
                <div className="flex items-center justify-between text-sm text-secondary">
                  <span>Active deals</span>
                  <Handshake className="h-4 w-4 text-emerald" aria-hidden="true" />
                </div>
                <p className="mt-2 text-2xl font-semibold text-ink">
                  {data.buyer.confirmedDeals}
                </p>
                <p className="mt-1 text-xs text-secondary">
                  {data.buyer.completedDeals} completed
                </p>
              </Card>
            </Link>
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            {/* Recent requirements */}
            <Card className="space-y-4">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-lg font-semibold text-ink">Recent requirements</h2>
                <Link to="/requirements" className="text-sm font-medium text-forest hover:underline">
                  View all
                </Link>
              </div>
              {data.buyer.recentRequirements.length === 0 ? (
                <div className="space-y-3 py-2">
                  <p className="text-sm text-secondary">No requirements posted yet.</p>
                  <Link to="/requirements/new">
                    <Button variant="secondary" icon={<Plus className="h-4 w-4" />}>
                      Create requirement
                    </Button>
                  </Link>
                </div>
              ) : (
                <ul className="divide-y divide-border-subtle">
                  {data.buyer.recentRequirements.map((req) => (
                    <li key={req.id} className="flex items-center justify-between gap-3 py-3">
                      <div className="min-w-0">
                        <Link
                          to={`/matches?requirementId=${req.id}`}
                          className="truncate text-sm font-semibold text-ink hover:text-forest hover:underline"
                        >
                          {req.material}
                        </Link>
                        <p className="text-xs text-secondary">
                          {formatQuantity(req.quantity, req.unit)} · {formatInr(req.minPrice)} –{' '}
                          {formatInr(req.maxPrice)}
                        </p>
                      </div>
                      <StatusBadge
                        label={req.status}
                        tone={req.status === 'ACTIVE' ? 'success' : 'neutral'}
                      />
                    </li>
                  ))}
                </ul>
              )}
            </Card>

            {/* Pending counteroffers */}
            <Card className="space-y-4">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-lg font-semibold text-ink">Pending offers</h2>
                <Link to="/offers" className="text-sm font-medium text-forest hover:underline">
                  View all
                </Link>
              </div>
              {data.buyer.recentPendingOffers.length === 0 ? (
                <p className="py-2 text-sm text-secondary">
                  No pending offers awaiting your response.
                </p>
              ) : (
                <ul className="divide-y divide-border-subtle">
                  {data.buyer.recentPendingOffers.map((offer) => (
                    <li key={offer.id} className="flex items-center justify-between gap-3 py-3">
                      <div className="min-w-0">
                        <Link
                          to={`/offers/${offer.id}`}
                          className="truncate text-sm font-semibold text-ink hover:text-forest hover:underline"
                        >
                          {offer.listingMaterial}
                        </Link>
                        <p className="text-xs text-secondary">
                          {offer.supplierBusinessName} ·{' '}
                          {formatQuantity(offer.quantity, offer.listingUnit)} at{' '}
                          {formatInr(offer.pricePerUnit)}
                        </p>
                      </div>
                      <StatusBadge label="PENDING" tone="warning" />
                    </li>
                  ))}
                </ul>
              )}
            </Card>
          </div>

          {/* Active deals */}
          <Card className="space-y-4">
            <div className="flex items-center justify-between gap-2">
              <h2 className="text-lg font-semibold text-ink">Active deals</h2>
              <Link to="/deals" className="text-sm font-medium text-forest hover:underline">
                View all
              </Link>
            </div>
            {data.buyer.recentActiveDeals.length === 0 ? (
              <p className="py-2 text-sm text-secondary">No confirmed deals right now.</p>
            ) : (
              <ul className="divide-y divide-border-subtle">
                {data.buyer.recentActiveDeals.map((deal) => (
                  <li key={deal.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                    <div className="min-w-0">
                      <Link
                        to={`/deals/${deal.id}`}
                        className="text-sm font-semibold text-ink hover:text-forest hover:underline"
                      >
                        {deal.listingMaterial}
                      </Link>
                      <p className="text-xs text-secondary">
                        Supplier: {deal.supplierBusinessName} ·{' '}
                        {formatQuantity(deal.quantity, deal.listingUnit)} ·{' '}
                        {formatInr(deal.totalValue)} · {formatDateTime(deal.createdAt)}
                      </p>
                    </div>
                    <StatusBadge label={deal.status} tone="warning" />
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
      )}
    </div>
  );
}

import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { Loader2, Search } from 'lucide-react';
import {
  Button,
  Card,
  FilterBar,
  InlineAlert,
  MaterialCard,
  PageHeader,
  Pagination,
  fieldInputClass,
  type MarketplaceFilterValues,
} from '../components';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/api';
import { searchMarketplace } from '../services/marketplaceService';
import type { MaterialCategory, PageResponse } from '../types/api';
import type { ListingSummary, MarketplaceQuery } from '../types/marketplace';

const categories: { value: MaterialCategory | ''; label: string }[] = [
  { value: '', label: 'All' },
  { value: 'METAL', label: 'Metal' },
  { value: 'PLASTIC', label: 'Plastic' },
  { value: 'TEXTILE', label: 'Textile' },
  { value: 'PAPER', label: 'Paper' },
];

const defaultFilters: MarketplaceFilterValues = {
  minPrice: '',
  maxPrice: '',
  minQuantity: '',
  minQuality: '',
  city: '',
  sort: 'newest',
};

export function MarketplacePage() {
  const { user } = useAuth();

  const [searchInput, setSearchInput] = useState('');
  const [category, setCategory] = useState<MaterialCategory | ''>('');
  const [draftFilters, setDraftFilters] = useState<MarketplaceFilterValues>(defaultFilters);
  const [appliedQuery, setAppliedQuery] = useState<MarketplaceQuery>({
    sort: 'newest',
    page: 0,
    size: 12,
  });

  const [sheetOpen, setSheetOpen] = useState(false);
  const [data, setData] = useState<PageResponse<ListingSummary> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadListings = useCallback(async (query: MarketplaceQuery, signal?: AbortSignal) => {
    setLoading(true);
    setError(null);
    try {
      const response = await searchMarketplace(query, signal);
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
    void loadListings(appliedQuery, controller.signal);
    return () => controller.abort();
  }, [appliedQuery, loadListings]);

  const activeFilterCount = useMemo(() => {
    let count = 0;
    if (draftFilters.minPrice.trim()) count += 1;
    if (draftFilters.maxPrice.trim()) count += 1;
    if (draftFilters.minQuantity.trim()) count += 1;
    if (draftFilters.minQuality) count += 1;
    if (draftFilters.city.trim()) count += 1;
    if (draftFilters.sort !== 'newest') count += 1;
    return count;
  }, [draftFilters]);

  const handleSearchSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setAppliedQuery({
      ...draftFilters,
      q: searchInput,
      category,
      page: 0,
      size: 12,
    });
  };

  const handleCategorySelect = (nextCategory: MaterialCategory | '') => {
    setCategory(nextCategory);
    setAppliedQuery((prev) => ({
      ...prev,
      category: nextCategory,
      page: 0,
    }));
  };

  const handleApplyFilters = () => {
    const minP = draftFilters.minPrice.trim() ? Number(draftFilters.minPrice) : null;
    const maxP = draftFilters.maxPrice.trim() ? Number(draftFilters.maxPrice) : null;
    if (minP !== null && maxP !== null && !Number.isNaN(minP) && !Number.isNaN(maxP) && minP > maxP) {
      setError('Minimum price cannot be greater than maximum price.');
      return;
    }
    setError(null);
    setAppliedQuery({
      ...draftFilters,
      q: searchInput,
      category,
      page: 0,
      size: 12,
    });
  };

  const handleReset = () => {
    setSearchInput('');
    setCategory('');
    setDraftFilters(defaultFilters);
    setError(null);
    setAppliedQuery({
      sort: 'newest',
      page: 0,
      size: 12,
    });
  };

  const handlePageChange = (nextPage: number) => {
    setAppliedQuery((prev) => ({
      ...prev,
      page: nextPage,
    }));
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Marketplace"
        description="Discover recyclable industrial materials from suppliers."
      />

      {/* Search bar */}
      <form onSubmit={handleSearchSubmit} className="flex flex-col gap-2 sm:flex-row">
        <div className="relative flex-1">
          <Search
            className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-secondary"
            aria-hidden="true"
          />
          <input
            type="search"
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            placeholder="Search materials…"
            aria-label="Search materials"
            className={`${fieldInputClass} pl-10`}
          />
        </div>
        <Button type="submit" className="sm:w-auto">
          Search
        </Button>
      </form>

      {/* Category pills */}
      <div
        role="group"
        aria-label="Filter by material category"
        className="flex flex-wrap gap-2"
      >
        {categories.map((cat) => {
          const isSelected = category === cat.value;
          return (
            <button
              key={cat.label}
              type="button"
              aria-pressed={isSelected}
              onClick={() => handleCategorySelect(cat.value)}
              className={`inline-flex min-h-[40px] items-center rounded-full border px-4 py-1.5 text-sm font-medium transition-colors cursor-pointer ${
                isSelected
                  ? 'border-emerald/30 bg-mint text-forest'
                  : 'border-border-subtle bg-white text-secondary hover:bg-canvas hover:text-ink'
              }`}
            >
              {cat.label}
            </button>
          );
        })}
      </div>

      {/* Filters */}
      <FilterBar
        values={draftFilters}
        onChange={setDraftFilters}
        onApply={handleApplyFilters}
        onReset={handleReset}
        sheetOpen={sheetOpen}
        onSheetOpenChange={setSheetOpen}
        activeFilterCount={activeFilterCount}
      />

      {/* Error state */}
      {error && (
        <InlineAlert
          tone="error"
          title="Unable to load listings"
          action={
            <Button variant="secondary" onClick={() => void loadListings(appliedQuery)}>
              Retry
            </Button>
          }
        >
          {error}
        </InlineAlert>
      )}

      {/* Loading state */}
      {loading && (
        <div role="status" className="flex items-center gap-2 py-12 text-sm text-secondary">
          <Loader2 className="h-5 w-5 animate-spin text-forest" aria-hidden="true" />
          <span>Loading marketplace listings…</span>
        </div>
      )}

      {/* Empty state */}
      {!loading && !error && data && data.items.length === 0 && (
        <Card className="flex flex-col items-start gap-3 py-10">
          <h2 className="text-lg font-semibold text-ink">No matching listings found</h2>
          <p className="text-sm text-secondary">
            Try adjusting your search or clearing filters to see all available materials.
          </p>
          <Button variant="secondary" onClick={handleReset}>
            Reset filters
          </Button>
        </Card>
      )}

      {/* Results grid */}
      {!loading && data && data.items.length > 0 && (
        <div className="space-y-6">
          <p className="text-sm text-secondary" aria-live="polite">
            Showing <strong className="font-medium text-ink">{data.items.length}</strong> of{' '}
            <strong className="font-medium text-ink">{data.totalElements}</strong> active listings
          </p>

          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
            {data.items.map((listing) => (
              <MaterialCard
                key={listing.id}
                listing={listing}
                isOwnBusiness={user?.businessId === listing.businessId}
              />
            ))}
          </div>

          <Pagination
            page={data.page}
            size={data.size}
            totalElements={data.totalElements}
            onPageChange={handlePageChange}
          />
        </div>
      )}
    </div>
  );
}

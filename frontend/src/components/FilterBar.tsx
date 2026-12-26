import { useEffect, useRef } from 'react';
import { SlidersHorizontal, X } from 'lucide-react';
import { Button } from './Button';
import { FormField, fieldInputClass } from './FormField';
import type { QualityGrade } from '../types/api';
import type { MarketplaceSort } from '../types/marketplace';

export interface MarketplaceFilterValues {
  minPrice: string;
  maxPrice: string;
  minQuantity: string;
  minQuality: QualityGrade | '';
  city: string;
  sort: MarketplaceSort;
}

export interface FilterBarProps {
  values: MarketplaceFilterValues;
  onChange: (next: MarketplaceFilterValues) => void;
  onApply: () => void;
  onReset: () => void;
  sheetOpen: boolean;
  onSheetOpenChange: (open: boolean) => void;
  activeFilterCount: number;
}

export function FilterBar({
  values,
  onChange,
  onApply,
  onReset,
  sheetOpen,
  onSheetOpenChange,
  activeFilterCount,
}: FilterBarProps) {
  const triggerRef = useRef<HTMLButtonElement>(null);
  const sheetRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!sheetOpen) return;
    sheetRef.current?.focus();
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onSheetOpenChange(false);
        triggerRef.current?.focus();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [sheetOpen, onSheetOpenChange]);

  const closeSheet = () => {
    onSheetOpenChange(false);
    triggerRef.current?.focus();
  };

  const update = <K extends keyof MarketplaceFilterValues>(
    key: K,
    value: MarketplaceFilterValues[K]
  ) => {
    onChange({ ...values, [key]: value });
  };

  const filterFields = (prefix: string) => (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-6">
      <FormField id={`${prefix}-min-price`} label="Min price (INR)">
        <input
          id={`${prefix}-min-price`}
          type="text"
          inputMode="decimal"
          value={values.minPrice}
          onChange={(e) => update('minPrice', e.target.value)}
          placeholder="0"
          className={fieldInputClass}
        />
      </FormField>

      <FormField id={`${prefix}-max-price`} label="Max price (INR)">
        <input
          id={`${prefix}-max-price`}
          type="text"
          inputMode="decimal"
          value={values.maxPrice}
          onChange={(e) => update('maxPrice', e.target.value)}
          placeholder="Any"
          className={fieldInputClass}
        />
      </FormField>

      <FormField id={`${prefix}-min-qty`} label="Min quantity">
        <input
          id={`${prefix}-min-qty`}
          type="text"
          inputMode="decimal"
          value={values.minQuantity}
          onChange={(e) => update('minQuantity', e.target.value)}
          placeholder="0"
          className={fieldInputClass}
        />
      </FormField>

      <FormField id={`${prefix}-quality`} label="Min quality">
        <select
          id={`${prefix}-quality`}
          value={values.minQuality}
          onChange={(e) => update('minQuality', e.target.value as QualityGrade | '')}
          className={fieldInputClass}
        >
          <option value="">Any grade</option>
          <option value="A">Grade A only</option>
          <option value="B">Grade B or higher</option>
          <option value="C">Grade C or higher</option>
        </select>
      </FormField>

      <FormField id={`${prefix}-city`} label="City or location">
        <input
          id={`${prefix}-city`}
          type="text"
          value={values.city}
          onChange={(e) => update('city', e.target.value)}
          placeholder="e.g. Pune"
          className={fieldInputClass}
        />
      </FormField>

      <FormField id={`${prefix}-sort`} label="Sort by">
        <select
          id={`${prefix}-sort`}
          value={values.sort}
          onChange={(e) => update('sort', e.target.value as MarketplaceSort)}
          className={fieldInputClass}
        >
          <option value="newest">Newest first</option>
          <option value="price_asc">Price: low to high</option>
          <option value="price_desc">Price: high to low</option>
          <option value="quantity_desc">Highest stock</option>
        </select>
      </FormField>
    </div>
  );

  return (
    <>
      {/* Mobile filter trigger */}
      <div className="flex items-center justify-between sm:hidden">
        <Button
          ref={triggerRef}
          variant="secondary"
          icon={<SlidersHorizontal className="h-4 w-4" />}
          onClick={() => onSheetOpenChange(true)}
        >
          {activeFilterCount > 0 ? `Filters (${activeFilterCount})` : 'Filters'}
        </Button>
        {activeFilterCount > 0 && (
          <Button variant="ghost" onClick={onReset}>
            Reset
          </Button>
        )}
      </div>

      {/* Desktop / tablet filter row */}
      <div className="hidden rounded-[12px] border border-border-subtle bg-white p-4 sm:block">
        {filterFields('desktop-filter')}
        <div className="mt-4 flex flex-wrap justify-end gap-2">
          <Button variant="secondary" onClick={onReset}>
            Reset
          </Button>
          <Button onClick={onApply}>Apply filters</Button>
        </div>
      </div>

      {/* Mobile filter sheet */}
      {sheetOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end bg-ink/40 sm:hidden"
          onClick={closeSheet}
        >
          <div
            ref={sheetRef}
            role="dialog"
            aria-modal="true"
            aria-labelledby="mobile-filters-title"
            tabIndex={-1}
            onClick={(e) => e.stopPropagation()}
            className="max-h-[90vh] w-full overflow-y-auto rounded-t-[16px] border-t border-border-subtle bg-white p-5 shadow-xl focus:outline-none"
          >
            <div className="mb-4 flex items-center justify-between">
              <h2 id="mobile-filters-title" className="text-lg font-semibold text-ink">
                Filters
              </h2>
              <button
                type="button"
                onClick={closeSheet}
                aria-label="Close filters"
                className="inline-flex h-11 w-11 items-center justify-center rounded-lg text-secondary hover:bg-canvas hover:text-ink cursor-pointer"
              >
                <X className="h-5 w-5" aria-hidden="true" />
              </button>
            </div>
            {filterFields('mobile-filter')}
            <div className="mt-5 flex gap-2">
              <Button
                variant="secondary"
                className="flex-1"
                onClick={() => {
                  onReset();
                  closeSheet();
                }}
              >
                Reset
              </Button>
              <Button
                className="flex-1"
                onClick={() => {
                  onApply();
                  closeSheet();
                }}
              >
                Apply
              </Button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}

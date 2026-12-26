import { ChevronLeft, ChevronRight } from 'lucide-react';
import { Button } from './Button';

export interface PaginationProps {
  page: number;
  size: number;
  totalElements: number;
  onPageChange: (nextPage: number) => void;
}

export function Pagination({ page, size, totalElements, onPageChange }: PaginationProps) {
  const totalPages = Math.max(1, Math.ceil(totalElements / Math.max(1, size)));
  const isFirst = page <= 0;
  const isLast = page >= totalPages - 1;

  return (
    <nav
      aria-label="Pagination"
      className="flex flex-wrap items-center justify-between gap-3 border-t border-border-subtle pt-4 text-sm text-secondary"
    >
      <span>
        Page <strong className="font-medium text-ink">{page + 1}</strong> of{' '}
        <strong className="font-medium text-ink">{totalPages}</strong> ({totalElements} total)
      </span>
      <div className="flex items-center gap-2">
        <Button
          variant="secondary"
          disabled={isFirst}
          onClick={() => onPageChange(page - 1)}
          icon={<ChevronLeft className="h-4 w-4" />}
        >
          Previous
        </Button>
        <Button
          variant="secondary"
          disabled={isLast}
          onClick={() => onPageChange(page + 1)}
        >
          <span>Next</span>
          <ChevronRight className="ml-1 inline h-4 w-4" aria-hidden="true" />
        </Button>
      </div>
    </nav>
  );
}

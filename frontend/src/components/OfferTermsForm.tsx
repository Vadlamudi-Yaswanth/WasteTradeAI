import { useState, type FormEvent } from 'react';
import { Button } from './Button';
import { FormField, fieldInputClass } from './FormField';
import { InlineAlert } from './InlineAlert';
import type { MaterialUnit } from '../types/api';
import { formatInr } from '../utils/format';

export interface OfferTermsFormProps {
  unit: MaterialUnit;
  initialQuantity?: string;
  initialPrice?: string;
  submitLabel: string;
  isLoading?: boolean;
  error?: string | null;
  fieldErrors?: Record<string, string>;
  onSubmit: (values: { quantity: string; pricePerUnit: string }) => void | Promise<void>;
  onCancel?: () => void;
}

export function OfferTermsForm({
  unit,
  initialQuantity = '',
  initialPrice = '',
  submitLabel,
  isLoading = false,
  error = null,
  fieldErrors = {},
  onSubmit,
  onCancel,
}: OfferTermsFormProps) {
  const [quantity, setQuantity] = useState(initialQuantity);
  const [pricePerUnit, setPricePerUnit] = useState(initialPrice);
  const [localErrors, setLocalErrors] = useState<Record<string, string>>({});

  const qtyNum = Number(quantity);
  const priceNum = Number(pricePerUnit);
  const estimatedTotal =
    quantity.trim() && pricePerUnit.trim() && Number.isFinite(qtyNum) && Number.isFinite(priceNum) && qtyNum > 0 && priceNum > 0
      ? qtyNum * priceNum
      : null;

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const errors: Record<string, string> = {};
    if (!quantity.trim() || Number.isNaN(qtyNum) || qtyNum <= 0) {
      errors.quantity = 'Quantity must be greater than zero.';
    }
    if (!pricePerUnit.trim() || Number.isNaN(priceNum) || priceNum <= 0) {
      errors.pricePerUnit = 'Price per unit must be greater than zero.';
    }
    setLocalErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }
    await onSubmit({
      quantity: quantity.trim(),
      pricePerUnit: pricePerUnit.trim(),
    });
  };

  const mergedErrors = { ...localErrors, ...fieldErrors };

  return (
    <form onSubmit={handleSubmit} noValidate className="space-y-4">
      {error && <InlineAlert tone="error">{error}</InlineAlert>}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <FormField
          id="offer-quantity"
          label={`Quantity (${unit})`}
          required
          error={mergedErrors.quantity}
        >
          <input
            id="offer-quantity"
            type="text"
            inputMode="decimal"
            value={quantity}
            onChange={(e) => setQuantity(e.target.value)}
            aria-invalid={Boolean(mergedErrors.quantity)}
            placeholder="e.g. 500"
            className={fieldInputClass}
          />
        </FormField>

        <FormField
          id="offer-price"
          label={`Price per ${unit} (INR)`}
          required
          error={mergedErrors.pricePerUnit}
        >
          <input
            id="offer-price"
            type="text"
            inputMode="decimal"
            value={pricePerUnit}
            onChange={(e) => setPricePerUnit(e.target.value)}
            aria-invalid={Boolean(mergedErrors.pricePerUnit)}
            placeholder="e.g. 180.00"
            className={fieldInputClass}
          />
        </FormField>
      </div>

      {estimatedTotal !== null && (
        <p className="text-sm text-secondary">
          Estimated total:{' '}
          <strong className="font-semibold text-forest">{formatInr(estimatedTotal)}</strong>
        </p>
      )}

      <div className="flex flex-wrap justify-end gap-2">
        {onCancel && (
          <Button variant="secondary" onClick={onCancel} disabled={isLoading}>
            Cancel
          </Button>
        )}
        <Button type="submit" isLoading={isLoading}>
          {submitLabel}
        </Button>
      </div>
    </form>
  );
}

import { useEffect, useState } from 'react';
import { Package } from 'lucide-react';
import { fetchListingImageBlob } from '../services/listingService';

export interface ListingImageProps {
  listingId: string;
  hasImage: boolean;
  alt: string;
  version?: string | number;
  className?: string;
}

export function ListingImage({
  listingId,
  hasImage,
  alt,
  version,
  className = '',
}: ListingImageProps) {
  const [src, setSrc] = useState<string | null>(null);

  useEffect(() => {
    if (!hasImage) {
      setSrc(null);
      return;
    }
    const controller = new AbortController();
    let objectUrl: string | null = null;

    fetchListingImageBlob(listingId, controller.signal)
      .then((blob) => {
        if (controller.signal.aborted) return;
        objectUrl = URL.createObjectURL(blob);
        setSrc(objectUrl);
      })
      .catch(() => {
        if (!controller.signal.aborted) {
          setSrc(null);
        }
      });

    return () => {
      controller.abort();
      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [listingId, hasImage, version]);

  if (!src) {
    return (
      <div
        className={`flex aspect-[16/10] w-full items-center justify-center bg-canvas text-secondary/60 ${className}`}
        aria-label={`${alt} placeholder`}
      >
        <Package className="h-8 w-8" aria-hidden="true" />
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      className={`aspect-[16/10] w-full object-cover ${className}`}
    />
  );
}

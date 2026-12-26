export interface BrandLogoProps {
  className?: string;
}

export function BrandLogo({ className = 'h-8 w-8' }: BrandLogoProps) {
  return (
    <img
      src="/wastetrade-logo.png"
      alt="WasteTrade AI"
      className={`shrink-0 object-contain ${className}`}
    />
  );
}

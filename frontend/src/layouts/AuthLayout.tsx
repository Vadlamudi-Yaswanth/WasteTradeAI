import { Link, Outlet } from 'react-router-dom';
import { BrandLogo } from '../components';

export function AuthLayout() {
  return (
    <div className="flex min-h-screen flex-col bg-canvas text-ink">
      <header className="flex h-[64px] items-center border-b border-border-subtle bg-white px-4 sm:px-8">
        <Link to="/login" className="inline-flex items-center gap-2.5">
          <BrandLogo className="h-9 w-9" />
          <span className="text-base font-semibold tracking-tight text-forest">
            WasteTrade AI
          </span>
        </Link>
      </header>
      <main className="flex flex-1 items-center justify-center px-4 py-8 sm:px-6 sm:py-12">
        <div className="w-full max-w-[520px]">
          <Outlet />
        </div>
      </main>
    </div>
  );
}

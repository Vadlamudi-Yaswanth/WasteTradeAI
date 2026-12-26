import { useEffect, useRef, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { ArrowLeftRight, Building2, ClipboardList, Handshake, Home, LayoutDashboard, LogOut, Menu, Package, ShieldCheck, Sparkles, Store, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { BrandLogo, Button } from '../components';

interface NavItem {
  to: string;
  label: string;
  icon: typeof Home;
}

const primaryNav: NavItem[] = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/', label: 'Home', icon: Home },
  { to: '/marketplace', label: 'Marketplace', icon: Store },
  { to: '/listings', label: 'My Listings', icon: Package },
  { to: '/requirements', label: 'Requirements', icon: ClipboardList },
  { to: '/matches', label: 'Matches', icon: Sparkles },
  { to: '/offers', label: 'Offers', icon: ArrowLeftRight },
  { to: '/deals', label: 'Deals', icon: Handshake },
  { to: '/profile', label: 'Profile', icon: Building2 },
];

const pageTitles: Record<string, string> = {
  '/dashboard': 'Dashboard',
  '/': 'Home',
  '/marketplace': 'Marketplace',
  '/listings': 'My Listings',
  '/listings/new': 'Create Listing',
  '/requirements': 'Requirements',
  '/requirements/new': 'Create Requirement',
  '/matches': 'Matches',
  '/offers': 'Offers',
  '/deals': 'Deals',
  '/admin': 'Administration',
  '/profile': 'Profile',
};

export function AppShell() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [signingOut, setSigningOut] = useState(false);
  const menuButtonRef = useRef<HTMLButtonElement>(null);
  const location = useLocation();
  const currentTitle = pageTitles[location.pathname] ?? 'WasteTrade AI';

  useEffect(() => {
    setDrawerOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    if (!drawerOpen) return;
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setDrawerOpen(false);
        menuButtonRef.current?.focus();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [drawerOpen]);

  const closeDrawer = () => {
    setDrawerOpen(false);
    menuButtonRef.current?.focus();
  };

  const handleSignOut = async () => {
    setSigningOut(true);
    try {
      await logout();
      navigate('/login', { replace: true });
    } finally {
      setSigningOut(false);
    }
  };

  const visibleNav =
    user?.role === 'ADMIN'
      ? [...primaryNav, { to: '/admin', label: 'Admin', icon: ShieldCheck }]
      : primaryNav;

  const renderNavLinks = () => (
    <nav aria-label="Main navigation" className="flex flex-1 flex-col justify-between px-3 py-4">
      <div className="flex flex-col gap-1">
        {visibleNav.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            end={to === '/'}
            className={({ isActive }) =>
              `flex min-h-[44px] items-center gap-2.5 rounded-[10px] px-3 py-2 text-sm font-medium transition-colors ${
                isActive
                  ? 'bg-mint text-forest'
                  : 'text-secondary hover:bg-canvas hover:text-ink'
              }`
            }
          >
            <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>{label}</span>
          </NavLink>
        ))}
      </div>

      <div className="border-t border-border-subtle pt-4">
        {user && (
          <div className="mb-3 px-2">
            <p className="truncate text-sm font-medium text-ink">{user.name}</p>
            <p className="truncate text-xs text-secondary">{user.businessName}</p>
          </div>
        )}
        <Button
          variant="ghost"
          isLoading={signingOut}
          onClick={() => void handleSignOut()}
          icon={<LogOut className="h-4 w-4" />}
          className="w-full justify-start"
        >
          Sign out
        </Button>
      </div>
    </nav>
  );

  return (
    <div className="min-h-screen bg-canvas text-ink">
      {/* Desktop sidebar */}
      <aside className="fixed inset-y-0 left-0 z-30 hidden w-[240px] flex-col border-r border-border-subtle bg-white lg:flex">
        <div className="flex h-[64px] items-center gap-2.5 border-b border-border-subtle px-5">
          <BrandLogo className="h-9 w-9" />
          <span className="text-base font-semibold tracking-tight text-forest">
            WasteTrade AI
          </span>
        </div>
        {renderNavLinks()}
      </aside>

      {/* Mobile / tablet drawer */}
      {drawerOpen && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <div
            className="absolute inset-0 bg-ink/40"
            onClick={closeDrawer}
            aria-hidden="true"
          />
          <aside
            role="dialog"
            aria-modal="true"
            aria-label="Navigation menu"
            className="relative flex h-full w-[272px] max-w-[85vw] flex-col border-r border-border-subtle bg-white shadow-xl"
          >
            <div className="flex h-[64px] items-center justify-between border-b border-border-subtle px-4">
              <div className="flex items-center gap-2.5">
                <BrandLogo className="h-8 w-8" />
                <span className="text-base font-semibold tracking-tight text-forest">
                  WasteTrade AI
                </span>
              </div>
              <button
                type="button"
                onClick={closeDrawer}
                aria-label="Close navigation menu"
                className="inline-flex h-11 w-11 items-center justify-center rounded-lg text-secondary hover:bg-canvas hover:text-ink cursor-pointer"
              >
                <X className="h-5 w-5" aria-hidden="true" />
              </button>
            </div>
            <div className="flex flex-1 flex-col overflow-y-auto">{renderNavLinks()}</div>
          </aside>
        </div>
      )}

      {/* Main layout column */}
      <div className="flex min-h-screen flex-col lg:pl-[240px]">
        <header className="sticky top-0 z-20 flex h-[64px] items-center justify-between gap-4 border-b border-border-subtle bg-white px-4 sm:px-6">
          <div className="flex min-w-0 items-center gap-3">
            <button
              ref={menuButtonRef}
              type="button"
              onClick={() => setDrawerOpen(true)}
              aria-label="Open navigation menu"
              className="inline-flex h-11 w-11 shrink-0 items-center justify-center rounded-lg text-ink hover:bg-canvas lg:hidden cursor-pointer"
            >
              <Menu className="h-5 w-5" aria-hidden="true" />
            </button>
            <div className="flex items-center gap-2 lg:hidden">
              <BrandLogo className="h-8 w-8" />
              <span className="text-sm font-semibold tracking-tight text-forest sm:text-base">
                WasteTrade AI
              </span>
            </div>
            <span className="hidden text-sm font-medium text-secondary lg:inline">
              {currentTitle}
            </span>
          </div>

          {user && (
            <NavLink
              to="/profile"
              className="hidden items-center gap-2 rounded-lg px-2.5 py-1.5 text-sm font-medium text-ink hover:bg-canvas sm:inline-flex"
            >
              <Building2 className="h-4 w-4 text-forest" aria-hidden="true" />
              <span className="max-w-[200px] truncate">{user.businessName}</span>
            </NavLink>
          )}
        </header>

        <main className="mx-auto w-full max-w-[1200px] flex-1 px-4 py-6 sm:px-6 lg:py-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

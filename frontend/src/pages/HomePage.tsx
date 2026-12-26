import { Link } from 'react-router-dom';
import { ArrowLeftRight, ClipboardList, Handshake, Package, Sparkles, Store } from 'lucide-react';
import { Card, PageHeader } from '../components';

const workflows = [
  {
    to: '/marketplace',
    title: 'Marketplace',
    description: 'Search and filter active industrial material listings from suppliers.',
    icon: Store,
  },
  {
    to: '/listings',
    title: 'My Listings',
    description: 'Create, edit, upload photos for, and publish your supply listings.',
    icon: Package,
  },
  {
    to: '/requirements',
    title: 'Requirements',
    description: 'Post material requirements with quality grades and INR price ranges.',
    icon: ClipboardList,
  },
  {
    to: '/matches',
    title: 'Matches',
    description: 'Compare eligible supplier listings ranked against your requirements.',
    icon: Sparkles,
  },
  {
    to: '/offers',
    title: 'Offers',
    description: 'Review sent and received offers and negotiate with counteroffers.',
    icon: ArrowLeftRight,
  },
  {
    to: '/deals',
    title: 'Deals',
    description: 'Track confirmed, completed, and cancelled agreements and stock updates.',
    icon: Handshake,
  },
];

export function HomePage() {
  return (
    <div className="space-y-6">
      <PageHeader
        title="WasteTrade AI"
        description="Connect with industrial suppliers, buyers, and recyclers for metal, plastic, textile, and paper exchanges."
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {workflows.map(({ to, title, description, icon: Icon }) => (
          <Link key={to} to={to} className="group block rounded-[12px] focus-visible:outline-none">
            <Card className="flex h-full flex-col gap-3 transition-colors group-hover:border-emerald/50">
              <div className="flex h-10 w-10 items-center justify-center rounded-[10px] bg-mint text-forest">
                <Icon className="h-5 w-5" aria-hidden="true" />
              </div>
              <div>
                <h2 className="text-base font-semibold text-ink">{title}</h2>
                <p className="mt-1 text-sm leading-relaxed text-secondary">{description}</p>
              </div>
            </Card>
          </Link>
        ))}
      </div>
    </div>
  );
}

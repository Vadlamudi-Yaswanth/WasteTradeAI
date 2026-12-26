import type { ReactNode } from 'react';
import { AlertCircle, AlertTriangle, CheckCircle2, Info } from 'lucide-react';

export type AlertTone = 'info' | 'success' | 'warning' | 'error';

export interface InlineAlertProps {
  tone?: AlertTone;
  title?: string;
  children: ReactNode;
  action?: ReactNode;
}

const config: Record<AlertTone, { classes: string; icon: typeof Info; role: 'status' | 'alert' }> = {
  info: {
    classes: 'border-border-subtle bg-white text-ink',
    icon: Info,
    role: 'status',
  },
  success: {
    classes: 'border-emerald/30 bg-mint/60 text-forest',
    icon: CheckCircle2,
    role: 'status',
  },
  warning: {
    classes: 'border-amber-200 bg-amber-50 text-amber-900',
    icon: AlertTriangle,
    role: 'alert',
  },
  error: {
    classes: 'border-red-200 bg-red-50 text-red-900',
    icon: AlertCircle,
    role: 'alert',
  },
};

export function InlineAlert({ tone = 'info', title, children, action }: InlineAlertProps) {
  const { classes, icon: Icon, role } = config[tone];
  return (
    <div
      role={role}
      className={`flex flex-col gap-3 rounded-[10px] border p-4 text-sm sm:flex-row sm:items-center sm:justify-between ${classes}`}
    >
      <div className="flex items-start gap-2.5">
        <Icon className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
        <div className="min-w-0">
          {title && <p className="font-semibold">{title}</p>}
          <div className={title ? 'mt-0.5' : ''}>{children}</div>
        </div>
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </div>
  );
}

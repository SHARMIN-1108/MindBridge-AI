import React from 'react';
import { cn } from '../../utilities/cn';

export type BadgeVariant = 'teal' | 'mint' | 'success' | 'warning' | 'danger' | 'neutral';

const BADGE_CLASSES: Record<BadgeVariant, string> = {
  teal: 'bg-[#147BFF] text-white',
  mint: 'bg-[#102B61] text-[#38BFFF]',
  success: 'bg-emerald-950/70 text-emerald-300',
  warning: 'bg-amber-950/70 text-amber-300',
  danger: 'bg-red-950/70 text-red-200',
  neutral: 'bg-[#111F3D] text-[#F1F5FF]',
};

export interface BadgeProps extends React.HTMLAttributes<HTMLSpanElement> {
  variant?: BadgeVariant;
}

export function Badge({ variant = 'mint', className, children, ...props }: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-bold tracking-wide',
        BADGE_CLASSES[variant],
        className,
      )}
      {...props}
    >
      {children}
    </span>
  );
}

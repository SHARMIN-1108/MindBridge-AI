import React from 'react';
import { cn } from '../../utilities/cn';

export type CardVariant = 'default' | 'mint' | 'soft' | 'outlined';

const CARD_VARIANTS: Record<CardVariant, string> = {
  default: 'bg-[#0D1730] border border-[#1E3A6E] shadow-xs',
  mint: 'bg-[#102B61] border border-[#258BFF]/50',
  soft: 'bg-[#050817] border border-[#274A8A]',
  outlined: 'bg-[#0D1730] border-2 border-[#274A8A]',
};

export interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  variant?: CardVariant;
  interactive?: boolean;
  padding?: 'none' | 'sm' | 'md' | 'lg';
}

const PADDING_CLASSES = {
  none: 'p-0',
  sm: 'p-4',
  md: 'p-6',
  lg: 'p-8',
};

export function Card({
  variant = 'default',
  interactive = false,
  padding = 'md',
  className,
  children,
  ...props
}: CardProps) {
  return (
    <div
      className={cn(
        'rounded-2xl transition-all duration-150',
        CARD_VARIANTS[variant],
        PADDING_CLASSES[padding],
        interactive && 'hover:border-[#38BFFF] hover:shadow-md hover:-translate-y-0.5',
        className,
      )}
      {...props}
    >
      {children}
    </div>
  );
}

export function CardHeader({ className, ...props }: React.HTMLAttributes<HTMLDivElement>) {
  return <div className={cn('flex items-start justify-between gap-4 mb-4', className)} {...props} />;
}

export function CardTitle({ className, ...props }: React.HTMLAttributes<HTMLHeadingElement>) {
  return <h3 className={cn('text-lg font-bold text-[#F1F5FF] leading-snug', className)} {...props} />;
}

export function CardDescription({ className, ...props }: React.HTMLAttributes<HTMLParagraphElement>) {
  return <p className={cn('text-sm text-[#B6C5E0] mt-0.5', className)} {...props} />;
}

export function CardContent({ className, ...props }: React.HTMLAttributes<HTMLDivElement>) {
  return <div className={cn('text-sm text-[#F1F5FF]', className)} {...props} />;
}

export function CardFooter({ className, ...props }: React.HTMLAttributes<HTMLDivElement>) {
  return <div className={cn('mt-5 pt-4 border-t border-[#162B54] flex items-center gap-3', className)} {...props} />;
}

export interface StatCardProps {
  label: string;
  value: string | number;
  hint?: string;
  icon?: React.ReactNode;
  variant?: CardVariant;
}

export function StatCard({ label, value, hint, icon, variant = 'default' }: StatCardProps) {
  return (
    <Card variant={variant} padding="md" className="flex items-start justify-between gap-4">
      <div className="min-w-0">
        <p className="text-xs font-bold uppercase tracking-wider text-[#B6C5E0]">{label}</p>
        <p className="mt-1.5 text-2xl font-extrabold text-[#F1F5FF] tabular-nums">{value}</p>
        {hint && <p className="mt-1 text-xs text-[#B6C5E0]">{hint}</p>}
      </div>
      {icon && (
        <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#102B61] text-[#38BFFF]">
          {icon}
        </div>
      )}
    </Card>
  );
}

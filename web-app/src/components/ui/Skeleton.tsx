import { cn } from '../../utilities/cn';

export function Skeleton({ className }: { className?: string }) {
  return <div className={cn('animate-pulse rounded-lg bg-[#102B61]/75', className)} />;
}

export function CardSkeleton({ lines = 3 }: { lines?: number }) {
  return (
    <div className="rounded-2xl border border-[#1E3A6E] bg-[#0D1730] p-6 space-y-3">
      <Skeleton className="h-5 w-1/3" />
      <Skeleton className="h-3.5 w-2/3" />
      <div className="pt-2 space-y-2">
        {Array.from({ length: lines }).map((_, idx) => (
          <Skeleton key={idx} className="h-3.5 w-full" />
        ))}
      </div>
    </div>
  );
}

export function TableSkeleton({ rows = 4, cols = 4 }: { rows?: number; cols?: number }) {
  return (
    <div className="rounded-2xl border border-[#1E3A6E] bg-[#0D1730] overflow-hidden">
      <div className="border-b border-[#162B54] bg-[#050817] px-5 py-3.5 grid gap-4" style={{ gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))` }}>
        {Array.from({ length: cols }).map((_, i) => (
          <Skeleton key={i} className="h-3.5 w-24" />
        ))}
      </div>
      <div className="divide-y divide-[#162B54]">
        {Array.from({ length: rows }).map((_, r) => (
          <div
            key={r}
            className="px-5 py-4 grid gap-4"
            style={{ gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))` }}
          >
            {Array.from({ length: cols }).map((_, c) => (
              <Skeleton key={c} className="h-4 w-full" />
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}

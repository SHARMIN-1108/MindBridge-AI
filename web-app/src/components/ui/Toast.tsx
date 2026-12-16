import { AlertCircle, CheckCircle2, Info, TriangleAlert, X } from 'lucide-react';
import { useToast } from '../../hooks/useToast';
import { ToastType } from '../../store/ToastContext';
import { cn } from '../../utilities/cn';

const TOAST_STYLES: Record<ToastType, { border: string; iconColor: string; Icon: typeof Info }> = {
  success: { border: 'border-l-emerald-600', iconColor: 'text-emerald-400', Icon: CheckCircle2 },
  error: { border: 'border-l-red-600', iconColor: 'text-red-400', Icon: AlertCircle },
  warning: { border: 'border-l-amber-500', iconColor: 'text-amber-600', Icon: TriangleAlert },
  info: { border: 'border-l-[#176B65]', iconColor: 'text-[#38BFFF]', Icon: Info },
};

export function ToastViewport() {
  const { toasts, dismissToast } = useToast();

  if (toasts.length === 0) return null;

  return (
    <div
      aria-live="polite"
      className="fixed bottom-5 right-5 z-50 flex w-full max-w-sm flex-col gap-2.5 px-4 sm:px-0 pointer-events-none"
    >
      {toasts.map((toast) => {
        const { border, iconColor, Icon } = TOAST_STYLES[toast.type];
        return (
          <div
            key={toast.id}
            className={cn(
              'pointer-events-auto flex items-start gap-3 rounded-xl border border-[#274A8A] border-l-4 bg-[#0D1730] p-4 shadow-lg mb-animate-toast',
              border,
            )}
          >
            <Icon className={cn('h-5 w-5 shrink-0 mt-0.5', iconColor)} />
            <div className="flex-1 min-w-0">
              <p className="text-sm font-bold text-[#F1F5FF]">{toast.title}</p>
              {toast.description && <p className="mt-0.5 text-xs text-[#B6C5E0]">{toast.description}</p>}
            </div>
            <button
              type="button"
              onClick={() => dismissToast(toast.id)}
              aria-label="Dismiss notification"
              className="rounded-md p-1 text-[#B6C5E0] hover:bg-[#050817] hover:text-[#F1F5FF] cursor-pointer"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        );
      })}
    </div>
  );
}

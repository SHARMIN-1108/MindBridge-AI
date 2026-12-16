import React from 'react';
import { cn } from '../../utilities/cn';

interface BaseFieldProps {
  label?: string;
  helperText?: string;
  error?: string;
  containerClassName?: string;
}

export interface InputProps extends React.InputHTMLAttributes<HTMLInputElement>, BaseFieldProps {
  leftIcon?: React.ReactNode;
  rightElement?: React.ReactNode;
}

export const Input = React.forwardRef<HTMLInputElement, InputProps>(
  ({ label, helperText, error, leftIcon, rightElement, containerClassName, className, id, ...props }, ref) => {
    const inputId = id || (label ? `mb-input-${label.toLowerCase().replace(/\s+/g, '-')}` : undefined);
    return (
      <div className={cn('flex flex-col gap-1.5', containerClassName)}>
        {label && (
          <label htmlFor={inputId} className="text-sm font-semibold text-[#F1F5FF]">
            {label}
          </label>
        )}
        <div className="relative flex items-center">
          {leftIcon && (
            <span className="pointer-events-none absolute left-3.5 text-[#B6C5E0]">{leftIcon}</span>
          )}
          <input
            ref={ref}
            id={inputId}
            className={cn(
              'h-11 w-full rounded-xl border bg-[#0D1730] text-sm text-[#F1F5FF] placeholder:text-[#8EA3C7]',
              'transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-[#38BFFF]/25',
              error
                ? 'border-red-500 focus:border-red-600'
                : 'border-[#274A8A] focus:border-[#38BFFF]',
              leftIcon ? 'pl-10' : 'px-3.5',
              rightElement ? 'pr-10' : 'pr-3.5',
              'disabled:bg-[#050817] disabled:cursor-not-allowed',
              className,
            )}
            {...props}
          />
          {rightElement && <span className="absolute right-3 flex items-center">{rightElement}</span>}
        </div>
        {error ? (
          <p className="text-xs font-medium text-red-400">{error}</p>
        ) : helperText ? (
          <p className="text-xs text-[#B6C5E0]">{helperText}</p>
        ) : null}
      </div>
    );
  },
);
Input.displayName = 'Input';

export interface TextareaProps extends React.TextareaHTMLAttributes<HTMLTextAreaElement>, BaseFieldProps {}

export const Textarea = React.forwardRef<HTMLTextAreaElement, TextareaProps>(
  ({ label, helperText, error, containerClassName, className, id, rows = 3, ...props }, ref) => {
    const inputId = id || (label ? `mb-textarea-${label.toLowerCase().replace(/\s+/g, '-')}` : undefined);
    return (
      <div className={cn('flex flex-col gap-1.5', containerClassName)}>
        {label && (
          <label htmlFor={inputId} className="text-sm font-semibold text-[#F1F5FF]">
            {label}
          </label>
        )}
        <textarea
          ref={ref}
          id={inputId}
          rows={rows}
          className={cn(
            'w-full rounded-xl border bg-[#0D1730] px-3.5 py-2.5 text-sm text-[#F1F5FF] placeholder:text-[#8EA3C7]',
            'transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-[#38BFFF]/25',
            error ? 'border-red-500 focus:border-red-600' : 'border-[#274A8A] focus:border-[#38BFFF]',
            className,
          )}
          {...props}
        />
        {error ? (
          <p className="text-xs font-medium text-red-400">{error}</p>
        ) : helperText ? (
          <p className="text-xs text-[#B6C5E0]">{helperText}</p>
        ) : null}
      </div>
    );
  },
);
Textarea.displayName = 'Textarea';

export interface SelectProps extends React.SelectHTMLAttributes<HTMLSelectElement>, BaseFieldProps {}

export const Select = React.forwardRef<HTMLSelectElement, SelectProps>(
  ({ label, helperText, error, containerClassName, className, id, children, ...props }, ref) => {
    const inputId = id || (label ? `mb-select-${label.toLowerCase().replace(/\s+/g, '-')}` : undefined);
    return (
      <div className={cn('flex flex-col gap-1.5', containerClassName)}>
        {label && (
          <label htmlFor={inputId} className="text-sm font-semibold text-[#F1F5FF]">
            {label}
          </label>
        )}
        <select
          ref={ref}
          id={inputId}
          className={cn(
            'h-11 w-full rounded-xl border bg-[#0D1730] px-3.5 text-sm text-[#F1F5FF]',
            'transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-[#38BFFF]/25',
            error ? 'border-red-500 focus:border-red-600' : 'border-[#274A8A] focus:border-[#38BFFF]',
            className,
          )}
          {...props}
        >
          {children}
        </select>
        {error ? (
          <p className="text-xs font-medium text-red-400">{error}</p>
        ) : helperText ? (
          <p className="text-xs text-[#B6C5E0]">{helperText}</p>
        ) : null}
      </div>
    );
  },
);
Select.displayName = 'Select';

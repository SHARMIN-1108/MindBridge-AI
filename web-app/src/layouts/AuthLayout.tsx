import React from 'react';
import { Link } from 'react-router-dom';
import { HeartHandshake, ShieldCheck, Sparkles } from 'lucide-react';

export interface AuthLayoutProps {
  title: string;
  subtitle: string;
  children: React.ReactNode;
}

export function AuthLayout({ title, subtitle, children }: AuthLayoutProps) {
  return (
    <div className="min-h-screen grid grid-cols-1 lg:grid-cols-2 bg-[#050817]">
      {/* Left Brand Panel (Desktop) */}
      <div className="hidden lg:flex flex-col justify-between bg-[#0A1022] text-white p-12">
        <Link to="/" className="flex items-center gap-3">
          <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#147BFF]">
            <HeartHandshake className="h-6 w-6 text-white" />
          </span>
          <span className="text-xl font-extrabold tracking-tight">MindBridge</span>
        </Link>

        <div className="max-w-md space-y-5">
          <span className="inline-flex items-center gap-2 rounded-full bg-[#0D1730]/10 px-3.5 py-1 text-xs font-bold text-[#A5EFFF]">
            <Sparkles className="h-3.5 w-3.5" />
            <span>Thoughtful Memory Care</span>
          </span>
          <h1 className="text-4xl font-extrabold leading-tight">
            Calm routines, gentle reminders, and connected care.
          </h1>
          <p className="text-sm text-[#D1ECE6] leading-relaxed">
            Designed with high-contrast clarity for patients and real-time visibility for family members and caregivers.
          </p>
        </div>

        <div className="flex items-center gap-2.5 text-xs text-[#A5EFFF]">
          <ShieldCheck className="h-4 w-4 shrink-0" />
          <span>Role-isolated access connected to your MindBridge server</span>
        </div>
      </div>

      {/* Right Form Panel */}
      <div className="flex flex-col justify-center items-center p-6 sm:p-10">
        <div className="w-full max-w-md">
          <Link to="/" className="lg:hidden flex items-center gap-2.5 mb-8">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#147BFF] text-white">
              <HeartHandshake className="h-5 w-5" />
            </span>
            <span className="text-lg font-extrabold text-[#F1F5FF]">MindBridge</span>
          </Link>

          <div className="rounded-2xl border border-[#1E3A6E] bg-[#0D1730] p-7 sm:p-8 shadow-sm mb-animate-slide-up">
            <h2 className="text-2xl font-extrabold text-[#F1F5FF]">{title}</h2>
            <p className="mt-1.5 text-sm text-[#B6C5E0]">{subtitle}</p>
            <div className="mt-6">{children}</div>
          </div>
        </div>
      </div>
    </div>
  );
}

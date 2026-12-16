import { Link } from 'react-router-dom';
import { ArrowRight, Bot, CalendarCheck, HeartHandshake, LayoutGrid, ShieldCheck } from 'lucide-react';
import { Badge, Button, Card } from '../components/ui';

export function WelcomePage() {
  return (
    <div className="min-h-screen bg-[#050817] flex flex-col justify-between p-4 sm:p-8">
      <header className="max-w-6xl w-full mx-auto flex items-center justify-between py-2">
        <div className="flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#102B61] border border-[#38BFFF]/40 text-[#A5EFFF]">
            <HeartHandshake className="h-5 w-5" />
          </span>
          <span className="text-lg font-extrabold text-[#F1F5FF]">MindBridge AI</span>
        </div>

        <div className="flex items-center gap-2.5">
          <Link to="/design-system">
            <Button variant="ghost" size="sm" leftIcon={<LayoutGrid className="h-4 w-4" />}>
              UI Kit
            </Button>
          </Link>
          <Link to="/login">
            <Button variant="outline" size="sm">
              Sign In
            </Button>
          </Link>
        </div>
      </header>

      <main className="max-w-6xl w-full mx-auto my-8 grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
        <div className="lg:col-span-7 space-y-6 mb-animate-slide-up">
          <Badge variant="mint" className="px-3 py-1 text-xs">
            MindBridge AI • Memory Care
          </Badge>

          <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight text-[#F1F5FF] leading-[1.12]">
            Your memories matter.
          </h1>

          <p className="text-base sm:text-lg text-[#B6C5E0] max-w-2xl leading-relaxed">
            A supportive companion for everyday routines, memories, and meaningful moments.
          </p>

          <div className="flex flex-col sm:flex-row sm:items-center gap-3 pt-1 max-w-md sm:max-w-none">
            <Link to="/register">
              <Button size="lg" rightIcon={<ArrowRight className="h-4 w-4" />}>
                Get Started
              </Button>
            </Link>
            <Link to="/login">
              <Button variant="secondary" size="lg">
                I already have an account
              </Button>
            </Link>
          </div>
        </div>

        <div className="lg:col-span-5 grid grid-cols-1 gap-4">
          <Card variant="default" padding="md" className="flex items-start gap-4">
            <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#102B61] text-[#38BFFF]">
              <Bot className="h-5 w-5" />
            </span>
            <div>
              <h2 className="font-bold text-[#F1F5FF]">AI Companion</h2>
              <p className="mt-1 text-sm text-[#B6C5E0]">
                Gentle conversations, daily reminders, and memory support.
              </p>
            </div>
          </Card>

          <Card variant="mint" padding="md" className="flex items-start gap-4">
            <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#147BFF] text-white">
              <CalendarCheck className="h-5 w-5" />
            </span>
            <div>
              <h2 className="font-bold text-[#F1F5FF]">Memory Journey &amp; Routines</h2>
              <p className="mt-1 text-sm text-[#B6C5E0]">
                Daily schedules, family photo albums, voice memories, and brain games.
              </p>
            </div>
          </Card>

          <Card variant="default" padding="md" className="flex items-start gap-4">
            <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#102B61] text-[#38BFFF]">
              <ShieldCheck className="h-5 w-5" />
            </span>
            <div>
              <h2 className="font-bold text-[#F1F5FF]">Connected Caregivers</h2>
              <p className="mt-1 text-sm text-[#B6C5E0]">
                Approved family &amp; caregivers stay in sync with medications and check-ins.
              </p>
            </div>
          </Card>
        </div>
      </main>

      <footer className="max-w-6xl w-full mx-auto py-3 text-xs text-[#8EA3C7] flex flex-wrap items-center justify-between gap-2">
        <span className="inline-flex items-center gap-1.5 text-[#A5EFFF]">
          <ShieldCheck className="h-3.5 w-3.5" />
          <span>Your personal memories and data stay private.</span>
        </span>
        <span>MindBridge AI</span>
      </footer>
    </div>
  );
}

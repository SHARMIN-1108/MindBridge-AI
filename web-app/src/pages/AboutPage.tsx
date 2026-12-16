import { HeartHandshake, ShieldCheck } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Badge, Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui';

export function AboutPage() {
  return (
    <div className="space-y-6 max-w-3xl">
      <PageHeader title="About MindBridge" subtitle="Memory care companion for patients, families, and caregivers." />

      <Card>
        <CardHeader>
          <div className="flex items-center gap-3">
            <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#0A1022] text-white">
              <HeartHandshake className="h-6 w-6" />
            </span>
            <div>
              <CardTitle>MindBridge Web Application</CardTitle>
              <CardDescription>Synced with the MindBridge PHP &amp; MySQL backend</CardDescription>
            </div>
          </div>
          <Badge variant="mint">v1.0.0</Badge>
        </CardHeader>
        <CardContent className="space-y-3 text-sm text-[#F1F5FF] leading-relaxed">
          <p>
            MindBridge helps patients maintain gentle daily routines, preserve cherished memories, play cognitive games, and stay connected with loved ones and caregivers.
          </p>
          <div className="flex items-center gap-2 text-xs text-[#B6C5E0] pt-2">
            <ShieldCheck className="h-4 w-4 text-[#38BFFF]" />
            <span>Note: Offline on-device LLM inference (LiteRT-LM) runs on the Android app; the web app uses the MindBridge server Companion API.</span>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

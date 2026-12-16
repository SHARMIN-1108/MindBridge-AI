import { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  MessageCircle,
  Mic,
  Pause,
  Repeat,
  Send,
  Square,
  Trash2,
  Volume2,
} from 'lucide-react';
import { Button, Card, CardSkeleton } from '../components/ui';
import { useAuth } from '../hooks/useAuth';
import { useToast } from '../hooks/useToast';
import { ApiError, companionService, memoriesService, wellbeingService } from '../services';

interface ChatMessage {
  id: string;
  text: string;
  isUser: boolean;
}

const MOOD_CARDS = [
  { emoji: '😊', label: 'Feeling Good', prompt: 'I am feeling good today!' },
  { emoji: '😌', label: 'Calm & Peaceful', prompt: 'I feel calm and peaceful today.' },
  { emoji: '😐', label: 'Just Okay', prompt: 'I am feeling just okay today.' },
  { emoji: '🥱', label: 'A Bit Tired', prompt: 'I am feeling a bit tired.' },
  { emoji: '😔', label: 'Feeling Lonely', prompt: 'I am feeling a bit lonely.' },
  { emoji: '😣', label: 'Worried', prompt: 'I feel a little anxious or worried.' },
];

const ACTION_TILES = [
  { emoji: '🌻', label: 'Talk about my day', prompt: 'Can we talk about my day today?' },
  { emoji: '🧠', label: 'Help me remember', prompt: 'Can you share one of my favorite memories?' },
  { emoji: '😊', label: 'I feel lonely', prompt: 'I am feeling lonely and would love some company.' },
  { emoji: '📅', label: "Today's schedule", prompt: 'What is my schedule or routine for today?' },
  { emoji: '💊', label: 'My medications', prompt: 'What medications do I have scheduled?' },
  { emoji: '🗓️', label: 'Appointments', prompt: 'Do I have any upcoming appointments or reminders?' },
];

const FUN_ACTIVITIES = [
  { emoji: '🧩', label: 'Trivia Question', prompt: 'Let us play a simple, fun trivia game!' },
  { emoji: '🔤', label: 'Word Game', prompt: 'Let us play a gentle word game together!' },
];

function getGreeting(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 17) return 'Good afternoon';
  return 'Good evening';
}

function CompanionOrb({ listening, onClick }: { listening: boolean; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-label="Tap to talk to your companion"
      className="group relative flex h-44 w-44 items-center justify-center rounded-3xl border border-[#38BFFF]/45 bg-[#0A1022] shadow-[0_0_35px_rgba(20,123,255,0.22)] hover:border-[#38BFFF] transition cursor-pointer"
    >
      <div
        className={`relative h-32 w-32 rounded-full flex items-center justify-center transition-transform duration-300 group-hover:scale-105 ${
          listening ? 'scale-105 ring-4 ring-[#38BFFF]/60' : ''
        }`}
        style={{
          background:
            'radial-gradient(circle at 32% 28%, #FFFFFF 0%, #A5EFFF 22%, #72D8CB 48%, #C4B5FD 76%, #60A5FA 100%)',
          boxShadow: '0 0 32px rgba(114, 216, 203, 0.35), inset -8px -10px 18px rgba(16, 43, 97, 0.28)',
        }}
      >
        <div className="flex flex-col items-center gap-1.5 mt-2">
          <div className="flex items-center gap-5">
            <span className="h-3.5 w-3.5 rounded-full bg-[#0F172A] relative flex items-center justify-center">
              <span className="h-1.5 w-1.5 rounded-full bg-white -translate-x-0.5 -translate-y-0.5" />
            </span>
            <span className="h-3.5 w-3.5 rounded-full bg-[#0F172A] relative flex items-center justify-center">
              <span className="h-1.5 w-1.5 rounded-full bg-white -translate-x-0.5 -translate-y-0.5" />
            </span>
          </div>
          <svg width="26" height="12" viewBox="0 0 26 12" fill="none" aria-hidden="true">
            <path
              d="M4 3C7.5 9 18.5 9 22 3"
              stroke="#0F172A"
              strokeWidth="2.4"
              strokeLinecap="round"
            />
          </svg>
        </div>
      </div>
    </button>
  );
}

export function CompanionPage({ historyMode = false }: { historyMode?: boolean }) {
  const { user } = useAuth();
  const { showToast } = useToast();
  const inputRef = useRef<HTMLInputElement | null>(null);
  const bottomRef = useRef<HTMLDivElement | null>(null);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [albumCount, setAlbumCount] = useState<number>(0);
  const [favoriteMusic, setFavoriteMusic] = useState<string>('Familiar songs');

  const [input, setInput] = useState('');
  const [showChatBox, setShowChatBox] = useState(historyMode);
  const [sending, setSending] = useState(false);
  const [failedPrompt, setFailedPrompt] = useState<string | null>(null);
  const [historySearch, setHistorySearch] = useState('');
  const [listening, setListening] = useState(false);
  const [isPaused, setIsPaused] = useState(false);

  const speechSupported =
    typeof window !== 'undefined' &&
    ('SpeechRecognition' in window || 'webkitSpeechRecognition' in window);
  const ttsSupported = typeof window !== 'undefined' && 'speechSynthesis' in window;

  const firstName = user?.name?.split(' ')[0] || 'Friend';
  const defaultGreeting = `${getGreeting()}, ${firstName}. Would you like to talk, hear something cheerful, or look at what you have planned for today?`;

  const latestCompanionMessage =
    [...messages].reverse().find((m) => !m.isUser)?.text || defaultGreeting;

  const speakText = useCallback(
    (text: string) => {
      if (!ttsSupported || !text) return;
      try {
        window.speechSynthesis.cancel();
        const utterance = new SpeechSynthesisUtterance(text);
        utterance.lang = 'en-US';
        utterance.rate = 0.95;
        setIsPaused(false);
        window.speechSynthesis.speak(utterance);
      } catch {
        // Ignore browser TTS errors gracefully
      }
    },
    [ttsSupported],
  );

  const handlePauseResume = () => {
    if (!ttsSupported) return;
    if (window.speechSynthesis.paused) {
      window.speechSynthesis.resume();
      setIsPaused(false);
    } else if (window.speechSynthesis.speaking) {
      window.speechSynthesis.pause();
      setIsPaused(true);
    }
  };

  const handleStopVoice = () => {
    if (!ttsSupported) return;
    window.speechSynthesis.cancel();
    setIsPaused(false);
  };

  const loadCompanion = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [compRes, albumRes, prefRes] = await Promise.all([
        companionService.getCompanionState(),
        memoriesService.getPhotos().catch(() => ({ photos: [] })),
        wellbeingService.getPreferences().catch(() => ({ preferences: null })),
      ]);

      const cPayload = compRes as unknown as { messages?: ChatMessage[] };
      setMessages(Array.isArray(cPayload.messages) ? cPayload.messages : []);

      const aPayload = albumRes as unknown as { photos?: unknown[] };
      setAlbumCount(Array.isArray(aPayload.photos) ? aPayload.photos.length : 0);

      const pPayload = prefRes as unknown as { preferences?: { favorite_music?: string } | null };
      if (pPayload.preferences?.favorite_music) {
        setFavoriteMusic(pPayload.preferences.favorite_music);
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load AI Companion.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCompanion();
  }, [loadCompanion]);

  useEffect(() => {
    if (showChatBox) {
      bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, showChatBox]);

  const sendMessage = async (textToSend: string) => {
    const trimmed = textToSend.trim();
    if (!trimmed || sending) return;

    setFailedPrompt(null);
    setShowChatBox(true);
    const optimisticId = `temp-${Date.now()}`;
    setMessages((prev) => [...prev, { id: optimisticId, text: trimmed, isUser: true }]);
    setInput('');
    setSending(true);

    try {
      const res = (await companionService.sendCompanionMessage({ message: trimmed })) as unknown as {
        id?: string;
        reply?: string;
      };
      const replyText = res.reply || 'I am right here with you.';
      setMessages((prev) => [
        ...prev,
        { id: res.id ? `a_${res.id}` : `reply-${Date.now()}`, text: replyText, isUser: false },
      ]);
      speakText(replyText);
    } catch (err) {
      setFailedPrompt(trimmed);
      showToast({
        type: 'error',
        title: 'Message Not Sent',
        description: err instanceof ApiError ? err.message : 'Could not reach AI Companion.',
      });
    } finally {
      setSending(false);
    }
  };

  const handleVoiceInput = () => {
    if (!speechSupported) {
      setShowChatBox(true);
      inputRef.current?.focus();
      showToast({
        type: 'info',
        title: 'Type Your Message',
        description: 'Voice recognition is unavailable in this browser. You can type below.',
      });
      return;
    }
    if (listening) return;

    const SpeechRec =
      (window as unknown as { SpeechRecognition?: new () => unknown; webkitSpeechRecognition?: new () => unknown })
        .SpeechRecognition ||
      (window as unknown as { webkitSpeechRecognition?: new () => unknown }).webkitSpeechRecognition;

    if (!SpeechRec) return;

    const recognition = new SpeechRec() as {
      lang: string;
      interimResults: boolean;
      maxAlternatives: number;
      onstart?: () => void;
      onend?: () => void;
      onerror?: () => void;
      onresult?: (event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void;
      start: () => void;
    };

    recognition.lang = 'en-US';
    recognition.interimResults = false;
    recognition.maxAlternatives = 1;
    recognition.onstart = () => setListening(true);
    recognition.onend = () => setListening(false);
    recognition.onerror = () => {
      setListening(false);
      showToast({ type: 'warning', title: 'Voice Input Unavailable', description: 'Please type your message in English.' });
    };
    recognition.onresult = (event) => {
      const transcript = event.results[0]?.[0]?.transcript || '';
      if (transcript) {
        sendMessage(transcript);
      }
    };
    recognition.start();
  };

  const handleClearView = () => {
    handleStopVoice();
    setMessages([{ id: 'reset-1', text: defaultGreeting, isUser: false }]);
    showToast({ type: 'info', title: 'Conversation Cleared' });
  };

  if (historyMode) {
    return (
      <div className="space-y-6 max-w-4xl mx-auto">
        <div className="flex items-center justify-between gap-3">
          <Link to="/companion">
            <Button variant="outline" size="sm" leftIcon={<ArrowLeft className="h-4 w-4" />}>
              Back to Companion
            </Button>
          </Link>
          <span className="text-xs font-bold text-[#38BFFF]">Conversation History</span>
        </div>

        <Card>
          <div className="space-y-4">
            <input
              type="text"
              value={historySearch}
              onChange={(e) => setHistorySearch(e.target.value)}
              placeholder="Search past conversations..."
              className="w-full h-11 rounded-xl border border-[#274A8A] bg-[#0A1022] px-4 text-sm text-[#F1F5FF] placeholder:text-[#8EA3C7] focus:outline-none focus:border-[#38BFFF]"
            />
            {loading ? (
              <CardSkeleton lines={5} />
            ) : messages.length === 0 ? (
              <p className="text-sm text-[#B6C5E0] text-center py-8">No conversation history yet.</p>
            ) : (
              <div className="space-y-3 max-h-[65vh] overflow-y-auto pr-1">
                {messages
                  .filter((m) =>
                    !historySearch.trim() ? true : m.text.toLowerCase().includes(historySearch.trim().toLowerCase()),
                  )
                  .map((msg) => (
                    <div key={msg.id} className={`flex ${msg.isUser ? 'justify-end' : 'justify-start'}`}>
                      <div
                        className={`max-w-[82%] rounded-2xl px-4 py-3 text-sm leading-relaxed whitespace-pre-line ${
                          msg.isUser
                            ? 'bg-[#147BFF] text-white rounded-br-xs'
                            : 'bg-[#111F3D] text-[#F1F5FF] border border-[#1E3A6E] rounded-bl-xs'
                        }`}
                      >
                        {msg.text}
                      </div>
                    </div>
                  ))}
              </div>
            )}
          </div>
        </Card>
      </div>
    );
  }

  return (
    <div className="max-w-3xl mx-auto space-y-6 pb-8">
      {/* Top Bar matching Android CompanionScreen */}
      <div className="flex items-center justify-between gap-3">
        <Link to="/home" className="inline-flex items-center gap-2 text-sm font-semibold text-[#B6C5E0] hover:text-[#F1F5FF]">
          <ArrowLeft className="h-5 w-5" />
          <span className="hidden sm:inline">Back</span>
        </Link>

        <Link
          to="/companion/history"
          className="inline-flex items-center gap-2 rounded-full border border-[#38BFFF]/40 bg-[#102B61] px-4 py-2 text-xs font-bold text-[#F1F5FF] hover:bg-[#183B80] transition"
        >
          <span>History</span>
          <MessageCircle className="h-4 w-4 text-[#A5EFFF]" />
        </Link>
      </div>

      {/* Greeting Block */}
      <div className="space-y-1.5">
        <p className="text-sm font-bold text-[#38BFFF]">MindBridge AI</p>
        <h1 className="text-2xl sm:text-3xl font-extrabold text-[#F1F5FF]">
          {getGreeting()}, {firstName} 🌷
        </h1>
        <p className="text-sm text-[#B6C5E0]">
          Would you like to talk, hear something cheerful, or look at what you have planned for today?
        </p>
      </div>

      {error && (
        <Card className="border-red-800/60 bg-red-950/50">
          <div className="flex items-center justify-between gap-3 text-red-200 text-sm">
            <div className="flex items-center gap-2">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
            <Button variant="outline" size="sm" onClick={loadCompanion}>
              Retry
            </Button>
          </div>
        </Card>
      )}

      {/* Center Companion Orb */}
      <div className="flex flex-col items-center justify-center py-2 space-y-3">
        <CompanionOrb listening={listening} onClick={handleVoiceInput} />
        <div className="text-center">
          <p className="text-lg font-bold text-[#F1F5FF]">Your companion</p>
          <p className="text-xs text-[#8EA3C7]">{listening ? 'Listening...' : 'Tap to talk'}</p>
        </div>
      </div>

      {/* Companion Said Card + Voice Controls */}
      <div className="space-y-3">
        <div className="rounded-2xl border border-[#274A8A] bg-[#0D1730] p-5 space-y-3">
          <div className="flex items-center justify-between gap-3">
            <span className="text-xs font-bold text-[#B6C5E0]">💬 Companion said</span>
            <button
              type="button"
              onClick={() => speakText(latestCompanionMessage)}
              className="inline-flex items-center gap-1.5 text-xs font-bold text-[#38BFFF] hover:text-[#A5EFFF] cursor-pointer"
            >
              <span>Replay</span>
              <Volume2 className="h-3.5 w-3.5" />
            </button>
          </div>
          {loading ? (
            <CardSkeleton lines={2} />
          ) : (
            <p className="text-sm sm:text-base text-[#F1F5FF] leading-relaxed whitespace-pre-line">
              {sending ? 'MindBridge Companion is thinking...' : latestCompanionMessage}
            </p>
          )}
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => speakText(latestCompanionMessage)}
            leftIcon={<Repeat className="h-3.5 w-3.5 text-amber-400" />}
          >
            Repeat
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={handlePauseResume}
            leftIcon={<Pause className="h-3.5 w-3.5 text-amber-400" />}
          >
            {isPaused ? 'Resume Voice' : 'Pause Voice'}
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={handleStopVoice}
            leftIcon={<Square className="h-3.5 w-3.5 text-amber-400" />}
          >
            Stop
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={handleClearView}
            aria-label="Clear conversation view"
            leftIcon={<Trash2 className="h-3.5 w-3.5 text-[#B6C5E0]" />}
          >
            Clear
          </Button>
        </div>
      </div>

      {/* Let's talk Card */}
      <div className="rounded-2xl border border-[#274A8A] bg-[#0D1730] p-5 space-y-4">
        <div>
          <h2 className="text-lg font-bold text-[#F1F5FF]">Let&apos;s talk 💭</h2>
          <p className="text-xs text-[#B6C5E0] mt-0.5">How are you feeling today?</p>
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          {MOOD_CARDS.map((m) => (
            <button
              key={m.label}
              type="button"
              onClick={() => sendMessage(m.prompt)}
              className="flex items-center gap-2.5 rounded-xl border border-[#1E3A6E] bg-[#111F3D] px-3.5 py-3 text-left text-xs sm:text-sm font-semibold text-[#F1F5FF] hover:border-[#38BFFF] hover:bg-[#102B61] transition cursor-pointer"
            >
              <span className="text-lg shrink-0">{m.emoji}</span>
              <span>{m.label}</span>
            </button>
          ))}
        </div>

        <button
          type="button"
          onClick={handleVoiceInput}
          className="w-full flex items-center justify-center gap-2 rounded-xl border border-[#1E3A6E] bg-[#0A1022] py-3 text-sm font-bold text-[#F1F5FF] hover:border-[#38BFFF] hover:bg-[#102B61] transition cursor-pointer"
        >
          <Mic className="h-4 w-4 text-[#A5EFFF]" />
          <span>{listening ? 'Listening...' : 'Answer with your voice'}</span>
        </button>
      </div>

      {/* Talk to me / Chat with me 2-column action cards */}
      <div className="grid grid-cols-2 gap-3.5">
        <button
          type="button"
          onClick={handleVoiceInput}
          className="rounded-2xl border border-[#274A8A] bg-[#0D1730] p-5 text-center hover:border-[#38BFFF] hover:bg-[#111F3D] transition cursor-pointer"
        >
          <div className="text-2xl mb-2">🎤</div>
          <p className="text-sm font-bold text-[#F1F5FF]">Talk to me</p>
          <p className="text-xs text-[#8EA3C7] mt-0.5">Tap to talk</p>
        </button>

        <button
          type="button"
          onClick={() => {
            setShowChatBox(true);
            window.setTimeout(() => inputRef.current?.focus(), 60);
          }}
          className="rounded-2xl border border-[#274A8A] bg-[#0D1730] p-5 text-center hover:border-[#38BFFF] hover:bg-[#111F3D] transition cursor-pointer"
        >
          <div className="text-2xl mb-2">💭</div>
          <p className="text-sm font-bold text-[#F1F5FF]">Chat with me</p>
          <p className="text-xs text-[#8EA3C7] mt-0.5">Type a message</p>
        </button>
      </div>

      {/* Expandable Chat Thread & Composer */}
      {showChatBox && (
        <div className="rounded-2xl border border-[#274A8A] bg-[#0D1730] p-4 space-y-3">
          <div className="max-h-72 overflow-y-auto space-y-3 pr-1">
            {messages.map((msg) => (
              <div key={msg.id} className={`flex ${msg.isUser ? 'justify-end' : 'justify-start'}`}>
                <div
                  className={`max-w-[85%] rounded-2xl px-4 py-2.5 text-sm leading-relaxed whitespace-pre-line ${
                    msg.isUser
                      ? 'bg-[#147BFF] text-white rounded-br-xs'
                      : 'bg-[#111F3D] text-[#F1F5FF] border border-[#1E3A6E] rounded-bl-xs'
                  }`}
                >
                  {msg.text}
                </div>
              </div>
            ))}
            {sending && (
              <div className="text-xs font-semibold text-[#8EA3C7] animate-pulse">
                MindBridge Companion is thinking...
              </div>
            )}
            {failedPrompt && !sending && (
              <div className="flex items-center justify-between gap-3 rounded-xl border border-red-800/60 bg-red-950/50 px-3 py-2 text-xs text-red-200">
                <span>Failed to send: &ldquo;{failedPrompt}&rdquo;</span>
                <Button size="sm" variant="outline" onClick={() => sendMessage(failedPrompt)}>
                  Retry
                </Button>
              </div>
            )}
            <div ref={bottomRef} />
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              sendMessage(input);
            }}
            className="flex items-center gap-2 pt-2 border-t border-[#162B54]"
          >
            <input
              ref={inputRef}
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Type your message in English..."
              className="flex-1 h-11 rounded-xl border border-[#274A8A] bg-[#0A1022] px-4 text-sm text-[#F1F5FF] placeholder:text-[#8EA3C7] focus:outline-none focus:border-[#38BFFF]"
            />
            <Button type="submit" loading={sending} leftIcon={<Send className="h-4 w-4" />}>
              Send
            </Button>
          </form>
        </div>
      )}

      {/* Suggested for you */}
      <div className="space-y-3">
        <h2 className="text-base font-bold text-[#F1F5FF]">Suggested for you ✨</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <Link
            to="/memories/album"
            className="rounded-2xl border border-[#1E3A6E] bg-[#0D1730] p-4 hover:border-[#38BFFF] transition"
          >
            <div className="text-xl mb-1.5">📸</div>
            <p className="text-sm font-bold text-[#F1F5FF]">Family Album</p>
            <p className="text-xs text-[#8EA3C7] mt-0.5">{albumCount} saved photos</p>
          </Link>

          <Link
            to="/preferences"
            className="rounded-2xl border border-[#1E3A6E] bg-[#0D1730] p-4 hover:border-[#38BFFF] transition"
          >
            <div className="text-xl mb-1.5">🎵</div>
            <p className="text-sm font-bold text-[#F1F5FF]">Favorite Music</p>
            <p className="text-xs text-[#8EA3C7] mt-0.5 truncate">{favoriteMusic}</p>
          </Link>
        </div>
      </div>

      {/* What would you like to do? */}
      <div className="space-y-3">
        <h2 className="text-base font-bold text-[#F1F5FF]">What would you like to do?</h2>
        <div className="grid grid-cols-2 gap-2.5">
          {ACTION_TILES.map((tile) => (
            <button
              key={tile.label}
              type="button"
              onClick={() => sendMessage(tile.prompt)}
              className="flex items-center gap-2.5 rounded-2xl border border-[#1E3A6E] bg-[#0D1730] px-4 py-3.5 text-left text-xs sm:text-sm font-semibold text-[#F1F5FF] hover:border-[#38BFFF] hover:bg-[#111F3D] transition cursor-pointer"
            >
              <span className="text-lg shrink-0">{tile.emoji}</span>
              <span>{tile.label}</span>
            </button>
          ))}
        </div>
      </div>

      {/* Fun activities */}
      <div className="space-y-3">
        <h2 className="text-base font-bold text-[#F1F5FF]">Fun activities ✨</h2>
        <div className="grid grid-cols-2 gap-2.5">
          {FUN_ACTIVITIES.map((act) => (
            <button
              key={act.label}
              type="button"
              onClick={() => sendMessage(act.prompt)}
              className="flex items-center gap-2.5 rounded-2xl border border-[#1E3A6E] bg-[#0D1730] px-4 py-3.5 text-left text-xs sm:text-sm font-semibold text-[#F1F5FF] hover:border-[#38BFFF] hover:bg-[#111F3D] transition cursor-pointer"
            >
              <span className="text-lg shrink-0">{act.emoji}</span>
              <span>{act.label}</span>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Eye, Gamepad2, Grid, Puzzle, RotateCcw, Trophy } from 'lucide-react';
import { PageHeader } from '../components/PageHeader';
import { Badge, Button, Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui';
import { useToast } from '../hooks/useToast';
import { ApiError, wellbeingService } from '../services';

type GameKind = '1' | '2' | '3';
type Difficulty = 'easy' | 'medium';

interface Tile {
  uid: number;
  symbol: string;
  flipped: boolean;
  matched: boolean;
}

const MATCH_SYMBOLS = ['🌻', '🍎', '⭐', '🚗', '⚽', '🌙', '🎈', '🐱'];
const ALL_OBJECTS = ['☕', '🍎', '🔑', '🌻', '📚', '🎨'];
const PATTERN_SHAPES_EASY = ['🟦', '🔴'];
const PATTERN_SHAPES_MEDIUM = ['🟦', '🔴', '⭐', '🟢'];

function shuffle<T>(arr: T[]): T[] {
  const copy = [...arr];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

function createMatchDeck(level: number, difficulty: Difficulty): { tiles: Tile[]; pairCount: number } {
  const pairCount = difficulty === 'medium' ? Math.min(3 + level, 6) : Math.min(1 + level, 4);
  const chosen = MATCH_SYMBOLS.slice(0, pairCount);
  const doubled = shuffle([...chosen, ...chosen]);
  return {
    pairCount,
    tiles: doubled.map((symbol, idx) => ({
      uid: idx,
      symbol,
      flipped: false,
      matched: false,
    })),
  };
}

function createObjectRound(level: number, difficulty: Difficulty) {
  const targetCount = difficulty === 'medium' ? Math.min(1 + level, 3) : 1;
  const targets = shuffle(ALL_OBJECTS).slice(0, targetCount);
  const extraCount = difficulty === 'medium' ? 3 : 2;
  const extras = shuffle(ALL_OBJECTS.filter((o) => !targets.includes(o))).slice(0, extraCount);
  const options = shuffle([...targets, ...extras]);
  const memorizeMs = difficulty === 'medium' ? 2200 : 3800;
  return { targets, options, memorizeMs };
}

function createPatternRound(level: number, difficulty: Difficulty) {
  const shapes = difficulty === 'medium' ? PATTERN_SHAPES_MEDIUM : PATTERN_SHAPES_EASY;
  const length = difficulty === 'medium' ? 3 + level * 2 : 2 + level * 2;
  const sequence = Array.from({ length }, (_, idx) => shapes[idx % shapes.length]);
  const correct = sequence[sequence.length - 1];
  const options =
    difficulty === 'medium' ? shuffle(shapes) : shuffle([...shapes, '⭐']);
  return { sequence, correct, options };
}

export function GamesPage() {
  const { showToast } = useToast();

  const [activeGame, setActiveGame] = useState<GameKind>('1');
  const [difficulty, setDifficulty] = useState<Difficulty>('easy');
  const [level, setLevel] = useState(1);
  const [startedAt, setStartedAt] = useState<number>(() => Date.now());
  const [savingScore, setSavingScore] = useState(false);
  const [savedThisRound, setSavedThisRound] = useState(false);

  // Game 1: Match the Pictures
  const initialMatch = createMatchDeck(1, 'easy');
  const [tiles, setTiles] = useState<Tile[]>(initialMatch.tiles);
  const [pairCount, setPairCount] = useState(initialMatch.pairCount);
  const [selectedTiles, setSelectedTiles] = useState<number[]>([]);
  const [moves, setMoves] = useState(0);
  const [matches, setMatches] = useState(0);

  // Game 2: Remember the Objects
  const [recallPhase, setRecallPhase] = useState<'memorize' | 'recall' | 'done'>('memorize');
  const [targetObjects, setTargetObjects] = useState<string[]>([]);
  const [objectOptions, setObjectOptions] = useState<string[]>([]);
  const [pickedObjects, setPickedObjects] = useState<string[]>([]);
  const [recallSuccess, setRecallSuccess] = useState<boolean | null>(null);
  const recallTimerRef = useRef<number | null>(null);

  // Game 3: Complete the Pattern
  const [patternSequence, setPatternSequence] = useState<string[]>([]);
  const [patternOptions, setPatternOptions] = useState<string[]>([]);
  const [correctPattern, setCorrectPattern] = useState<string>('');
  const [patternPicked, setPatternPicked] = useState<string | null>(null);
  const [patternSuccess, setPatternSuccess] = useState<boolean | null>(null);

  const clearRecallTimer = () => {
    if (recallTimerRef.current !== null) {
      window.clearTimeout(recallTimerRef.current);
      recallTimerRef.current = null;
    }
  };

  const startRound = (gameId: GameKind, nextLevel: number, nextDiff: Difficulty) => {
    clearRecallTimer();
    setActiveGame(gameId);
    setDifficulty(nextDiff);
    setLevel(nextLevel);
    setStartedAt(Date.now());
    setSavedThisRound(false);

    if (gameId === '1') {
      const deck = createMatchDeck(nextLevel, nextDiff);
      setTiles(deck.tiles);
      setPairCount(deck.pairCount);
      setSelectedTiles([]);
      setMoves(0);
      setMatches(0);
    } else if (gameId === '2') {
      const round = createObjectRound(nextLevel, nextDiff);
      setTargetObjects(round.targets);
      setObjectOptions(round.options);
      setPickedObjects([]);
      setRecallSuccess(null);
      setRecallPhase('memorize');
      recallTimerRef.current = window.setTimeout(() => {
        setRecallPhase('recall');
      }, round.memorizeMs);
    } else {
      const round = createPatternRound(nextLevel, nextDiff);
      setPatternSequence(round.sequence);
      setPatternOptions(round.options);
      setCorrectPattern(round.correct);
      setPatternPicked(null);
      setPatternSuccess(null);
    }
  };

  useEffect(() => () => clearRecallTimer(), []);

  // Game 1 pair check
  useEffect(() => {
    if (activeGame !== '1' || selectedTiles.length !== 2) return;
    const [firstIdx, secondIdx] = selectedTiles;
    const first = tiles[firstIdx];
    const second = tiles[secondIdx];

    if (first && second && first.symbol === second.symbol) {
      setTiles((prev) =>
        prev.map((t, idx) => (idx === firstIdx || idx === secondIdx ? { ...t, matched: true } : t)),
      );
      setMatches((m) => m + 1);
      setSelectedTiles([]);
    } else {
      const timer = window.setTimeout(() => {
        setTiles((prev) =>
          prev.map((t, idx) => (idx === firstIdx || idx === secondIdx ? { ...t, flipped: false } : t)),
        );
        setSelectedTiles([]);
      }, 750);
      return () => window.clearTimeout(timer);
    }
  }, [activeGame, selectedTiles, tiles]);

  const isGame1Won = activeGame === '1' && matches === pairCount && pairCount > 0;
  const isGame2Won = activeGame === '2' && recallSuccess === true;
  const isGame3Won = activeGame === '3' && patternSuccess === true;
  const isRoundWon = isGame1Won || isGame2Won || isGame3Won;

  const computedScore =
    activeGame === '1'
      ? Math.max(20, 100 + level * 15 - moves * 4)
      : 20 * level + (difficulty === 'medium' ? 15 : 0);

  useEffect(() => {
    if (!isRoundWon || savedThisRound) return;
    setSavedThisRound(true);
    const durationSeconds = Math.max(1, Math.round((Date.now() - startedAt) / 1000));
    const meta =
      activeGame === '1'
        ? { id: 'match_pictures', title: 'Match the Pictures' }
        : activeGame === '2'
          ? { id: 'remember_objects', title: 'Remember the Objects' }
          : { id: 'complete_pattern', title: 'Complete the Pattern' };

    setSavingScore(true);
    wellbeingService
      .saveGameScore({
        game_id: meta.id,
        game_title: meta.title,
        score: computedScore,
        level_reached: level,
        duration_seconds: durationSeconds,
      })
      .then(() => {
        showToast({
          type: 'success',
          title: 'Level Completed!',
          description: `${meta.title} score ${computedScore} saved to Progress.`,
        });
      })
      .catch((err) => {
        showToast({
          type: 'error',
          title: 'Score Not Saved',
          description: err instanceof ApiError ? err.message : 'Could not save game score.',
        });
      })
      .finally(() => setSavingScore(false));
  }, [isRoundWon, savedThisRound, startedAt, activeGame, computedScore, level, showToast]);

  const handleTileClick = (index: number) => {
    if (selectedTiles.length >= 2) return;
    const tile = tiles[index];
    if (!tile || tile.flipped || tile.matched) return;
    setTiles((prev) => prev.map((t, idx) => (idx === index ? { ...t, flipped: true } : t)));
    setSelectedTiles((prev) => {
      const next = [...prev, index];
      if (next.length === 2) setMoves((m) => m + 1);
      return next;
    });
  };

  const handleObjectPick = (obj: string) => {
    if (recallPhase !== 'recall') return;
    if (pickedObjects.includes(obj)) return;
    const nextPicked = [...pickedObjects, obj];
    setPickedObjects(nextPicked);

    if (!targetObjects.includes(obj)) {
      setRecallSuccess(false);
      setRecallPhase('done');
      return;
    }
    if (nextPicked.length === targetObjects.length) {
      setRecallSuccess(true);
      setRecallPhase('done');
    }
  };

  const handlePatternPick = (choice: string) => {
    if (patternSuccess !== null) return;
    setPatternPicked(choice);
    setPatternSuccess(choice === correctPattern);
  };

  const gameCards: { id: GameKind; title: string; desc: string; icon: typeof Grid }[] = [
    { id: '1', title: 'Match the Pictures', desc: 'Flip cards to find matching pairs.', icon: Grid },
    { id: '2', title: 'Remember the Objects', desc: 'Memorize objects shown briefly and recall them.', icon: Eye },
    { id: '3', title: 'Complete the Pattern', desc: 'Choose the shape that finishes the pattern.', icon: Puzzle },
  ];

  return (
    <div className="space-y-6 max-w-4xl">
      <PageHeader
        title="Brain Games"
        subtitle="All 3 gentle cognitive exercises synced with your Progress."
        actions={
          <>
            <Link to="/progress">
              <Button variant="outline" size="sm" leftIcon={<Trophy className="h-4 w-4" />}>
                View Progress
              </Button>
            </Link>
            <Button
              size="sm"
              onClick={() => startRound(activeGame, 1, difficulty)}
              leftIcon={<RotateCcw className="h-4 w-4" />}
            >
              Restart
            </Button>
          </>
        }
      />

      {/* Game Selector (3 Games matching Android app) */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
        {gameCards.map((g) => {
          const Icon = g.icon;
          const isActive = activeGame === g.id;
          return (
            <button
              key={g.id}
              type="button"
              onClick={() => startRound(g.id, 1, difficulty)}
              className={`text-left rounded-2xl border-2 p-4 transition cursor-pointer ${
                isActive
                  ? 'border-[#38BFFF] bg-[#102B61]'
                  : 'border-[#274A8A] bg-[#0B1733] hover:bg-[#111F3D]'
              }`}
            >
              <div className="flex items-center gap-2.5 mb-1.5">
                <Icon className={`h-5 w-5 ${isActive ? 'text-[#A5EFFF]' : 'text-[#38BFFF]'}`} />
                <span className="font-bold text-white">{g.title}</span>
              </div>
              <p className="text-xs text-[#C7D7F5]">{g.desc}</p>
            </button>
          );
        })}
      </div>

      {/* Difficulty Selector */}
      <div className="flex items-center gap-2">
        <span className="text-sm text-[#C7D7F5] font-medium">Difficulty:</span>
        {(['easy', 'medium'] as Difficulty[]).map((d) => (
          <Button
            key={d}
            size="sm"
            variant={difficulty === d ? 'primary' : 'outline'}
            onClick={() => startRound(activeGame, 1, d)}
          >
            {d === 'easy' ? 'Easy' : 'Medium'}
          </Button>
        ))}
      </div>

      <Card>
        <CardHeader>
          <div className="flex items-center gap-2.5">
            <Gamepad2 className="h-5 w-5 text-[#38BFFF]" />
            <div>
              <CardTitle>
                {gameCards.find((c) => c.id === activeGame)?.title} — Level {level} (
                {difficulty === 'easy' ? 'Easy' : 'Medium'})
              </CardTitle>
              <CardDescription>{gameCards.find((c) => c.id === activeGame)?.desc}</CardDescription>
            </div>
          </div>
          {activeGame === '1' && (
            <div className="flex items-center gap-2">
              <Badge variant="mint">Moves: {moves}</Badge>
              <Badge variant="teal">
                Pairs: {matches} / {pairCount}
              </Badge>
            </div>
          )}
        </CardHeader>

        <CardContent>
          {/* Game 1 UI */}
          {activeGame === '1' && (
            <div className="grid grid-cols-3 sm:grid-cols-4 gap-3">
              {tiles.map((tile, idx) => {
                const revealed = tile.flipped || tile.matched;
                return (
                  <button
                    key={tile.uid}
                    type="button"
                    onClick={() => handleTileClick(idx)}
                    className={`h-24 rounded-2xl border-2 text-3xl flex items-center justify-center transition cursor-pointer ${
                      tile.matched
                        ? 'border-emerald-500 bg-emerald-950/50'
                        : revealed
                          ? 'border-[#38BFFF] bg-[#102B61]'
                          : 'border-[#274A8A] bg-[#050817] hover:bg-[#111F3D]'
                    }`}
                  >
                    {revealed ? tile.symbol : '❓'}
                  </button>
                );
              })}
            </div>
          )}

          {/* Game 2 UI: Remember the Objects */}
          {activeGame === '2' && (
            <div className="space-y-5">
              {recallPhase === 'memorize' ? (
                <div className="rounded-2xl bg-[#102B61] p-6 text-center space-y-3">
                  <p className="text-base font-semibold text-[#A5EFFF]">
                    Memorize {targetObjects.length > 1 ? 'these objects' : 'this object'}...
                  </p>
                  <div className="flex items-center justify-center gap-6 text-5xl py-2">
                    {targetObjects.map((obj, idx) => (
                      <span key={idx}>{obj}</span>
                    ))}
                  </div>
                </div>
              ) : (
                <div className="space-y-4">
                  <p className="text-base font-semibold text-[#A5EFFF]">
                    Which {targetObjects.length > 1 ? `${targetObjects.length} objects` : 'object'} did you just see?
                  </p>
                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                    {objectOptions.map((obj) => {
                      const picked = pickedObjects.includes(obj);
                      const isTarget = targetObjects.includes(obj);
                      return (
                        <button
                          key={obj}
                          type="button"
                          disabled={recallPhase === 'done'}
                          onClick={() => handleObjectPick(obj)}
                          className={`h-24 rounded-2xl border-2 text-4xl flex items-center justify-center transition cursor-pointer ${
                            picked && isTarget
                              ? 'border-emerald-500 bg-emerald-950/50'
                              : picked && !isTarget
                                ? 'border-rose-500 bg-rose-950/50'
                                : 'border-[#274A8A] bg-[#050817] hover:bg-[#111F3D]'
                          }`}
                        >
                          {obj}
                        </button>
                      );
                    })}
                  </div>
                  {recallSuccess === false && (
                    <div className="rounded-2xl bg-rose-950/50 border border-rose-500/60 p-4 flex items-center justify-between gap-4">
                      <p className="text-sm text-rose-200">
                        Not quite! The object was {targetObjects.join(' & ')}. Let&apos;s try again.
                      </p>
                      <Button size="sm" onClick={() => startRound('2', level, difficulty)}>
                        Try Again
                      </Button>
                    </div>
                  )}
                </div>
              )}
            </div>
          )}

          {/* Game 3 UI: Complete the Pattern */}
          {activeGame === '3' && (
            <div className="space-y-5">
              <div className="rounded-2xl bg-[#102B61] p-5 flex flex-wrap items-center justify-center gap-3 text-4xl">
                {patternSequence.slice(0, -1).map((shape, idx) => (
                  <span key={idx}>{shape}</span>
                ))}
                <span className="inline-flex h-12 w-12 items-center justify-center rounded-xl border-2 border-dashed border-[#38BFFF] text-xl font-bold text-[#A5EFFF]">
                  {patternSuccess ? correctPattern : '?'}
                </span>
              </div>

              <p className="text-base font-semibold text-[#A5EFFF]">
                Choose the shape that completes the pattern:
              </p>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                {patternOptions.map((choice) => {
                  const isPicked = patternPicked === choice;
                  const isCorrect = isPicked && patternSuccess === true;
                  const isWrong = isPicked && patternSuccess === false;
                  return (
                    <button
                      key={choice}
                      type="button"
                      disabled={patternSuccess !== null}
                      onClick={() => handlePatternPick(choice)}
                      className={`h-24 rounded-2xl border-2 text-4xl flex items-center justify-center transition cursor-pointer ${
                        isCorrect
                          ? 'border-emerald-500 bg-emerald-950/50'
                          : isWrong
                            ? 'border-rose-500 bg-rose-950/50'
                            : 'border-[#274A8A] bg-[#050817] hover:bg-[#111F3D]'
                      }`}
                    >
                      {choice}
                    </button>
                  );
                })}
              </div>

              {patternSuccess === false && (
                <div className="rounded-2xl bg-rose-950/50 border border-rose-500/60 p-4 flex items-center justify-between gap-4">
                  <p className="text-sm text-rose-200">
                    The pattern completed with {correctPattern}. Try again!
                  </p>
                  <Button size="sm" onClick={() => startRound('3', level, difficulty)}>
                    Try Again
                  </Button>
                </div>
              )}
            </div>
          )}

          {isRoundWon && (
            <div className="mt-6 rounded-2xl bg-[#102B61] p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div>
                <p className="text-base font-bold text-[#A5EFFF]">Well done! Level {level} completed.</p>
                <p className="text-sm text-[#F1F5FF]">
                  Score: <strong>{computedScore}</strong> {savingScore ? '(Saving...)' : '(Saved)'}
                </p>
              </div>
              <div className="flex items-center gap-2">
                <Button variant="outline" onClick={() => startRound(activeGame, level, difficulty)}>
                  Replay Level
                </Button>
                <Button onClick={() => startRound(activeGame, level + 1, difficulty)}>
                  Next Level
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

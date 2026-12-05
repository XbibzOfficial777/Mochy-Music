import { useState, useEffect, useCallback } from 'react';
import { AppProvider, useAppContext } from './context';
import { HomePage } from './pages/HomePage';
import { SearchPage } from './pages/SearchPage';
import { LibraryPage } from './pages/LibraryPage';
import { SettingsPage } from './pages/SettingsPage';
import { PlayerSheet } from './components/PlayerSheet';
import { MiniPlayer } from './components/MiniPlayer';
import { NavigationBar } from './components/NavigationBar';
import { parseLyrics } from './utils';

function LyricWatcher() {
    const { playback, playerOpen } = useAppContext();
    const [lyrics, setLyrics] = useState<Array<{ time: number; text: string }>>([]);
    const [lyricsTrackId, setLyricsTrackId] = useState<string | null>(null);

    const currentId = playback?.track?.id ?? null;

    useEffect(() => {
        if (!currentId || currentId === lyricsTrackId) return;
        let cancelled = false;
        window.mochi.lyrics(currentId).then(result => {
            if (cancelled) return;
            if (result) {
                setLyrics(parseLyrics(result.syncedLyrics || ''));
                setLyricsTrackId(currentId);
            }
        }).catch(() => {});
        return () => { cancelled = true; };
    }, [currentId, lyricsTrackId]);

    // Inject lyrics into DOM panel
    useEffect(() => {
        const panel = document.getElementById('lyrics-panel');
        const container = document.getElementById('lyrics-lines');
        if (!panel || !container) return;
        if (lyrics.length > 0) {
            panel.querySelector('button')?.remove();
            container.innerHTML = lyrics.map((l, i) =>
                `<p class="lyric-line" data-idx="${i}">${l.text || '♪'}</p>`
            ).join('');
        }
    }, [lyrics]);

    return null;
}

function ToastContainer() {
    const [msg, setMsg] = useState('');
    useEffect(() => {
        const h = (e: Event) => {
            setMsg((e as CustomEvent<string>).detail);
            setTimeout(() => setMsg(''), 5000);
        };
        window.addEventListener('mochi-toast', h as EventListener);
        return () => window.removeEventListener('mochi-toast', h as EventListener);
    }, []);
    if (!msg) return null;
    return <div id="toast" role="status" style={{
        position: 'fixed', top: 80, left: '50%', transform: 'translateX(-50%)',
        zIndex: 200, maxWidth: 'calc(100% - 32px)',
        padding: '12px 24px', borderRadius: 20,
        background: 'rgba(44,44,46,.85)', backdropFilter: 'blur(24px)',
        border: '1px solid rgba(255,255,255,.08)',
        color: '#fff', fontSize: 13, textAlign: 'center',
        boxShadow: '0 8px 32px rgba(0,0,0,.5)',
    }}>{msg}</div>;
}

function CurrentPage() {
    const { page } = useAppContext();
    switch (page) {
        case 'search': return <SearchPage />;
        case 'library': return <LibraryPage />;
        case 'settings': return <SettingsPage />;
        default: return <HomePage />;
    }
}

function AppShell() {
    const ctx = useAppContext();
    const { playback, playerOpen, closePlayer, queue, queueIndex, saveSettings, data } = ctx;

    const audio = playback?.audio;
    const isPlaying = audio ? !audio.paused && !audio.ended : false;
    const progress = audio && Number.isFinite(audio.duration) && audio.duration > 0
        ? (audio.currentTime / audio.duration) * 100 : 0;

    const handleShuffle = useCallback(
        () => saveSettings({ shuffle: !data.settings.shuffle }),
        [data.settings.shuffle, saveSettings]
    );
    const handleRepeat = useCallback(() => {
        const order: Array<'off'|'all'|'one'> = ['off', 'all', 'one'];
        saveSettings({ repeat: order[(order.indexOf(data.settings.repeat) + 1) % 3] });
    }, [data.settings.repeat, saveSettings]);
    const handleVolume = useCallback((v: number) => saveSettings({ volume: v }), [saveSettings]);

    return (
        <div className="app">
            <header className="topbar">
                <a className="brand" href="#" onClick={e => e.preventDefault()}>
                    <span className="brand__mark">▷</span>
                    <span className="brand__text">Mochi <strong>Bibz</strong></span>
                </a>
                <div className="topbar__actions">
                    <button className="btn btn--ghost" onClick={ctx.importFiles}>Tambah musik</button>
                    <button className="btn btn--icon" onClick={() => ctx.navigate('settings')} aria-label="Pengaturan">⚙</button>
                </div>
            </header>

            <main className="main">
                <CurrentPage />
            </main>

            <PlayerSheet
                open={!!playerOpen && !!playback}
                onClose={closePlayer}
                track={playback?.track ?? null}
                playback={playback!}
                queue={queue}
                queueIndex={queueIndex}
                onToggle={() => playback?.toggle().catch(() => {})}
                onNext={() => playback?.move(1).catch(() => {})}
                onPrev={() => playback?.move(-1).catch(() => {})}
                onSeek={(v) => playback?.seek(v)}
                onLike={() => { const t = playback?.track; if (t) ctx.likeTrack(t.id).catch(() => {}); }}
                onDownload={() => { const t = playback?.track; if (t) ctx.downloadTrack(t.id).catch(() => {}); }}
                onShuffle={handleShuffle}
                onRepeat={handleRepeat}
                onVolume={handleVolume}
            />

            <MiniPlayer
                track={playback?.track ?? null}
                loading={playback?.loading ?? false}
                error={playback?.error ?? ''}
                progress={progress}
                isPlaying={isPlaying}
                onToggle={() => playback?.toggle().catch(() => {})}
                onNext={() => playback?.move(1).catch(() => {})}
                onPrev={() => playback?.move(-1).catch(() => {})}
                onOpenPlayer={ctx.openPlayer}
            />

            <NavigationBar active={ctx.page} onNavigate={ctx.navigate} />
            <LyricWatcher />
            <ToastContainer />
        </div>
    );
}

export function App() {
    return (
        <AppProvider>
            <AppShell />
        </AppProvider>
    );
}

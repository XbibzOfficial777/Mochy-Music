import { useAppContext } from '../context';
import { SongCard } from '../components/SongCard';

export function HomePage() {
    const { data, playback, navigate, importFiles, playTracks } = useAppContext();

    if (!playback) return null;

    const historyTracks = data.history
        .map(id => data.tracks.find(t => t.id === id))
        .filter((t): t is NonNullable<typeof t> => !!t);

    const recentTracks = data.tracks.slice(-6).reverse();
    const likedTracks = data.tracks.filter(t => data.liked.includes(t.id));

    if (!data.tracks.length) {
        return (
            <div className="page page--center">
                <div className="empty-state">
                    <div className="empty-state__icon">
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
                             strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"
                             style={{ width: 36, height: 36 }}>
                            <path d="M9 18V5l12-2v13M9 8l12-2" />
                            <ellipse cx="6" cy="18" rx="3" ry="2" />
                            <ellipse cx="18" cy="16" rx="3" ry="2" />
                        </svg>
                    </div>
                    <h2>Musikmu, ruangmu</h2>
                    <p>Tambahkan file musik atau cari lagu dari YouTube. Koleksi ini berisi musik yang kamu pilih sendiri.</p>
                    <div className="empty-state__actions">
                        <button className="btn btn--primary" onClick={() => navigate('search')}>Cari musik</button>
                        <button className="btn btn--ghost" onClick={importFiles}>Tambah musik lokal</button>
                    </div>
                </div>
            </div>
        );
    }

    return (
        <div className="page page--home">
            <header className="hero">
                <div className="hero__glow" />
                <div className="hero__content">
                    <span className="eyebrow">Mochi Bibz</span>
                    <h1>Dengarkan sekarang</h1>
                </div>
            </header>

            {historyTracks.length > 0 && (
                <section className="card-section">
                    <div className="card-section__header">
                        <h2>Putar lagi</h2>
                        <button className="link-btn" onClick={() => playTracks(historyTracks.slice(0, 8), 0)}>Putar semua</button>
                    </div>
                    <div className="card-scroll">
                        {historyTracks.slice(0, 8).map((track, i) => (
                            <SongCard key={track.id} track={track}
                                     onPlay={() => playTracks(historyTracks.slice(0, 8), i)}
                                     active={playback.track?.id === track.id} />
                        ))}
                    </div>
                </section>
            )}

            {recentTracks.length > 0 && (
                <section className="card-section">
                    <div className="card-section__header">
                        <h2>Baru ditambahkan</h2>
                        <button className="link-btn" onClick={() => navigate('library')}>Lihat semua</button>
                    </div>
                    <div className="card-grid">
                        {recentTracks.map((track, i) => (
                            <SongCard key={track.id} track={track}
                                     onPlay={() => playTracks(recentTracks, i)}
                                     active={playback.track?.id === track.id} />
                        ))}
                    </div>
                </section>
            )}

            {likedTracks.length > 0 && (
                <section className="card-section">
                    <div className="card-section__header">
                        <h2>Lagu disukai</h2>
                        <button className="link-btn" onClick={() => navigate('library')}>Lihat semua</button>
                    </div>
                    <div className="card-grid">
                        {likedTracks.slice(0, 8).map((track, i) => (
                            <SongCard key={track.id} track={track}
                                     onPlay={() => playTracks(likedTracks, i)}
                                     active={playback.track?.id === track.id} />
                        ))}
                    </div>
                </section>
            )}
        </div>
    );
}

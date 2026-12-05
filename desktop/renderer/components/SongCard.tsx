import type { Track } from '../types';

interface Props {
    track: Track;
    onPlay: () => void;
    active?: boolean;
}

export function SongCard({ track, onPlay, active }: Props) {
    return (
        <button className={`card card--song${active ? ' card--active' : ''}`} onClick={onPlay} aria-label={`Putar ${track.title}`}>
            <div className="card__art">
                {track.artwork ? (
                    <img src={track.artwork} alt="" loading="lazy" className="card__img" onError={(e) => { (e.target as HTMLImageElement).style.display = 'none'; (e.target as HTMLImageElement).parentElement!.textContent = '♪'; }} />
                ) : (
                    <span className="card__placeholder">♪</span>
                )}
            </div>
            <div className="card__body">
                <strong className="card__title">{track.title}</strong>
                <span className="card__subtitle">{track.artist || 'Artis tidak diketahui'}</span>
            </div>
        </button>
    );
}

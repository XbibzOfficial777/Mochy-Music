import type { Track, LibraryData } from '../types';
import type { PlaybackController } from '../hooks/usePlayback';
import { timeDisplay } from '../utils';

interface Props {
    playback: PlaybackController | null;
    track: Track;
    data: LibraryData;
    playlistId: string | null;
    onPlay: () => void;
    onLike: (id: string) => Promise<void>;
    onAddToPlaylist: (pid: string, tid: string) => Promise<void>;
    onRemoveFromPlaylist: (pid: string, tid: string) => Promise<void>;
}

export function TrackRow({ playback, track, data, playlistId, onPlay, onLike, onAddToPlaylist, onRemoveFromPlaylist }: Props) {
    const isLiked = data.liked.includes(track.id);
    const isActive = playback?.track?.id === track.id;

    return (
        <div className={`track-row${isActive ? ' track-row--active' : ''}`}>
            <button className="track-row__main" onClick={onPlay} style={{
                display: 'flex', alignItems: 'center', gap: 14, flex: 1,
                minWidth: 0, padding: '8px', borderRadius: 14,
                background: 'none', border: 'none', color: 'inherit', cursor: 'pointer',
            }}>
                <div className="track-row__art">{track.artwork ? <img src={track.artwork} alt="" style={{ width: 48, height: 48, borderRadius: 8, objectFit: 'cover' }} /> : '♪'}</div>
                <div className="track-row__info">
                    <strong>{track.title}</strong>
                    <small>{track.artist || 'Artis tidak diketahui'}</small>
                </div>
            </button>
            <span className="track-duration">{track.duration ? timeDisplay(track.duration) : ''}</span>
            <button className="btn btn--icon" style={{ width: 36, height: 36 }}
                    onClick={() => onLike(track.id)} aria-pressed={isLiked} aria-label="Sukai">
                <span style={{ color: isLiked ? '#ff453a' : undefined }}>{isLiked ? '♥' : '♡'}</span>
            </button>
            {playlistId && (
                <button className="btn btn--icon" style={{ width: 36, height: 36 }}
                        onClick={() => onRemoveFromPlaylist(playlistId, track.id)} aria-label="Hapus dari playlist">
                    ✕
                </button>
            )}
        </div>
    );
}

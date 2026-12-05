import { useState } from 'react';
import { useAppContext } from '../context';
import { TrackRow } from '../components/TrackRow';

export function LibraryPage() {
    const {
        data, filter, setFilter, selectedPlaylistId, setSelectedPlaylist,
        playback, playTracks, likeTrack,
        addTrackToPlaylist, removeTrackFromPlaylist, deletePlaylist,
    } = useAppContext();

    const filteredTracks = data.tracks.filter(t =>
        filter === 'liked' ? data.liked.includes(t.id)
        : filter === 'downloads' ? (t.source === 'local' || !!t.downloadPath)
        : true
    );

    const selectedPlaylist = data.playlists.find(p => p.id === selectedPlaylistId);
    const playlistTracks = selectedPlaylist
        ? selectedPlaylist.tracks.map(id => data.tracks.find(t => t.id === id)).filter((t): t is NonNullable<typeof t> => !!t)
        : [];

    return (
        <div className="page">
            <header className="page-heading">
                <h1>Koleksi</h1>
            </header>

            <div className="chips" role="tablist">
                {(['all', 'liked', 'downloads', 'playlists'] as const).map(f => (
                    <button key={f}
                            className={`chip${filter === f ? ' chip--active' : ''}`}
                            role="tab"
                            aria-selected={filter === f}
                            onClick={() => { setFilter(f); if (f === 'playlists') setSelectedPlaylist(null); }}>
                        {f === 'all' ? 'Lagu' : f === 'liked' ? 'Disukai' : f === 'downloads' ? 'Unduhan' : 'Playlist'}
                    </button>
                ))}
            </div>

            {filter === 'playlists' && !selectedPlaylist && (
                data.playlists.length > 0 ? (
                    <div className="card-grid">
                        {data.playlists.map(p => (
                            <button key={p.id} className="card card--playlist"
                                    onClick={() => setSelectedPlaylist(p.id)}>
                                <div className="card__art">♪</div>
                                <div className="card__body">
                                    <strong className="card__title">{p.name}</strong>
                                    <span className="card__subtitle">{p.tracks.length} lagu</span>
                                </div>
                            </button>
                        ))}
                    </div>
                ) : (
                    <p className="muted">Belum ada playlist. Buat playlist pertama-mu!</p>
                )
            )}

            {filter === 'playlists' && selectedPlaylist && (
                <>
                    <div className="card-section__header">
                        <h2>{selectedPlaylist.name}</h2>
                        <div>
                            <button className="link-btn" onClick={() => { setSelectedPlaylist(null); }}>Kembali</button>
                            <button className="link-btn" style={{ color: '#ff453a' }}
                                    onClick={() => deletePlaylist(selectedPlaylist.id).catch(() => {})}>Hapus</button>
                        </div>
                    </div>
                    {playlistTracks.length > 0 ? (
                        <div className="card-list">
                            {playlistTracks.map(t => (
                                <TrackRow key={t.id}
                                          playback={playback}
                                          track={t}
                                          data={data}
                                          playlistId={selectedPlaylist.id}
                                          onPlay={() => playTracks(playlistTracks, playlistTracks.indexOf(t))}
                                          onLike={likeTrack}
                                          onAddToPlaylist={addTrackToPlaylist}
                                          onRemoveFromPlaylist={removeTrackFromPlaylist} />
                            ))}
                        </div>
                    ) : (
                        <p className="muted">Playlist ini kosong.</p>
                    )}
                </>
            )}

            {filter !== 'playlists' && (
                filteredTracks.length > 0 ? (
                    <div className="card-list">
                        {filteredTracks.map(t => (
                            <TrackRow key={t.id}
                                      playback={playback}
                                      track={t}
                                      data={data}
                                      playlistId={null}
                                      onPlay={() => playTracks(filteredTracks, filteredTracks.indexOf(t))}
                                      onLike={likeTrack}
                                      onAddToPlaylist={addTrackToPlaylist}
                                      onRemoveFromPlaylist={removeTrackFromPlaylist} />
                        ))}
                    </div>
                ) : (
                    <p className="muted">Belum ada lagu di kategori ini.</p>
                )
            )}
        </div>
    );
}

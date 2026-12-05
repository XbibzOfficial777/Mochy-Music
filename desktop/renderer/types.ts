export interface Track {
    id: string;
    source: 'local' | 'youtube';
    title: string;
    artist: string;
    album?: string;
    duration?: number;
    artwork?: string;
    path?: string;
    videoId?: string;
    downloadPath?: string;
}

export interface Playlist {
    id: string;
    name: string;
    tracks: string[];
}

export interface AppSettings {
    volume: number;
    repeat: 'off' | 'all' | 'one';
    shuffle: boolean;
    theme: 'dark';
    eq: number[];
    language: string;
}

export interface LibraryData {
    version: number;
    tracks: Track[];
    liked: string[];
    playlists: Playlist[];
    history: string[];
    settings: AppSettings;
}

export interface LyricsResult {
    id?: string;
    track_name: string;
    artist_name: string;
    duration: number;
    syncedLyrics?: string;
    plainLyrics?: string;
    instrumental?: boolean;
}

export interface MediaDiagnostic {
    at: string;
    where: string;
    message: string;
}

declare global {
    interface Window {
        mochi: {
            library(): Promise<LibraryData>;
            importFiles(): Promise<{ data: LibraryData; errors: string[] }>;
            suggest(query: string): Promise<string[]>;
            search(query: string): Promise<Track[]>;
            resolve(id: string): Promise<string>;
            like(id: string): Promise<LibraryData>;
            playlist(name: string): Promise<LibraryData>;
            playlistAdd(playlistId: string, trackId: string): Promise<LibraryData>;
            playlistRemove(playlistId: string, trackId: string): Promise<LibraryData>;
            playlistDelete(id: string): Promise<LibraryData>;
            settings(changes: Partial<AppSettings>): Promise<LibraryData>;
            played(id: string): Promise<LibraryData>;
            lyrics(id: string): Promise<LyricsResult | null>;
            download(id: string): Promise<LibraryData>;
            diagnostics(): Promise<MediaDiagnostic[]>;
            version(): Promise<{ version: string; platform: NodeJS.Platform }>;
        };
    }
}

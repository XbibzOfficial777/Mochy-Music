import { useRef, useState, useCallback, useEffect } from 'react';
import type { Track, AppSettings } from '../types';

export const frequencies = [60, 230, 910, 3600, 8000, 14000] as const;

type RepeatMode = 'off' | 'all' | 'one';

export function nextIndex(
    index: number,
    length: number,
    direction: number,
    repeat: RepeatMode,
    shuffle: boolean,
    random = Math.random,
): number {
    if (!length) return -1;
    if (shuffle && direction > 0 && length > 1) {
        const next = (index + 1 + Math.floor(random() * (length - 1))) % length;
        return next === index ? ((index + 1) % length) : next;
    }
    const next = index + direction;
    if (next >= 0 && next < length) return next;
    return repeat === 'all' ? (next + length) % length : -1;
}

export class PlaybackController extends EventTarget {
    readonly audio: HTMLAudioElement;
    settings: AppSettings;
    private api: typeof window.mochi;
    private queue: Track[] = [];
    private index = -1;
    private generation = 0;
    loading = false;
    error = '';
    diagnostic = '';
    context: AudioContext | null = null;
    sourceNode: MediaElementAudioSourceNode | null = null;
    filters: BiquadFilterNode[] = [];
    analyser: AnalyserNode | null = null;
    graphError: string | null = null;
    audioGraphFailed = false;

    constructor(audio: HTMLAudioElement, api: typeof window.mochi, settings: AppSettings) {
        super();
        this.audio = audio;
        this.api = api;
        this.settings = settings;
        this.audio.volume = settings.volume;
        for (const event of ['play', 'pause', 'timeupdate', 'durationchange', 'waiting', 'playing', 'seeked', 'volumechange'] as const) {
            this.audio.addEventListener(event, () => this.emitChange());
        }
        this.audio.addEventListener('error', () => {
            if (this.audio.error && this.audio.getAttribute('src')) {
                this.fail(new Error(`Audio gagal diputar (${this.audio.error.code}). Periksa file atau coba lagi.`));
            }
        });
        this.audio.addEventListener('ended', () => {
            if (this.settings.repeat === 'one') {
                this.audio.currentTime = 0;
                this.resume().catch(err => this.fail(err));
            } else {
                this.move(1).catch(err => this.fail(err));
            }
        });
    }

    get track(): Track | null { return this.queue[this.index] ?? null; }
    signalLevel(): number {
        if (!this.analyser) return 0;
        const samples = new Float32Array(this.analyser.fftSize);
        this.analyser.getFloatTimeDomainData(samples);
        return Math.sqrt(samples.reduce((sum, s) => sum + s * s, 0) / samples.length);
    }
    private emitChange() { this.dispatchEvent(new Event('change')); }
    private fail(error: Error) {
        this.error = error.name === 'NotAllowedError'
            ? 'Audio diblokir browser. Ketuk Putar sekali lagi.'
            : error.message || 'Audio gagal diputar.';
        this.loading = false;
        this.emitChange();
    }

    private ensureGraph() {
        if (this.context || this.audioGraphFailed) return;
        try {
            this.context = new AudioContext();
            this.sourceNode = this.context.createMediaElementSource(this.audio);
            this.filters = frequencies.map((frequency, index) => {
                const filter = this.context!.createBiquadFilter();
                filter.type = index === 0 ? 'lowshelf' : index === frequencies.length - 1 ? 'highshelf' : 'peaking';
                filter.frequency.value = frequency;
                filter.Q.value = 1;
                filter.gain.value = this.settings.eq[index];
                return filter;
            });
            this.analyser = this.context.createAnalyser();
            this.analyser.fftSize = 2048;
            let output: AudioNode = this.sourceNode;
            for (const f of this.filters) { output.connect(f); output = f; }
            output.connect(this.analyser);
            this.analyser.connect(this.context.destination);
        } catch (e) {
            this.graphError = (e as Error).message;
            if (this.sourceNode && this.context) {
                try { this.sourceNode.disconnect(); this.sourceNode.connect(this.context.destination); } catch {}
            } else this.audioGraphFailed = true;
            this.filters = [];
        }
    }

    async play(tracks: Track[], startIdx = 0) {
        if (!tracks[startIdx]) return;
        const gen = ++this.generation;
        this.audio.pause();
        // Keep src active — don't clear it between tracks to avoid MEDIA_ERR_SRC_NOT_SUPPORTED.
        this.queue = [...tracks];
        this.index = startIdx;
        this.loading = true;
        this.error = '';
        this.diagnostic = '';
        this.emitChange();
        try {
            this.ensureGraph();
            if (this.context) await this.context.resume();
            const url = await this.api.resolve(this.track!.id);
            if (gen !== this.generation) return;
            // Set src only when switching sources; let the browser reuse cached buffers.
            if (this.audio.src !== url) { this.audio.src = url; }
            await this.audio.play();
            if (gen !== this.generation) return;
            this.loading = false;
            this.error = '';
            this.diagnostic = '';
            this.emitChange();
            await this.api.played(this.track!.id);
            this.dispatchEvent(new Event('played'));
        } catch (e) {
            if (gen === this.generation) this.fail(e as Error);
        }
    }

    async resume() {
        this.ensureGraph();
        if (this.context) await this.context.resume();
        await this.audio.play();
    }

    async toggle() {
        if (this.loading || !this.track) return;
        if (this.error || !this.audio.src) return this.play(this.queue, this.index);
        if (this.audio.paused) await this.resume();
        else this.audio.pause();
    }

    async move(direction: number) {
        if (direction < 0 && this.audio.currentTime > 3) { this.seek(0); return; }
        const idx = nextIndex(this.index, this.queue.length, direction, this.settings.repeat, this.settings.shuffle);
        if (idx !== -1) await this.play(this.queue, idx);
        else this.emitChange();
    }

    seek(seconds: number) {
        if (Number.isFinite(this.audio.duration)) this.audio.currentTime = Math.max(0, Math.min(this.audio.duration, seconds));
    }

    updateSettings(s: AppSettings) {
        this.settings = s;
        this.audio.volume = s.volume;
        this.filters?.forEach((f, i) => { if (s.eq[i] !== undefined) f.gain.value = s.eq[i]; });
        this.emitChange();
    }
}

export function usePlayback(api: typeof window.mochi, settings: AppSettings) {
    const containerRef = useRef<HTMLDivElement>(null);
    const audioEl = useRef<HTMLAudioElement>(null);
    const [controller] = useState(() => new PlaybackController(audioEl.current!, api, settings));

    useEffect(() => {
        const el = audioEl.current!;
        const onReady = () => controller.updateSettings(settings);
        el.addEventListener('loadedmetadata', onReady);
        return () => el.removeEventListener('loadedmetadata', onReady);
    }, [settings, controller]);

    return { controller, audioEl, containerRef };
}

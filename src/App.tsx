import { Download, FileCode2, Moon, Search, Sun } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { CodeViewer } from './components/CodeViewer';
import type { ProjectFileEntry, ProjectManifest } from './types/manifest';

type ActiveSection = 'overview' | 'source' | 'build' | 'providers';

const PERMISSIONS_TABLE = [
  {
    name: 'READ_MEDIA_AUDIO / READ_EXTERNAL_STORAGE',
    scope: 'API 33+ / API 26–32',
    purpose: 'Scan and play local audio files via Android MediaStore.',
  },
  {
    name: 'POST_NOTIFICATIONS',
    scope: 'API 33+',
    purpose: 'Display playback controls on the notification shade and lock screen.',
  },
  {
    name: 'FOREGROUND_SERVICE_MEDIA_PLAYBACK',
    scope: 'Background playback',
    purpose: 'Keep Media3 ExoPlayer running smoothly when minimized or screen-locked.',
  },
  {
    name: 'MODIFY_AUDIO_SETTINGS',
    scope: 'Audio effects',
    purpose: 'Bind Equalizer, BassBoost, Virtualizer, and LoudnessEnhancer to audio sessions.',
  },
  {
    name: 'RECORD_AUDIO',
    scope: 'Optional, lazy prompt',
    purpose: 'Required by Android Visualizer API for live FFT waveform capture. Denied gracefully.',
  },
  {
    name: 'INTERNET / ACCESS_NETWORK_STATE',
    scope: 'Optional streaming',
    purpose: 'Legal HTTPS streaming (Audius, Jamendo, direct URLs) and optional LRCLIB lyrics lookup.',
  },
];

const PROVIDER_CARDS = [
  {
    name: 'Audius Open Catalog',
    auth: 'No API key required',
    endpoint: 'https://api.audius.co',
    detail: 'Dynamic discovery host lookup, trending tracks, online search, and official public streaming endpoint over HTTPS.',
  },
  {
    name: 'Jamendo API v3.0',
    auth: 'User Client ID (Keystore-encrypted)',
    endpoint: 'https://api.jamendo.com/v3.0',
    detail: 'Licensed Creative Commons catalog. Users register at developer.jamendo.com and enter their own Client ID in Provider Setup.',
  },
  {
    name: 'Direct HTTPS Streams',
    auth: 'User-supplied URL',
    endpoint: 'Any valid https:// stream',
    detail: 'Plays authorized MP3, AAC, OGG, FLAC, or M3U8 HTTPS streams with strict URL validation. No fabricated catalog entries.',
  },
];

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export default function App() {
  const [manifest, setManifest] = useState<ProjectManifest | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [activeSection, setActiveSection] = useState<ActiveSection>('overview');
  const [selectedPath, setSelectedPath] = useState<string>('');
  const [searchQuery, setSearchQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<'all' | 'kotlin' | 'gradle' | 'res' | 'ci'>('all');
  const [isDark, setIsDark] = useState(true);
  const [isDownloading, setIsDownloading] = useState(false);
  const [downloadError, setDownloadError] = useState<string | null>(null);

  const handleDownloadZip = async () => {
    if (isDownloading) return;
    setIsDownloading(true);
    setDownloadError(null);
    try {
      const res = await fetch('/SONIQ-android-project.zip', {
        credentials: 'same-origin',
        cache: 'no-store',
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const buffer = await res.arrayBuffer();
      const bytes = new Uint8Array(buffer);
      // Verify genuine ZIP header ("PK") so we never save an HTML redirect page
      if (bytes.length < 4 || bytes[0] !== 0x50 || bytes[1] !== 0x4b) {
        throw new Error('Server did not return a valid ZIP archive. Please open the app directly in Chrome (signed in) and try again.');
      }
      const blob = new Blob([buffer], { type: 'application/zip' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'SONIQ-android-project.zip';
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 5000);
    } catch (err) {
      setDownloadError(err instanceof Error ? err.message : 'ZIP download failed.');
    } finally {
      setIsDownloading(false);
    }
  };

  useEffect(() => {
    const saved = localStorage.getItem('soniq-portal-theme');
    const prefersDark = saved ? saved === 'dark' : true;
    setIsDark(prefersDark);
    document.documentElement.classList.toggle('dark', prefersDark);
  }, []);

  const toggleTheme = () => {
    setIsDark((prev) => {
      const next = !prev;
      document.documentElement.classList.toggle('dark', next);
      localStorage.setItem('soniq-portal-theme', next ? 'dark' : 'light');
      return next;
    });
  };

  useEffect(() => {
    fetch('/soniq-manifest.json')
      .then((res) => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        return res.json() as Promise<ProjectManifest>;
      })
      .then((data) => {
        setManifest(data);
        const preferred =
          data.files.find((f) => f.path.endsWith('MainActivity.kt')) ||
          data.files[0];
        if (preferred) setSelectedPath(preferred.path);
      })
      .catch((err) => {
        setLoadError(err instanceof Error ? err.message : 'Could not load project manifest.');
      });
  }, []);

  const filteredFiles = useMemo<ProjectFileEntry[]>(() => {
    if (!manifest) return [];
    const q = searchQuery.trim().toLowerCase();
    return manifest.files.filter((file) => {
      if (q && !file.path.toLowerCase().includes(q)) return false;
      if (categoryFilter === 'kotlin') return file.path.endsWith('.kt');
      if (categoryFilter === 'gradle') return file.path.includes('gradle') || file.path.endsWith('.kts') || file.path.endsWith('.properties') || file.path.endsWith('.toml');
      if (categoryFilter === 'res') return file.path.includes('/res/') || file.path.endsWith('AndroidManifest.xml');
      if (categoryFilter === 'ci') return file.path.startsWith('.github/') || file.path === 'README.md';
      return true;
    });
  }, [manifest, searchQuery, categoryFilter]);

  const selectedFile = useMemo(() => {
    if (!manifest) return null;
    return manifest.files.find((f) => f.path === selectedPath) || filteredFiles[0] || null;
  }, [manifest, selectedPath, filteredFiles]);

  return (
    <div className="min-h-screen bg-[#F7F7FC] text-[#131122] dark:bg-[#07060D] dark:text-[#F4F2FF] transition-colors">
      {/* Three-zone Top Bar Contract */}
      <header className="sticky top-0 z-30 border-b border-slate-200 dark:border-white/10 bg-[#F7F7FC]/90 dark:bg-[#07060D]/90 backdrop-blur-md">
        <div className="max-w-[1200px] mx-auto px-5 h-16 flex items-center justify-between gap-8">
          <a
            href="#overview"
            onClick={(e) => {
              e.preventDefault();
              setActiveSection('overview');
            }}
            className="text-lg font-bold tracking-tight text-slate-900 dark:text-white whitespace-nowrap shrink-0"
          >
            SONIQ
          </a>

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-slate-600 dark:text-slate-300">
            <button
              type="button"
              onClick={() => setActiveSection('overview')}
              className={`whitespace-nowrap shrink-0 pb-0.5 transition-colors border-b ${
                activeSection === 'overview'
                  ? 'border-violet-600 dark:border-violet-400 text-slate-900 dark:text-white'
                  : 'border-transparent hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              Overview
            </button>
            <button
              type="button"
              onClick={() => setActiveSection('source')}
              className={`whitespace-nowrap shrink-0 pb-0.5 transition-colors border-b ${
                activeSection === 'source'
                  ? 'border-violet-600 dark:border-violet-400 text-slate-900 dark:text-white'
                  : 'border-transparent hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              Source Explorer
            </button>
            <button
              type="button"
              onClick={() => setActiveSection('build')}
              className={`whitespace-nowrap shrink-0 pb-0.5 transition-colors border-b ${
                activeSection === 'build'
                  ? 'border-violet-600 dark:border-violet-400 text-slate-900 dark:text-white'
                  : 'border-transparent hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              APK Build
            </button>
            <button
              type="button"
              onClick={() => setActiveSection('providers')}
              className={`whitespace-nowrap shrink-0 pb-0.5 transition-colors border-b ${
                activeSection === 'providers'
                  ? 'border-violet-600 dark:border-violet-400 text-slate-900 dark:text-white'
                  : 'border-transparent hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              Providers
            </button>
          </nav>

          <button
            type="button"
            onClick={handleDownloadZip}
            disabled={isDownloading}
            className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-lg bg-violet-600 hover:bg-violet-700 disabled:opacity-60 text-white transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Download className="w-3.5 h-3.5" />
            {isDownloading ? 'Preparing...' : 'Download ZIP'}
          </button>
        </div>
      </header>

      <main className="max-w-[1200px] mx-auto px-5 py-8 sm:py-12">
        {/* Mobile Section Switcher + Theme Control */}
        <div className="flex flex-wrap items-center justify-between gap-3 mb-8">
          <div className="flex md:hidden items-center gap-1 p-1 rounded-lg bg-slate-200/70 dark:bg-white/5 overflow-x-auto">
            {(['overview', 'source', 'build', 'providers'] as ActiveSection[]).map((sec) => (
              <button
                key={sec}
                type="button"
                onClick={() => setActiveSection(sec)}
                className={`px-3 py-1.5 text-xs font-medium rounded-md capitalize whitespace-nowrap shrink-0 transition-colors ${
                  activeSection === sec
                    ? 'bg-white dark:bg-[#19142B] text-slate-900 dark:text-white shadow-sm'
                    : 'text-slate-600 dark:text-slate-400'
                }`}
              >
                {sec}
              </button>
            ))}
          </div>
          <div className="text-xs text-slate-500 dark:text-slate-400">
            Native Android Kotlin project · API 26–35 · GitHub Actions ready
          </div>
          <button
            type="button"
            onClick={toggleTheme}
            aria-label="Toggle light and dark theme"
            className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg border border-slate-200 dark:border-white/15 bg-white dark:bg-[#120F20] text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-white/10 transition-colors whitespace-nowrap shrink-0"
          >
            {isDark ? <Sun className="w-3.5 h-3.5" /> : <Moon className="w-3.5 h-3.5" />}
            {isDark ? 'Light mode' : 'Dark mode'}
          </button>
        </div>

        {loadError && (
          <div className="p-5 mb-8 border border-red-300 dark:border-red-500/40 rounded-lg bg-red-50 dark:bg-red-950/30 text-sm text-red-800 dark:text-red-200">
            Failed to load the project manifest: {loadError}
          </div>
        )}

        {downloadError && (
          <div className="p-5 mb-8 border border-amber-300 dark:border-amber-500/40 rounded-lg bg-amber-50 dark:bg-amber-950/30 text-sm text-amber-900 dark:text-amber-200">
            {downloadError}
          </div>
        )}

        {activeSection === 'overview' && (
          <div className="space-y-12">
            {/* Hero */}
            <section className="grid lg:grid-cols-12 gap-8 items-stretch">
              <div className="lg:col-span-7 flex flex-col justify-center">
                <p className="text-xs font-medium text-violet-700 dark:text-violet-300 mb-3">
                  Your music. Your world.
                </p>
                <h1 className="text-[clamp(2rem,4vw,3.25rem)] font-bold leading-[1.1] tracking-tight text-slate-900 dark:text-white [text-wrap:balance]">
                  Native Android Kotlin project for SONIQ.
                </h1>
                <p className="mt-4 text-base leading-relaxed text-slate-600 dark:text-slate-300 max-w-2xl">
                  This companion portal packages and inspects the complete Android Studio source tree written in Kotlin, Jetpack Compose, Material 3, AndroidX Media3 ExoPlayer, Room, DataStore, and Hilt — ready to push to GitHub Actions for automated APK compilation.
                </p>
                <div className="mt-7 flex flex-wrap items-center gap-3">
                  <button
                    type="button"
                    onClick={handleDownloadZip}
                    disabled={isDownloading}
                    className="inline-flex items-center gap-2 px-5 py-2.5 text-sm font-semibold rounded-lg bg-violet-600 hover:bg-violet-700 disabled:opacity-60 text-white transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    <Download className="w-4 h-4" />
                    {isDownloading ? 'Preparing ZIP...' : 'Download Project ZIP'}
                  </button>
                  <button
                    type="button"
                    onClick={() => setActiveSection('source')}
                    className="inline-flex items-center gap-2 px-5 py-2.5 text-sm font-medium rounded-lg border border-slate-300 dark:border-white/15 bg-white dark:bg-[#120F20] text-slate-800 dark:text-slate-100 hover:bg-slate-50 dark:hover:bg-white/10 transition-colors whitespace-nowrap shrink-0"
                  >
                    <FileCode2 className="w-4 h-4" />
                    Browse source files
                  </button>
                </div>
              </div>

              <div className="lg:col-span-5 border border-slate-200 dark:border-white/10 rounded-xl bg-white dark:bg-[#0F0C1B] p-6 flex flex-col justify-between">
                <div>
                  <h2 className="text-base font-semibold text-slate-900 dark:text-white">
                    APK compilation status
                  </h2>
                  <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
                    Java JDK, Gradle, and the Android SDK are not installed inside this cloud container, so no APK binary was compiled here. The archive contains a complete GitHub Actions workflow that runs unit tests and builds an installable APK on GitHub runners.
                  </p>
                </div>
                <div className="mt-6 pt-5 border-t border-slate-200 dark:border-white/10 space-y-2 text-xs text-slate-600 dark:text-slate-400">
                  <div className="flex justify-between">
                    <span>Package ID</span>
                    <span className="font-mono text-slate-900 dark:text-slate-100">com.soniq.music</span>
                  </div>
                  <div className="flex justify-between">
                    <span>SDK Range</span>
                    <span className="font-mono tabular-nums text-slate-900 dark:text-slate-100">API 26 – 35</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Workflow</span>
                    <span className="font-mono text-slate-900 dark:text-slate-100">.github/workflows/android.yml</span>
                  </div>
                </div>
              </div>
            </section>

            {/* Full-width 4-column archive summary */}
            <section className="grid grid-cols-2 lg:grid-cols-4 border border-slate-200 dark:border-white/10 rounded-xl bg-white dark:bg-[#0F0C1B] divide-y lg:divide-y-0 lg:divide-x divide-slate-200 dark:divide-white/10">
              <div className="p-5">
                <div className="text-xs text-slate-500 dark:text-slate-400">Project files</div>
                <div className="mt-1 text-2xl font-bold tabular-nums text-slate-900 dark:text-white">
                  {manifest ? manifest.fileCount : '—'}
                </div>
              </div>
              <div className="p-5">
                <div className="text-xs text-slate-500 dark:text-slate-400">Source lines</div>
                <div className="mt-1 text-2xl font-bold tabular-nums text-slate-900 dark:text-white">
                  {manifest ? manifest.totalLines.toLocaleString() : '—'}
                </div>
              </div>
              <div className="p-5">
                <div className="text-xs text-slate-500 dark:text-slate-400">ZIP archive size</div>
                <div className="mt-1 text-2xl font-bold tabular-nums text-slate-900 dark:text-white">
                  {manifest ? formatBytes(manifest.archiveBytes) : '—'}
                </div>
              </div>
              <div className="p-5">
                <div className="text-xs text-slate-500 dark:text-slate-400">Localizations</div>
                <div className="mt-1 text-2xl font-bold text-slate-900 dark:text-white">
                  EN / বাংলা
                </div>
              </div>
            </section>

            {/* Architecture matrix */}
            <section className="space-y-4">
              <h2 className="text-xl font-semibold text-slate-900 dark:text-white">
                Implemented Android architecture
              </h2>
              <div className="overflow-x-auto border border-slate-200 dark:border-white/10 rounded-xl bg-white dark:bg-[#0F0C1B]">
                <table className="w-full text-sm text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 dark:border-white/10 text-xs text-slate-500 dark:text-slate-400">
                      <th className="py-3 px-4 font-medium">Module</th>
                      <th className="py-3 px-4 font-medium">Technology</th>
                      <th className="py-3 px-4 font-medium">Responsibilities</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-200 dark:divide-white/10">
                    <tr>
                      <td className="py-3 px-4 font-mono text-xs text-slate-900 dark:text-slate-100">player/</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">Media3 1.5 + AudioFX</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">MediaLibraryService, ExoPlayer background audio, audio focus, Android Auto browse tree, real Equalizer, BassBoost, Virtualizer, LoudnessEnhancer, Visualizer, Palette accent extractor.</td>
                    </tr>
                    <tr>
                      <td className="py-3 px-4 font-mono text-xs text-slate-900 dark:text-slate-100">database/</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">Room 2.6.1 + Kotlinx JSON</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">Tracks, playlists, favorites, playback/search history, lyrics, custom EQ presets, excluded folders, metadata overrides, schema migrations, and JSON backup/restore.</td>
                    </tr>
                    <tr>
                      <td className="py-3 px-4 font-mono text-xs text-slate-900 dark:text-slate-100">data/</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">MediaStore + DataStore</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">Scoped-storage local scanner (API 26–35), LRC synced lyrics parser, duplicate detector, legal LRCLIB lookup, and user settings persistence.</td>
                    </tr>
                    <tr>
                      <td className="py-3 px-4 font-mono text-xs text-slate-900 dark:text-slate-100">streaming/</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">OkHttp + Keystore</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">Extensible provider contract with Audius Open API, Jamendo API v3.0 (encrypted Client ID), and direct HTTPS stream playback.</td>
                    </tr>
                    <tr>
                      <td className="py-3 px-4 font-mono text-xs text-slate-900 dark:text-slate-100">ui/ + core/theme/</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">Jetpack Compose + M3</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">Liquid Glass translucent surfaces, Dark/Light/System themes, dynamic album-art accents, reduced motion toggle, and 12 complete screens.</td>
                    </tr>
                    <tr>
                      <td className="py-3 px-4 font-mono text-xs text-slate-900 dark:text-slate-100">notifications/</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">AppWidgetProvider</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">Home Screen mini player widget synced with MediaLibraryService transport actions.</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </section>

            {/* Permissions */}
            <section className="space-y-4">
              <h2 className="text-xl font-semibold text-slate-900 dark:text-white">
                Minimal Android permissions
              </h2>
              <div className="overflow-x-auto border border-slate-200 dark:border-white/10 rounded-xl bg-white dark:bg-[#0F0C1B]">
                <table className="w-full text-sm text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 dark:border-white/10 text-xs text-slate-500 dark:text-slate-400">
                      <th className="py-3 px-4 font-medium">Permission</th>
                      <th className="py-3 px-4 font-medium">Scope</th>
                      <th className="py-3 px-4 font-medium">Purpose</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-200 dark:divide-white/10">
                    {PERMISSIONS_TABLE.map((row) => (
                      <tr key={row.name}>
                        <td className="py-3 px-4 font-mono text-xs text-slate-900 dark:text-slate-100 whitespace-nowrap">{row.name}</td>
                        <td className="py-3 px-4 text-slate-500 dark:text-slate-400 whitespace-nowrap">{row.scope}</td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{row.purpose}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>
          </div>
        )}

        {activeSection === 'source' && (
          <div className="grid lg:grid-cols-12 gap-6 items-start">
            <aside className="lg:col-span-4 border border-slate-200 dark:border-white/10 rounded-lg bg-white dark:bg-[#0D0B17] overflow-hidden">
              <div className="p-3 border-b border-slate-200 dark:border-white/10 space-y-2.5">
                <div className="relative">
                  <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Filter files..."
                    className="w-full pl-9 pr-3 py-2 text-xs rounded-md border border-slate-200 dark:border-white/10 bg-slate-50 dark:bg-[#141024] text-slate-900 dark:text-slate-100 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-violet-500/40"
                  />
                </div>
                <div className="flex flex-wrap gap-1">
                  {([
                    ['all', 'All'],
                    ['kotlin', 'Kotlin'],
                    ['gradle', 'Gradle'],
                    ['res', 'Resources'],
                    ['ci', 'CI/Docs'],
                  ] as const).map(([key, label]) => (
                    <button
                      key={key}
                      type="button"
                      onClick={() => setCategoryFilter(key)}
                      className={`px-2.5 py-1 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 ${
                        categoryFilter === key
                          ? 'bg-violet-600 text-white'
                          : 'text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-white/10'
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>
              <div className="max-h-[580px] overflow-y-auto divide-y divide-slate-100 dark:divide-white/5">
                {!manifest && (
                  <div className="p-4 text-xs text-slate-500">Loading project files...</div>
                )}
                {manifest && filteredFiles.length === 0 && (
                  <div className="p-4 text-xs text-slate-500">No files match your filter.</div>
                )}
                {filteredFiles.map((file) => {
                  const isActive = selectedFile?.path === file.path;
                  return (
                    <button
                      key={file.path}
                      type="button"
                      onClick={() => setSelectedPath(file.path)}
                      className={`w-full text-left px-3.5 py-2.5 transition-colors flex items-center justify-between gap-2 ${
                        isActive
                          ? 'bg-violet-500/10 text-violet-800 dark:text-violet-200'
                          : 'hover:bg-slate-50 dark:hover:bg-white/5 text-slate-700 dark:text-slate-300'
                      }`}
                    >
                      <span className="font-mono text-[11.5px] truncate">{file.path}</span>
                      <span className="text-[11px] text-slate-400 tabular-nums shrink-0">{file.lines}L</span>
                    </button>
                  );
                })}
              </div>
            </aside>

            <div className="lg:col-span-8 min-w-0">
              {selectedFile ? (
                <CodeViewer file={selectedFile} />
              ) : (
                <div className="p-10 border border-slate-200 dark:border-white/10 rounded-lg bg-white dark:bg-[#0D0B17] text-sm text-slate-500">
                  Select a file from the left tree to inspect its full source code.
                </div>
              )}
            </div>
          </div>
        )}

        {activeSection === 'build' && (
          <div className="space-y-8 max-w-3xl">
            <div>
              <h1 className="text-2xl font-bold text-slate-900 dark:text-white">
                Generate your installable SONIQ APK
              </h1>
              <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
                Follow either path below to run unit tests and compile the Debug or signed Release APK from the downloaded project archive.
              </p>
            </div>

            <div className="border border-slate-200 dark:border-white/10 rounded-xl bg-white dark:bg-[#0F0C1B] p-6 space-y-4">
              <h2 className="text-lg font-semibold text-slate-900 dark:text-white">
                01. Automated GitHub Actions build
              </h2>
              <ol className="space-y-2.5 text-sm text-slate-600 dark:text-slate-300 list-decimal list-inside">
                <li>Download and extract <span className="font-mono text-slate-900 dark:text-slate-100">SONIQ-android-project.zip</span>.</li>
                <li>Create a GitHub repository and push the contents of the <span className="font-mono text-slate-900 dark:text-slate-100">SONIQ/</span> folder to the root branch (keep <span className="font-mono text-slate-900 dark:text-slate-100">.github/workflows/android.yml</span>).</li>
                <li>Open the repository <strong>Actions</strong> tab, choose <strong>Android Build (SONIQ APK)</strong>, and click <strong>Run workflow</strong>.</li>
                <li>When the workflow completes, download the <strong>SONIQ-debug-apk</strong> artifact, extract the <span className="font-mono">.apk</span>, and install it on an Android 8.0+ device.</li>
              </ol>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Optional Release APK signing: configure <span className="font-mono">RELEASE_KEYSTORE_BASE64</span>, <span className="font-mono">RELEASE_KEYSTORE_PASSWORD</span>, <span className="font-mono">RELEASE_KEY_ALIAS</span>, and <span className="font-mono">RELEASE_KEY_PASSWORD</span> in GitHub Repository Secrets.
              </p>
            </div>

            <div className="border border-slate-200 dark:border-white/10 rounded-xl bg-white dark:bg-[#0F0C1B] p-6 space-y-3">
              <h2 className="text-lg font-semibold text-slate-900 dark:text-white">
                02. Local Android Studio build
              </h2>
              <ol className="space-y-2.5 text-sm text-slate-600 dark:text-slate-300 list-decimal list-inside">
                <li>Open the extracted <span className="font-mono">SONIQ/</span> folder in Android Studio Ladybug (2024.2+) with JDK 17.</li>
                <li>Let Gradle sync dependencies from <span className="font-mono">gradle/libs.versions.toml</span>.</li>
                <li>Choose <strong>Build → Build Bundle(s) / APK(s) → Build APK(s)</strong>.</li>
                <li>Install <span className="font-mono">app/build/outputs/apk/debug/app-debug.apk</span> on your phone or emulator.</li>
              </ol>
            </div>
          </div>
        )}

        {activeSection === 'providers' && (
          <div className="space-y-6">
            <div>
              <h1 className="text-2xl font-bold text-slate-900 dark:text-white">
                Legal online streaming providers
              </h1>
              <p className="mt-2 text-sm text-slate-600 dark:text-slate-300 max-w-2xl">
                Every online provider implements the shared <span className="font-mono">StreamingProvider</span> interface using HTTPS only. SONIQ never scrapes protected services, bypasses DRM, or displays fake streaming tracks.
              </p>
            </div>
            <div className="grid md:grid-cols-3 gap-5">
              {PROVIDER_CARDS.map((p) => (
                <div
                  key={p.name}
                  className="border border-slate-200 dark:border-white/10 rounded-xl bg-white dark:bg-[#0F0C1B] p-5 flex flex-col justify-between"
                >
                  <div>
                    <h2 className="text-base font-semibold text-slate-900 dark:text-white">{p.name}</h2>
                    <div className="mt-1 text-xs text-violet-700 dark:text-violet-300">{p.auth}</div>
                    <p className="mt-3 text-sm leading-relaxed text-slate-600 dark:text-slate-300">{p.detail}</p>
                  </div>
                  <div className="mt-5 pt-3 border-t border-slate-200 dark:border-white/10 font-mono text-xs text-slate-500 dark:text-slate-400 break-all">
                    {p.endpoint}
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </main>

      <footer className="border-t border-slate-200 dark:border-white/10 mt-16">
        <div className="max-w-[1200px] mx-auto px-5 py-6 flex flex-wrap items-center justify-between gap-4 text-xs text-slate-500 dark:text-slate-400">
          <span>SONIQ · Native Android Kotlin Project Package</span>
          <button
            type="button"
            onClick={handleDownloadZip}
            disabled={isDownloading}
            className="text-violet-700 dark:text-violet-300 hover:underline cursor-pointer"
          >
            Download SONIQ-android-project.zip
          </button>
        </div>
      </footer>
    </div>
  );
}

import { Check, Copy, Download } from 'lucide-react';
import { useState } from 'react';
import type { ProjectFileEntry } from '../types/manifest';

interface CodeViewerProps {
  file: ProjectFileEntry;
}

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function CodeViewer({ file }: CodeViewerProps) {
  const [copied, setCopied] = useState(false);
  const lines = file.content.split('\n');

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(file.content);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  const handleDownloadSingle = () => {
    const blob = new Blob([file.content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = file.path.split('/').pop() || 'file.txt';
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="flex flex-col h-full min-h-[520px] border border-slate-200 dark:border-white/10 rounded-lg bg-white dark:bg-[#0D0B17] overflow-hidden">
      <div className="flex items-center justify-between gap-4 px-4 py-3 border-b border-slate-200 dark:border-white/10 bg-slate-50 dark:bg-[#120F20]">
        <div className="min-w-0">
          <div className="font-mono text-xs sm:text-sm font-medium text-slate-900 dark:text-slate-100 truncate">
            {file.path}
          </div>
          <div className="text-xs text-slate-500 dark:text-slate-400 tabular-nums mt-0.5">
            {file.lines.toLocaleString()} lines · {formatBytes(file.size)}
          </div>
        </div>
        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-md border border-slate-300 dark:border-white/15 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-white/10 transition-colors whitespace-nowrap shrink-0"
          >
            {copied ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
            {copied ? 'Copied' : 'Copy'}
          </button>
          <button
            type="button"
            onClick={handleDownloadSingle}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-md border border-slate-300 dark:border-white/15 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-white/10 transition-colors whitespace-nowrap shrink-0"
          >
            <Download className="w-3.5 h-3.5" />
            Save file
          </button>
        </div>
      </div>
      <div className="flex-1 overflow-auto p-4 text-[12.5px] leading-relaxed font-mono bg-[#FAFAFD] dark:bg-[#090712] text-slate-800 dark:text-slate-200">
        <table className="w-full border-collapse">
          <tbody>
            {lines.map((line, index) => (
              <tr key={index} className="hover:bg-violet-500/5">
                <td className="pr-4 text-right select-none align-top text-slate-400 dark:text-slate-600 tabular-nums w-12">
                  {index + 1}
                </td>
                <td className="whitespace-pre align-top">{line || ' '}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

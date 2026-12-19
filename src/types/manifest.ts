export interface ProjectFileEntry {
  path: string;
  size: number;
  lines: number;
  ext: string;
  content: string;
}

export interface ProjectManifest {
  projectName: string;
  tagline: string;
  platform: string;
  minSdk: number;
  targetSdk: number;
  versionName: string;
  fileCount: number;
  totalLines: number;
  archiveFile: string;
  archiveBytes: number;
  apkCompiledInSandbox: boolean;
  buildReason: string;
  files: ProjectFileEntry[];
}

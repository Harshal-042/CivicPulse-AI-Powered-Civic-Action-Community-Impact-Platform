import { ApiService } from '../services/api.service';

export function openProtectedUpload(api: ApiService, fileName: string, onError: (msg: string) => void): void {
  api.downloadUpload(fileName).subscribe({
    next: (blob) => {
      const url = URL.createObjectURL(blob);
      const win = window.open(url, '_blank', 'noopener');
      if (!win) {
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = fileName;
        anchor.click();
      }
      setTimeout(() => URL.revokeObjectURL(url), 60_000);
    },
    error: () => onError('Unable to load protected attachment.'),
  });
}

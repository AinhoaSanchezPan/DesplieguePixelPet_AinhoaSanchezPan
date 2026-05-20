import { environment } from '../../../environments/environment';

declare global {
  interface Window {
    __PIXELPET_CONFIG__?: {
      apiUrl?: string;
    };
  }
}

export function obtenerApiUrl(): string {
  const runtimeApiUrl = window.__PIXELPET_CONFIG__?.apiUrl?.trim();
  return runtimeApiUrl || environment.apiUrl;
}

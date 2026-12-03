declare global {
  interface Window {
    __STOCK_API_BASE__?: string;
  }
}

const configuredBase = window.__STOCK_API_BASE__?.trim().replace(/\/+$/, '') ?? '';

export const API_BASE = `${configuredBase}/api/v1`;

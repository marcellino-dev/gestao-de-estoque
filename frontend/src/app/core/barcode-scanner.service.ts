import { Injectable } from '@angular/core';
import { BrowserMultiFormatReader } from '@zxing/browser';
import { BarcodeFormat, DecodeHintType } from '@zxing/library';
import { Observable } from 'rxjs';

interface DetectedBarcode {
  rawValue: string;
}

interface NativeBarcodeDetector {
  detect(source: HTMLVideoElement): Promise<DetectedBarcode[]>;
}

interface NativeBarcodeDetectorConstructor {
  new (options?: { formats: string[] }): NativeBarcodeDetector;
  getSupportedFormats(): Promise<string[]>;
}

type BarcodeDetectorWindow = Window & {
  BarcodeDetector?: NativeBarcodeDetectorConstructor;
};

const SUPPORTED_NATIVE_FORMATS = [
  'ean_13',
  'ean_8',
  'upc_a',
  'code_128',
  'qr_code',
];

const ZXING_FORMATS = [
  BarcodeFormat.EAN_13,
  BarcodeFormat.EAN_8,
  BarcodeFormat.UPC_A,
  BarcodeFormat.CODE_128,
  BarcodeFormat.QR_CODE,
];

@Injectable({ providedIn: 'root' })
export class BarcodeScannerService {
  scan(video: HTMLVideoElement): Observable<string> {
    return new Observable<string>((subscriber) => {
      let stopped = false;
      let animationFrame: number | undefined;
      let stopFallback: (() => void) | undefined;

      const detectWithNativeApi = async (): Promise<boolean> => {
        const Detector = (window as BarcodeDetectorWindow).BarcodeDetector;
        if (!Detector) return false;

        let available: string[];
        try {
          available = await Detector.getSupportedFormats();
        } catch {
          return false;
        }
        if (SUPPORTED_NATIVE_FORMATS.some((format) => !available.includes(format))) return false;

        let detector: NativeBarcodeDetector;
        try {
          detector = new Detector({ formats: SUPPORTED_NATIVE_FORMATS });
        } catch {
          return false;
        }
        const detectFrame = async (): Promise<void> => {
          if (stopped) return;
          try {
            const results = await detector.detect(video);
            const code = results[0]?.rawValue;
            if (code) subscriber.next(code);
            if (!stopped) animationFrame = requestAnimationFrame(() => void detectFrame());
          } catch (error: unknown) {
            if (!stopped) subscriber.error(error);
          }
        };
        void detectFrame();
        return true;
      };

      const detectWithZxing = async (): Promise<void> => {
        const hints = new Map<DecodeHintType, unknown>([
          [DecodeHintType.POSSIBLE_FORMATS, ZXING_FORMATS],
          [DecodeHintType.TRY_HARDER, true],
        ]);
        const reader = new BrowserMultiFormatReader(hints, {
          delayBetweenScanAttempts: 180,
          delayBetweenScanSuccess: 180,
        });
        const controls = await reader.decodeFromVideoElement(
          video,
          (result, _error) => {
            if (!stopped && result) subscriber.next(result.getText());
          },
        );
        if (stopped) controls.stop();
        else stopFallback = controls.stop;
      };

      const start = async (): Promise<void> => {
        if (!await detectWithNativeApi()) await detectWithZxing();
      };
      void start().catch((error: unknown) => {
        if (!stopped) subscriber.error(error);
      });

      return () => {
        stopped = true;
        if (animationFrame !== undefined) cancelAnimationFrame(animationFrame);
        stopFallback?.();
      };
    });
  }
}

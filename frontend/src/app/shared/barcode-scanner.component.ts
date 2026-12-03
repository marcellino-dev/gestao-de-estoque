import {
  AfterViewInit,
  Component,
  ElementRef,
  EventEmitter,
  OnDestroy,
  Output,
  ViewChild,
  inject,
  signal,
} from '@angular/core';
import { Subscription } from 'rxjs';
import { BarcodeScannerService } from '../core/barcode-scanner.service';

interface TrackCapabilitiesWithTorch extends MediaTrackCapabilities {
  torch?: boolean;
}

@Component({
  standalone: true,
  selector: 'app-barcode-scanner',
  template: `
    <section class="scanner card" aria-label="Leitor de código">
      <div class="scanner-heading">
        <h2>Escanear código</h2>
        <button class="button button-quiet" type="button" (click)="close()">Fechar</button>
      </div>
      @if (error()) {
        <p class="notice notice-error" role="alert">{{ error() }}</p>
        <p class="muted">A câmera não está disponível. Digite o código no campo manual da tela.</p>
      } @else {
        <div class="video-frame">
          <video #video autoplay muted playsinline aria-label="Prévia da câmera"></video>
          <span class="scan-line" aria-hidden="true"></span>
        </div>
        <div class="scanner-controls">
          @if (cameras().length > 1) {
            <label>
              Câmera
              <select [value]="cameraId()" (change)="changeCamera($event)">
                @for (camera of cameras(); track camera.deviceId) {
                  <option [value]="camera.deviceId">{{ camera.label || 'Câmera' }}</option>
                }
              </select>
            </label>
          }
          @if (torchAvailable()) {
            <button class="button button-quiet" type="button" (click)="toggleTorch()">
              {{ torchOn() ? 'Desligar lanterna' : 'Ligar lanterna' }}
            </button>
          }
        </div>
        @if (torchError()) {
          <p class="notice notice-error" role="status">{{ torchError() }}</p>
        }
        <p class="muted">Centralize o código na moldura. Você também pode usar o campo manual.</p>
      }
    </section>
  `,
  styles: `
    .scanner { margin: 0 0 1rem; }
    .scanner-heading, .scanner-controls { align-items: center; display: flex; gap: 0.75rem; justify-content: space-between; }
    .scanner-heading h2 { font-size: 1.05rem; margin: 0; }
    .video-frame { background: #102a24; border-radius: 0.7rem; margin-top: 1rem; overflow: hidden; position: relative; }
    video { display: block; max-height: 55vh; object-fit: cover; width: 100%; }
    .scan-line { animation: scan 2s ease-in-out infinite; background: #91d6ad; height: 2px; left: 8%; position: absolute; right: 8%; top: 50%; }
    .scanner-controls { justify-content: flex-start; margin-top: 0.75rem; }
    .scanner-controls label { align-items: center; display: flex; gap: 0.5rem; }
    .scanner-controls select { max-width: 14rem; }
    @keyframes scan { 50% { transform: translateY(3.5rem); } }
    @media (prefers-reduced-motion: reduce) { .scan-line { animation: none; } }
  `,
})
export class BarcodeScannerComponent implements AfterViewInit, OnDestroy {
  private readonly scanner = inject(BarcodeScannerService);
  private scanSubscription?: Subscription;
  private stream?: MediaStream;
  private cameraRequestId = 0;
  private lastCode = '';
  private lastReadAt = 0;

  @ViewChild('video') private videoRef?: ElementRef<HTMLVideoElement>;
  @Output() readonly codeRead = new EventEmitter<string>();
  @Output() readonly closed = new EventEmitter<void>();

  readonly error = signal('');
  readonly cameras = signal<MediaDeviceInfo[]>([]);
  readonly cameraId = signal('');
  readonly torchAvailable = signal(false);
  readonly torchOn = signal(false);
  readonly torchError = signal('');

  ngAfterViewInit(): void {
    void this.startCamera();
  }

  ngOnDestroy(): void {
    this.stopCamera();
  }

  close(): void {
    this.stopCamera();
    this.closed.emit();
  }

  changeCamera(event: Event): void {
    const select = event.target;
    if (select instanceof HTMLSelectElement) void this.startCamera(select.value);
  }

  async toggleTorch(): Promise<void> {
    const track = this.stream?.getVideoTracks()[0];
    if (!track) return;
    const enabled = !this.torchOn();
    try {
      await track.applyConstraints({
        advanced: [{ torch: enabled } as MediaTrackConstraintSet],
      });
      this.torchOn.set(enabled);
    } catch {
      this.torchError.set('Não foi possível alterar a lanterna desta câmera.');
    }
  }

  private async startCamera(deviceId?: string): Promise<void> {
    this.stopCamera();
    const requestId = ++this.cameraRequestId;
    this.error.set('');
    this.torchError.set('');
    if (!this.isSecureContext()) {
      this.error.set('A câmera exige HTTPS ou localhost. Digite o código no campo manual.');
      return;
    }
    if (!navigator.mediaDevices?.getUserMedia) {
      this.error.set('Este navegador não oferece acesso à câmera. Digite o código manualmente.');
      return;
    }

    try {
      const video = this.videoRef?.nativeElement;
      if (!video) return;
      const stream = await navigator.mediaDevices.getUserMedia({
        audio: false,
        video: deviceId
          ? { deviceId: { exact: deviceId } }
          : { facingMode: { ideal: 'environment' } },
      });
      if (requestId !== this.cameraRequestId) {
        stream.getTracks().forEach((track) => track.stop());
        return;
      }
      this.stream = stream;
      video.srcObject = stream;
      await video.play();
      if (requestId !== this.cameraRequestId) return;

      const track = stream.getVideoTracks()[0];
      this.cameraId.set(track.getSettings().deviceId ?? deviceId ?? '');
      this.torchAvailable.set(this.supportsTorch(track));
      const cameras = (await navigator.mediaDevices.enumerateDevices())
        .filter((device) => device.kind === 'videoinput');
      if (requestId !== this.cameraRequestId) return;
      this.cameras.set(cameras);

      this.scanSubscription = this.scanner.scan(video).subscribe({
        next: (code) => this.onCode(code),
        error: (error: unknown) => {
          this.error.set(this.cameraErrorMessage(error));
          this.stopCamera();
        },
      });
    } catch (error: unknown) {
      if (requestId !== this.cameraRequestId) return;
      this.error.set(this.cameraErrorMessage(error));
      this.stopCamera();
    }
  }

  private onCode(code: string): void {
    const now = Date.now();
    if (code === this.lastCode && now - this.lastReadAt < 1500) return;
    this.lastCode = code;
    this.lastReadAt = now;
    if (typeof navigator.vibrate === 'function') navigator.vibrate(80);
    this.codeRead.emit(code);
    this.close();
  }

  private supportsTorch(track: MediaStreamTrack): boolean {
    if (typeof track.getCapabilities !== 'function') return false;
    try {
      const capabilities = track.getCapabilities() as TrackCapabilitiesWithTorch;
      return capabilities.torch === true;
    } catch {
      return false;
    }
  }

  private isSecureContext(): boolean {
    return window.isSecureContext
      || location.hostname === 'localhost'
      || location.hostname === '127.0.0.1';
  }

  private cameraErrorMessage(error: unknown): string {
    if (error instanceof DOMException) {
      if (error.name === 'NotAllowedError' || error.name === 'PermissionDeniedError') {
        return 'Permissão da câmera negada. Libere a câmera no navegador ou digite o código manualmente.';
      }
      if (error.name === 'NotFoundError' || error.name === 'DevicesNotFoundError') {
        return 'Nenhuma câmera foi encontrada. Digite o código manualmente.';
      }
      if (error.name === 'NotReadableError') {
        return 'A câmera está em uso por outro aplicativo. Feche-o ou digite o código manualmente.';
      }
    }
    return 'Não foi possível iniciar a câmera. Digite o código manualmente.';
  }

  private stopCamera(): void {
    this.cameraRequestId += 1;
    this.scanSubscription?.unsubscribe();
    this.scanSubscription = undefined;
    this.stream?.getTracks().forEach((track) => track.stop());
    this.stream = undefined;
    const video = this.videoRef?.nativeElement;
    if (video) video.srcObject = null;
    this.torchOn.set(false);
  }
}

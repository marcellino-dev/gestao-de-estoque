import { TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';
import { BarcodeScannerService } from '../core/barcode-scanner.service';
import { BarcodeScannerComponent } from './barcode-scanner.component';

describe('BarcodeScannerComponent', () => {
  let scanner: jasmine.SpyObj<BarcodeScannerService>;
  let codes: Subject<string>;
  let stream: MediaStream;
  let track: MediaStreamTrack;

  beforeEach(async () => {
    scanner = jasmine.createSpyObj<BarcodeScannerService>('BarcodeScannerService', ['scan']);
    codes = new Subject<string>();
    scanner.scan.and.returnValue(codes.asObservable());

    track = {
      getSettings: () => ({ deviceId: 'camera-1' }),
      getCapabilities: () => ({}),
      stop: jasmine.createSpy('stop'),
    } as unknown as MediaStreamTrack;
    stream = new MediaStream();
    spyOn(stream, 'getVideoTracks').and.returnValue([track]);
    spyOn(stream, 'getTracks').and.returnValue([track]);

    await TestBed.configureTestingModule({
      imports: [BarcodeScannerComponent],
      providers: [{ provide: BarcodeScannerService, useValue: scanner }],
    }).compileComponents();
  });

  it('emits a decoded code once and stops the stream after the first read', async () => {
    spyOn(navigator.mediaDevices, 'getUserMedia').and.returnValue(Promise.resolve(stream));
    spyOn(navigator.mediaDevices, 'enumerateDevices').and.returnValue(Promise.resolve([]));
    spyOn(HTMLMediaElement.prototype, 'play').and.returnValue(Promise.resolve());
    const fixture = TestBed.createComponent(BarcodeScannerComponent);
    const codeRead = jasmine.createSpy('codeRead');
    fixture.componentInstance.codeRead.subscribe(codeRead);
    fixture.detectChanges();
    await fixture.whenStable();

    codes.next('EAN-13');
    codes.next('EAN-13');

    expect(codeRead).toHaveBeenCalledOnceWith('EAN-13');
    expect(track.stop).toHaveBeenCalled();
  });

  it('shows a manual-entry fallback when camera permission is denied', async () => {
    spyOn(navigator.mediaDevices, 'getUserMedia')
      .and.returnValue(Promise.reject(new DOMException('Denied', 'NotAllowedError')));
    const fixture = TestBed.createComponent(BarcodeScannerComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Permissão da câmera negada');
    expect(fixture.nativeElement.textContent).toContain('campo manual');
  });

  it('stops every camera track when the scanner component is destroyed', async () => {
    spyOn(navigator.mediaDevices, 'getUserMedia').and.returnValue(Promise.resolve(stream));
    spyOn(navigator.mediaDevices, 'enumerateDevices').and.returnValue(Promise.resolve([]));
    spyOn(HTMLMediaElement.prototype, 'play').and.returnValue(Promise.resolve());
    const fixture = TestBed.createComponent(BarcodeScannerComponent);
    fixture.detectChanges();
    await fixture.whenStable();

    fixture.destroy();

    expect(track.stop).toHaveBeenCalled();
  });
});

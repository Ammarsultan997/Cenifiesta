import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  OnDestroy,
  Output,
  SimpleChanges
} from '@angular/core';

const SIM_MS = [850, 950, 800];

@Component({
  selector: 'app-mock-payment-panel',
  templateUrl: './mock-payment-panel.component.html',
  styleUrls: ['./mock-payment-panel.component.css']
})
export class MockPaymentPanelComponent implements OnDestroy, OnChanges {
  @Input() amount = 0;
  @Input() currencyCode = 'USD';
  /** Parent HTTP request in flight after {@link pay} is emitted. */
  @Input() busy = false;
  @Input() subtitle = 'Demo checkout — card data stays in your browser; no real charges.';
  @Input() flowError: string | null = null;

  @Output() pay = new EventEmitter<void>();
  @Output() abandon = new EventEmitter<void>();

  cardDigits = '';
  cardholderName = '';
  expiry = '';
  cvv = '';
  billingZip = '';
  agreeTerms = false;

  /** 0..2 while simulating bank steps; -1 idle. */
  simStep = -1;
  private timers: ReturnType<typeof setTimeout>[] = [];

  ngOnChanges(changes: SimpleChanges): void {
    const fe = changes['flowError'];
    if (fe && fe.currentValue) {
      this.clearSimulation();
    }
  }

  ngOnDestroy(): void {
    this.clearTimers();
  }

  get cardNumberFormatted(): string {
    return this.cardDigits.replace(/(\d{4})(?=\d)/g, '$1 ').trim();
  }

  setCardNumberFromInput(value: string): void {
    this.cardDigits = value.replace(/\D/g, '').slice(0, 16);
  }

  onExpiryChange(raw: string): void {
    const d = raw.replace(/\D/g, '').slice(0, 4);
    if (d.length <= 2) {
      this.expiry = d;
    } else {
      this.expiry = d.slice(0, 2) + '/' + d.slice(2);
    }
  }

  get cardBrandLabel(): string {
    const f = this.cardDigits.charAt(0);
    if (f === '4') {
      return 'Visa';
    }
    if (f === '5') {
      return 'Mastercard';
    }
    if (f === '3') {
      return 'Amex / other';
    }
    return 'Debit / credit';
  }

  get formUnlocked(): boolean {
    return this.simStep < 0 && !this.busy;
  }

  get canSubmit(): boolean {
    return this.formUnlocked && this.formValid;
  }

  get formValid(): boolean {
    const zip = this.billingZip.trim();
    const zipOk = zip.length === 0 || /^\d{5}(-\d{4})?$/.test(zip);
    return (
      this.cardDigits.length === 16 &&
      this.luhnOk(this.cardDigits) &&
      this.expiryValid() &&
      /^[0-9]{3,4}$/.test(this.cvv.trim()) &&
      this.cardholderName.trim().length >= 2 &&
      zipOk &&
      this.agreeTerms
    );
  }

  simLabel(i: number): string {
    const labels = ['Securing your details…', 'Contacting payment gateway…', 'Waiting for authorization…'];
    return labels[i] ?? '';
  }

  isStepActive(i: number): boolean {
    return this.simStep === i;
  }

  isStepDone(i: number): boolean {
    return this.simStep > i;
  }

  startCheckout(): void {
    if (!this.canSubmit) {
      return;
    }
    this.clearTimers();
    let i = 0;
    const run = () => {
      if (i < SIM_MS.length) {
        this.simStep = i;
        const t = setTimeout(() => {
          i++;
          run();
        }, SIM_MS[i]);
        this.timers.push(t);
      } else {
        this.simStep = -1;
        this.pay.emit();
      }
    };
    run();
  }

  stopAndGoBack(): void {
    if (this.busy) {
      return;
    }
    if (this.simStep >= 0) {
      this.clearSimulation();
      return;
    }
    this.abandon.emit();
  }

  private clearSimulation(): void {
    this.clearTimers();
    this.simStep = -1;
  }

  private clearTimers(): void {
    this.timers.forEach(clearTimeout);
    this.timers = [];
  }

  private expiryValid(): boolean {
    const m = /^(\d{2})\/(\d{2})$/.exec(this.expiry.trim());
    if (!m) {
      return false;
    }
    const mm = parseInt(m[1], 10);
    const yy = parseInt(m[2], 10);
    if (mm < 1 || mm > 12) {
      return false;
    }
    const now = new Date();
    const fullY = 2000 + yy;
    const lastMs = new Date(fullY, mm, 0, 23, 59, 59, 999).getTime();
    return lastMs >= now.getTime();
  }

  private luhnOk(num: string): boolean {
    let sum = 0;
    let alt = false;
    for (let i = num.length - 1; i >= 0; i--) {
      let n = parseInt(num.charAt(i), 10);
      if (alt) {
        n *= 2;
        if (n > 9) {
          n -= 9;
        }
      }
      sum += n;
      alt = !alt;
    }
    return sum % 10 === 0;
  }
}

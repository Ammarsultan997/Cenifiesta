import { HttpErrorResponse } from '@angular/common/http';
import { MyOrderDetails } from './myorders.model';

/** Matches server rule: cancel allowed only while showtime is at least {@code h} hours in the future. */
export function userMayCancelByPolicy(order: MyOrderDetails, cancelBeforeShowtimeHours: number): boolean {
  if (order.ticketActive === false) {
    return false;
  }
  if (order.orderStatus !== 'Pending' && order.orderStatus !== 'Completed') {
    return false;
  }
  if (!order.movieTicket?.showTime) {
    return true;
  }
  const show = new Date(order.movieTicket.showTime);
  const now = new Date();
  if (show.getTime() <= now.getTime()) {
    return false;
  }
  return show.getTime() >= now.getTime() + cancelBeforeShowtimeHours * 3600000;
}

/** Last moment (server clock) until which self-service cancel remains allowed; after this, request is rejected. */
export function cancellationWindowDeadline(order: MyOrderDetails, cancelBeforeShowtimeHours: number): Date | null {
  if (!order.movieTicket?.showTime) {
    return null;
  }
  const show = new Date(order.movieTicket.showTime);
  return new Date(show.getTime() - cancelBeforeShowtimeHours * 3600000);
}

export type CancelEligibility = 'eligible' | 'no_showtime' | 'show_passed' | 'too_close' | 'wrong_status';

export function cancelEligibility(order: MyOrderDetails, cancelBeforeShowtimeHours: number): CancelEligibility {
  if (order.ticketActive === false) {
    return 'wrong_status';
  }
  if (order.orderStatus !== 'Pending' && order.orderStatus !== 'Completed') {
    return 'wrong_status';
  }
  if (!order.movieTicket?.showTime) {
    return 'no_showtime';
  }
  const show = new Date(order.movieTicket.showTime);
  const now = new Date();
  if (show.getTime() <= now.getTime()) {
    return 'show_passed';
  }
  if (show.getTime() < now.getTime() + cancelBeforeShowtimeHours * 3600000) {
    return 'too_close';
  }
  return 'eligible';
}

export function cancelEligibilityMessage(
  status: CancelEligibility,
  cancelBeforeShowtimeHours: number
): string {
  switch (status) {
    case 'eligible':
      return '';
    case 'no_showtime':
      return 'No show time on record; the server will still validate cancel.';
    case 'show_passed':
      return 'This show has already started or ended.';
    case 'too_close':
      return `Cancellation is only allowed at least ${cancelBeforeShowtimeHours} hour(s) before showtime.`;
    default:
      return '';
  }
}

/** Human-readable countdown until the cancellation cutoff (showtime − policy hours). */
export function formatCancelWindowRemaining(order: MyOrderDetails, cancelBeforeShowtimeHours: number): string {
  if (!userMayCancelByPolicy(order, cancelBeforeShowtimeHours)) {
    return '';
  }
  const deadline = cancellationWindowDeadline(order, cancelBeforeShowtimeHours);
  if (!deadline) {
    return '';
  }
  const ms = deadline.getTime() - Date.now();
  if (ms <= 0) {
    return '';
  }
  const totalSec = Math.floor(ms / 1000);
  const h = Math.floor(totalSec / 3600);
  const m = Math.floor((totalSec % 3600) / 60);
  const s = totalSec % 60;
  if (h > 0) {
    return `${h}h ${m}m ${s}s left to cancel`;
  }
  if (m > 0) {
    return `${m}m ${s}s left to cancel`;
  }
  return `${s}s left to cancel`;
}

export function extractApiErrorMessage(err: HttpErrorResponse, fallback: string): string {
  const e = err.error;
  if (e && typeof e === 'object' && 'message' in e && typeof (e as { message: unknown }).message === 'string') {
    return (e as { message: string }).message;
  }
  if (typeof e === 'string' && e.trim()) {
    return e;
  }
  return fallback;
}

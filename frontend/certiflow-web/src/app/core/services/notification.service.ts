import { Injectable } from '@angular/core';
import { MatSnackBar, MatSnackBarConfig } from '@angular/material/snack-bar';

@Injectable({
  providedIn: 'root',
})
export class NotificationService {
  constructor(private snackBar: MatSnackBar) {}

  success(message: string, duration = 4000): void {
    this.show(message, 'success-snackbar', duration);
  }

  error(message: string, duration = 6000): void {
    this.show(message, 'error-snackbar', duration);
  }

  warning(message: string, duration = 5000): void {
    this.show(message, 'warning-snackbar', duration);
  }

  info(message: string, duration = 4000): void {
    this.show(message, 'info-snackbar', duration);
  }

  private show(message: string, panelClass: string, duration: number): void {
    const config: MatSnackBarConfig = {
      duration,
      panelClass: [panelClass],
      horizontalPosition: 'end',
      verticalPosition: 'top',
    };
    this.snackBar.open(message, 'Close', config);
  }
}

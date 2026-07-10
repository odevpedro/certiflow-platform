import { Component, Input, Output, EventEmitter } from '@angular/core';

@Component({
  selector: 'app-empty-state',
  templateUrl: './empty-state.component.html',
  styles: [
    `
      .empty-state {
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        padding: 48px 24px;
        text-align: center;
      }
      .empty-icon {
        font-size: 64px;
        width: 64px;
        height: 64px;
        color: rgba(0, 0, 0, 0.2);
        margin-bottom: 16px;
      }
      .empty-title {
        font-size: 18px;
        font-weight: 500;
        color: rgba(0, 0, 0, 0.6);
        margin: 0 0 8px;
      }
      .empty-description {
        font-size: 14px;
        color: rgba(0, 0, 0, 0.4);
        margin: 0 0 24px;
        max-width: 400px;
        line-height: 1.5;
      }
    `,
  ],
})
export class EmptyStateComponent {
  @Input() icon = 'inbox';
  @Input() title = 'No data found';
  @Input() description = '';
  @Input() actionText = '';
  @Output() action = new EventEmitter<void>();

  onAction(): void {
    this.action.emit();
  }
}

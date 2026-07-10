import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-page-header',
  templateUrl: './page-header.component.html',
  styles: [
    `
      .page-header {
        display: flex;
        align-items: flex-start;
        justify-content: space-between;
        margin-bottom: 24px;
        flex-wrap: wrap;
        gap: 12px;
      }
      .page-header-text h1 {
        font-size: 24px;
        font-weight: 500;
        margin: 0 0 4px 0;
        color: rgba(0, 0, 0, 0.87);
      }
      .page-header-text p {
        font-size: 14px;
        color: rgba(0, 0, 0, 0.54);
        margin: 0;
      }
      .page-header-actions {
        display: flex;
        gap: 8px;
        align-items: center;
      }
      @media (max-width: 599px) {
        .page-header {
          flex-direction: column;
        }
        .page-header-text h1 {
          font-size: 20px;
        }
      }
    `,
  ],
})
export class PageHeaderComponent {
  @Input() title = '';
  @Input() subtitle = '';
}

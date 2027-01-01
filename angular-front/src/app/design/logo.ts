import { Component, input } from '@angular/core';

let nextId = 0;

@Component({
  selector: 'app-logo',
  template: `
    <svg [attr.width]="size()" [attr.height]="size()" viewBox="-50 -50 100 100" aria-hidden="true">
      <defs>
        <linearGradient [attr.id]="gradientId">
          <stop offset="0" stop-color="#8F7BFF" />
          <stop offset=".55" stop-color="#FF8FD0" />
          <stop offset="1" stop-color="#FFBE7A" />
        </linearGradient>
        <clipPath [attr.id]="clipId"><path [attr.d]="top" /></clipPath>
      </defs>
      <g transform="translate(4 0)">
        @if (plain()) {
          <path [attr.d]="top" fill="currentColor" />
          <path [attr.d]="bottom" fill="currentColor" opacity=".62" />
        } @else {
          <path [attr.d]="bottom" [attr.fill]="'url(#' + gradientId + ')'" />
          <path [attr.d]="top" fill="#2436FF" />
          <path [attr.d]="bottom" [attr.clip-path]="'url(#' + clipId + ')'" fill="#0A1270" />
        }
      </g>
    </svg>
    <span [style.font-size.px]="size() * 0.63">ebank</span>
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      line-height: 1;
      font-weight: 600;
      letter-spacing: -0.045em;
    }
  `,
})
export class Logo {
  readonly size = input(40);
  readonly plain = input(false);

  protected readonly gradientId = `logo-gradient-${nextId}`;
  protected readonly clipId = `logo-clip-${nextId++}`;
  protected readonly top = 'M-34 -44H-4A27 27 0 0 1 -4 10H-7A27 27 0 0 1 -34 -17Z';
  protected readonly bottom = 'M-34 17A27 27 0 0 1 -7 -10H11A27 27 0 0 1 11 44H-34Z';
}

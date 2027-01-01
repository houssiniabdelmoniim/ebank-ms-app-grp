export const PALETTES = {
  current: ['#BFE4FF', '#2436FF', '#7D6BFF', '#FF8FD0', '#FFBE7A'],
  saving: ['#FFE3B8', '#FFB27D', '#FF8FD0', '#9A8BFF', '#BFE4FF'],
  accepted: ['#C9F7E6', '#22C3A0', '#2436FF', '#8F7BFF', '#BFE4FF'],
  refused: ['#FFE0D2', '#F2A3B5', '#A3A9DE', '#6B77BC', '#DCE2F7'],
} as const;

export type PaletteName = keyof typeof PALETTES;

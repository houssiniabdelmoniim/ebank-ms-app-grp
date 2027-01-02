// Mot, icône et couleurs de chaque statut, les mêmes sur toutes les pages de crédit
export const CREDIT_STATUS = {
  PENDING: { label: 'en attente', icon: 'bi-hourglass-split', palette: 'current' },
  ACCEPTED: { label: 'acceptée', icon: 'bi-check-lg', palette: 'accepted' },
  REFUSED: { label: 'refusée', icon: 'bi-x-lg', palette: 'refused' },
} as const;

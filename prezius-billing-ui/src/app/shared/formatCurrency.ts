export function formatCurrency(amount: number): string {
  if (amount == 0) {
    return '-';
  }
  return 'CHF ' + amount.toFixed(2);
}

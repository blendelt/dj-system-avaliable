/** Regras da curva de energia (as mesmas do backend, para desenhar e posicionar as faixas). */

export const clamp = (v: number, min: number, max: number) => Math.max(min, Math.min(max, v));

/** Energia da curva numa posição do set (0 = início, 1 = fim), com interpolação linear. */
export function energyAt(curve: number[], position: number): number {
  const segments = curve.length - 1;
  const x = clamp(position, 0, 1) * segments;
  const i = Math.min(Math.floor(x), segments - 1);
  const a = curve[i] ?? 0;
  const b = curve[i + 1] ?? a;
  return a + (b - a) * (x - i);
}

/** Minuto em que a faixa de índice {@code index} começa, num set de {@code count} faixas. */
export const slotStart = (index: number, count: number, durationMinutes: number) =>
  count > 0 ? (index * durationMinutes) / count : 0;

/** 75 → "1:15". */
export function formatClock(minutes: number): string {
  const total = Math.round(minutes);
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, "0")}`;
}

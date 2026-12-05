import { useEffect, useRef, useState, type KeyboardEvent, type PointerEvent } from "react";
import { clamp, energyAt, formatClock } from "../domain/energy";
import type { Track } from "../domain/types";
import { COLORS } from "../domain/colors";

interface Props {
  curve: number[];
  durationMinutes: number;
  tracks: Track[];
  onChange: (curve: number[]) => void;
}

const PAD = { top: 14, right: 14, bottom: 28 };

/** Curva de energia arrastável; as faixas do crate aparecem como pontos numerados. */
export function EnergyCurveChart({ curve, durationMinutes, tracks, onChange }: Props) {
  const svgRef = useRef<SVGSVGElement>(null);
  const [size, setSize] = useState({ width: 0, height: 0 });
  const [dragging, setDragging] = useState<number | null>(null);

  useEffect(() => {
    const svg = svgRef.current;
    if (!svg) return;
    const observer = new ResizeObserver(([entry]) => {
      if (entry) setSize({ width: entry.contentRect.width, height: entry.contentRect.height });
    });
    observer.observe(svg);
    return () => observer.disconnect();
  }, []);

  const { width, height } = size;
  const left = width < 520 ? 22 : 34;
  const x = (t: number) => left + t * (width - left - PAD.right);
  const y = (e: number) => PAD.top + ((10 - e) / 9) * (height - PAD.top - PAD.bottom);
  const energyFromY = (py: number) => clamp(10 - ((py - PAD.top) / (height - PAD.top - PAD.bottom)) * 9, 1, 10);

  const setPoint = (index: number, value: number) =>
    onChange(curve.map((p, i) => (i === index ? Math.round(clamp(value, 1, 10) * 2) / 2 : p)));

  const onPointerMove = (event: PointerEvent<SVGSVGElement>) => {
    if (dragging === null || !svgRef.current) return;
    setPoint(dragging, energyFromY(event.clientY - svgRef.current.getBoundingClientRect().top));
  };

  const onKeyDown = (index: number) => (event: KeyboardEvent<SVGCircleElement>) => {
    const delta = { ArrowUp: 0.5, ArrowRight: 0.5, ArrowDown: -0.5, ArrowLeft: -0.5 }[event.key];
    if (delta === undefined) return;
    event.preventDefault();
    setPoint(index, (curve[index] ?? 5) + delta);
  };

  const segments = curve.length - 1;
  const points = curve.map((e, i) => [x(i / segments), y(e)] as const);
  const path = smoothPath(points);
  const ticks = width < 520 ? [0, 0.5, 1] : [0, 0.25, 0.5, 0.75, 1];

  return (
    <div className="fig">
      <svg ref={svgRef} role="img" aria-label="Curva de energia do set"
        onPointerMove={onPointerMove} onPointerUp={() => setDragging(null)} onPointerCancel={() => setDragging(null)}>
        {width > 0 && (
          <>
            <defs>
              <linearGradient id="curveFill" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0" stopColor="var(--acc)" stopOpacity=".45" />
                <stop offset="1" stopColor="var(--acc)" stopOpacity="0" />
              </linearGradient>
            </defs>
            {[2, 4, 6, 8, 10].map((e) => (
              <g key={e}>
                <line x1={left} x2={width - PAD.right} y1={y(e)} y2={y(e)} stroke="var(--line)" strokeDasharray="2 5" />
                <text x={left - 8} y={y(e) + 4} fill="var(--mute)" fontSize="12" textAnchor="end">{e}</text>
              </g>
            ))}
            {ticks.map((t) => (
              <text key={t} x={x(t)} y={height - 8} fill="var(--mute)" fontSize="12"
                textAnchor={t === 0 ? "start" : t === 1 ? "end" : "middle"}>
                {formatClock(t * durationMinutes)}
              </text>
            ))}
            <path d={`${path} L${x(1)},${y(1)} L${x(0)},${y(1)} Z`} fill="url(#curveFill)" />
            <path d={path} fill="none" stroke="var(--acc)" strokeWidth="3" strokeLinecap="round" />
            {tracks.map((track, i) => {
              const t = (i + 0.5) / tracks.length;
              const cx = x(t);
              const cy = y(clamp(track.energy ?? energyAt(curve, t), 1, 10));
              return (
                <g key={`${track.artist}-${track.title}-${i}`}>
                  <circle cx={cx} cy={cy} r="10" fill={track.color ? COLORS[track.color].hex : "var(--ink)"}>
                    <title>{`${i + 1}. ${track.artist} – ${track.title}${track.color ? ` · ${COLORS[track.color].label}` : ""}${track.stars ? ` · ${track.stars}★` : ""}`}</title>
                  </circle>
                  <text x={cx} y={cy + 4} fontSize="11" fontWeight="700" textAnchor="middle" fill="var(--bg)">{i + 1}</text>
                </g>
              );
            })}
            {points.map(([cx, cy], i) => (
              <circle key={i} cx={cx} cy={cy} r={tracks.length ? 7 : 10} tabIndex={0} role="slider"
                aria-label={`Energia no ponto ${i + 1}`} aria-valuemin={1} aria-valuemax={10} aria-valuenow={curve[i]}
                fill="var(--bg)" stroke="var(--acc)" strokeWidth="3" style={{ cursor: "ns-resize" }}
                onPointerDown={(e) => { svgRef.current?.setPointerCapture(e.pointerId); setDragging(i); }}
                onKeyDown={onKeyDown(i)} />
            ))}
          </>
        )}
      </svg>
    </div>
  );
}

/** Curva suave (Catmull-Rom → Bézier) passando por todos os pontos. */
function smoothPath(points: ReadonlyArray<readonly [number, number]>): string {
  if (!points.length) return "";
  const at = (i: number) => points[Math.max(0, Math.min(points.length - 1, i))]!;
  let d = `M${at(0)[0]},${at(0)[1]}`;
  for (let i = 0; i < points.length - 1; i++) {
    const [a, b, c, n] = [at(i - 1), at(i), at(i + 1), at(i + 2)];
    d += ` C${b[0] + (c[0] - a[0]) / 6},${b[1] + (c[1] - a[1]) / 6} ${c[0] - (n[0] - b[0]) / 6},${c[1] - (n[1] - b[1]) / 6} ${c[0]},${c[1]}`;
  }
  return d;
}

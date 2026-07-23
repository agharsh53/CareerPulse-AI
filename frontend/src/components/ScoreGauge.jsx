import { useEffect, useState } from 'react';
import { Box, Typography } from '@mui/material';
import { scoreColorHex } from '../utils/scoreColor';

const RADIUS = 80;
const CIRCUMFERENCE = 2 * Math.PI * RADIUS;
const HALF_CIRCUMFERENCE = CIRCUMFERENCE / 2;

function interpretation(score) {
  if (score >= 80) return 'Excellent';
  if (score >= 60) return 'Good, with room to grow';
  return 'Needs improvement';
}

/**
 * Semicircular "vital sign" gauge for the ATS score — continues the
 * pulse/health motif established in the Phase 12 auth branding, rather
 * than an arbitrary progress ring.
 *
 * Built with a stroke-dasharray + 180° rotation technique rather than
 * hand-computed SVG arc path math (M/A commands) — that first version
 * had a large-arc-flag/sweep-flag bug that rendered as two tiny
 * disconnected hooks instead of a connected arc. A dasharray on a
 * <circle> is far less error-prone for a semicircle: draw exactly half
 * the circle's circumference, then rotate 180° so that half lands on
 * top instead of on the bottom (a circle's default dash starts at the
 * 3 o'clock point and runs clockwise, which traces the *bottom* half
 * first — rotating 180° flips which half is visible).
 *
 * @param {{score: number, label?: string}} props
 */
export function ScoreGauge({ score, label = 'ATS Score' }) {
  const clamped = Math.max(0, Math.min(100, score ?? 0));
  const color = scoreColorHex(clamped);
  const valueLength = (clamped / 100) * HALF_CIRCUMFERENCE;

  // Count up on mount rather than snapping straight to the final value —
  // a small "vital sign" touch, skipped entirely for reduced-motion users.
  const prefersReducedMotion =
    typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
  const [displayScore, setDisplayScore] = useState(prefersReducedMotion ? clamped : 0);

  useEffect(() => {
    if (prefersReducedMotion) {
      setDisplayScore(clamped);
      return;
    }
    const durationMs = 900;
    const start = performance.now();
    let frameId;

    function tick(now) {
      const progress = Math.min(1, (now - start) / durationMs);
      const eased = 1 - Math.pow(1 - progress, 3); // ease-out cubic
      setDisplayScore(Math.round(eased * clamped));
      if (progress < 1) frameId = requestAnimationFrame(tick);
    }
    frameId = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frameId);
  }, [clamped]); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <Box sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
      <Box component="svg" viewBox="0 0 200 115" sx={{ width: '100%', maxWidth: 260 }}>
        <circle
          cx="100"
          cy="100"
          r={RADIUS}
          fill="none"
          stroke="#E2E8F0"
          strokeWidth="16"
          strokeLinecap="round"
          strokeDasharray={`${HALF_CIRCUMFERENCE} ${CIRCUMFERENCE}`}
          transform="rotate(180 100 100)"
        />
        <circle
          cx="100"
          cy="100"
          r={RADIUS}
          fill="none"
          stroke={color}
          strokeWidth="16"
          strokeLinecap="round"
          strokeDasharray={`${valueLength} ${CIRCUMFERENCE}`}
          transform="rotate(180 100 100)"
          style={{ transition: 'stroke-dasharray 0.3s ease-out' }}
        />
        <text
          x="100"
          y="88"
          textAnchor="middle"
          fontSize="34"
          fontWeight="700"
          fontFamily='"Space Grotesk", sans-serif'
          fill="#0F172A"
        >
          {displayScore}
        </text>
        <text x="100" y="106" textAnchor="middle" fontSize="11" fill="#64748B">
          out of 100
        </text>
      </Box>
      <Typography variant="subtitle2" color="text.secondary" fontWeight={600} sx={{ mt: -0.5 }}>
        {label}
      </Typography>
      <Typography variant="caption" sx={{ color, fontWeight: 600, mt: 0.25 }}>
        {interpretation(clamped)}
      </Typography>
    </Box>
  );
}

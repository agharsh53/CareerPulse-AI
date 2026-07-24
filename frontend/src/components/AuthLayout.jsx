import { Box, Stack, Typography } from '@mui/material';
import MonitorHeartRoundedIcon from '@mui/icons-material/MonitorHeartRounded';

/**
 * Signature element: an ECG-style line that resolves into a rising
 * trend — literalizes "CareerPulse" (the pulse) and the product's ATS
 * score (the uptrend) in one motif. Draws itself in once on mount via
 * a stroke-dashoffset animation; respects prefers-reduced-motion.
 */
function PulseLine() {
  return (
    <Box
      component="svg"
      viewBox="0 0 400 120"
      sx={{
        width: '100%',
        maxWidth: 420,
        height: 'auto',
        '@media (prefers-reduced-motion: no-preference)': {
          '& .pulse-path': {
            strokeDasharray: 900,
            strokeDashoffset: 900,
            animation: 'draw-pulse 1.8s ease-out forwards',
          },
          '& .pulse-dot': {
            opacity: 0,
            animation: 'fade-in-dot 0.6s ease-out 1.6s forwards',
          },
        },
        '@keyframes draw-pulse': {
          to: { strokeDashoffset: 0 },
        },
        '@keyframes fade-in-dot': {
          to: { opacity: 1 },
        },
      }}
    >
      <path
        className="pulse-path"
        d="M0,72 L58,72 L74,30 L90,112 L106,72 L158,72 L188,66 L218,50 L248,56 L278,34 L308,40 L338,16 L398,4"
        fill="none"
        stroke="white"
        strokeWidth="3"
        strokeLinecap="round"
        strokeLinejoin="round"
        opacity="0.9"
      />
      <circle className="pulse-dot" cx="398" cy="4" r="6" fill="#F59E0B" />
    </Box>
  );
}

export function AuthLayout({ eyebrow, title, subtitle, children }) {
  return (
    <Box sx={{ display: 'flex', flexDirection: { xs: 'column', md: 'row' }, minHeight: '100vh', bgcolor: 'background.default' }}>
      {/* Brand panel — full left column on desktop, slim top band on mobile */}
      <Box
        sx={{
          display: 'flex',
          flexDirection: 'column',
          justifyContent: { xs: 'center', md: 'space-between' },
          width: { xs: '100%', md: '42%' },
          minHeight: { xs: 180, md: '100vh' },
          px: { xs: 3, md: 6 },
          py: { xs: 3, md: 6 },
          background: 'linear-gradient(160deg, #0EA5A4 0%, #0B8483 55%, #0F172A 100%)',
          color: 'white',
        }}
      >
        <Stack direction="row" spacing={1.2} alignItems="center">
          <MonitorHeartRoundedIcon fontSize="small" />
          <Typography variant="subtitle1" fontFamily='"Space Grotesk", sans-serif' fontWeight={600}>
            CareerPulse AI
          </Typography>
        </Stack>

        <Box sx={{ display: { xs: 'none', md: 'block' }, my: 4 }}>
          <Typography variant="h3" sx={{ mb: 2, lineHeight: 1.15 }}>
            Know your resume's pulse before a recruiter does.
          </Typography>
          <Typography variant="body1" sx={{ color: 'rgba(255,255,255,0.85)', maxWidth: 380 }}>
            ATS scoring, gap analysis, and job-match feedback — read the signal before you hit apply.
          </Typography>
        </Box>

        <Box sx={{ display: { xs: 'none', md: 'flex' }, justifyContent: 'center' }}>
          <PulseLine />
        </Box>
      </Box>

      {/* Form panel */}
      <Box
        sx={{
          flex: 1,
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'center',
          alignItems: 'center',
          px: { xs: 3, sm: 6 },
          py: { xs: 5, md: 4 },
        }}
      >
        <Box sx={{ width: '100%', maxWidth: 400 }}>
          {eyebrow && (
            <Typography
              variant="overline"
              sx={{ color: 'primary.main', fontWeight: 600, letterSpacing: 1 }}
            >
              {eyebrow}
            </Typography>
          )}
          <Typography variant="h4" sx={{ mb: 1 }}>
            {title}
          </Typography>
          {subtitle && (
            <Typography variant="body2" color="text.secondary" sx={{ mb: 4 }}>
              {subtitle}
            </Typography>
          )}
          {children}
        </Box>
      </Box>
    </Box>
  );
}

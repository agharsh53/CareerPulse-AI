import { Box, List, ListItem, Paper, Stack, Typography } from '@mui/material';

/**
 * One reusable card for any "list of short strings" section — strengths,
 * weaknesses, and missing skills all share this exact shape, so one
 * component renders all three instead of three near-duplicates.
 * @param {{title: string, items: string[], icon: React.ElementType, accentColor: string}} props
 */
export function BulletCard({ title, items, icon: Icon, accentColor }) {
  const hasItems = items && items.length > 0;

  return (
    <Paper variant="outlined" sx={{ p: 2.5, borderRadius: 3, height: '100%' }}>
      <Stack direction="row" spacing={1} alignItems="center" sx={{ mb: 1.5 }}>
        {Icon && <Icon fontSize="small" sx={{ color: accentColor }} />}
        <Typography variant="subtitle1" fontWeight={600}>
          {title}
        </Typography>
      </Stack>

      {hasItems ? (
        <List dense disablePadding>
          {items.map((item, i) => (
            <ListItem key={i} disableGutters sx={{ alignItems: 'flex-start', py: 0.5 }}>
              <Box
                sx={{
                  width: 6,
                  height: 6,
                  borderRadius: '50%',
                  bgcolor: accentColor,
                  mt: 0.9,
                  mr: 1.5,
                  flexShrink: 0,
                }}
              />
              <Typography variant="body2">{item}</Typography>
            </ListItem>
          ))}
        </List>
      ) : (
        <Typography variant="body2" color="text.secondary">
          Nothing to report here.
        </Typography>
      )}
    </Paper>
  );
}

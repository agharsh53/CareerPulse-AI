import { useState } from 'react';
import { Box, List, ListItem, Paper, Tab, Tabs, Typography } from '@mui/material';

/**
 * The backend returns four separate suggestion arrays (grammar,
 * formatting, project, career). Four separate cards would be a lot of
 * vertical space for what's conceptually one "Improvement suggestions"
 * section — tabs keep it to one card without hiding any category.
 * @param {{grammar: string[], formatting: string[], project: string[], career: string[]}} props
 */
export function SuggestionsTabs({ grammar, formatting, project, career }) {
  const tabs = [
    { label: 'Grammar', items: grammar },
    { label: 'Formatting', items: formatting },
    { label: 'Projects', items: project },
    { label: 'Career', items: career },
  ];
  const [activeTab, setActiveTab] = useState(0);
  const activeItems = tabs[activeTab].items;

  return (
    <Paper variant="outlined" sx={{ borderRadius: 3 }}>
      <Box sx={{ px: 2.5, pt: 2 }}>
        <Typography variant="subtitle1" fontWeight={600} sx={{ mb: 1 }}>
          Improvement suggestions
        </Typography>
      </Box>
      <Tabs
        value={activeTab}
        onChange={(_, value) => setActiveTab(value)}
        variant="scrollable"
        scrollButtons="auto"
        sx={{ px: 2, borderBottom: '1px solid', borderColor: 'divider' }}
      >
        {tabs.map((tab) => (
          <Tab key={tab.label} label={`${tab.label}${tab.items?.length ? ` (${tab.items.length})` : ''}`} />
        ))}
      </Tabs>
      <Box sx={{ p: 2.5 }}>
        {activeItems && activeItems.length > 0 ? (
          <List dense disablePadding>
            {activeItems.map((item, i) => (
              <ListItem key={i} disableGutters sx={{ alignItems: 'flex-start', py: 0.5 }}>
                <Box
                  sx={{
                    width: 6,
                    height: 6,
                    borderRadius: '50%',
                    bgcolor: 'primary.main',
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
            No {tabs[activeTab].label.toLowerCase()} suggestions — this looks solid.
          </Typography>
        )}
      </Box>
    </Paper>
  );
}

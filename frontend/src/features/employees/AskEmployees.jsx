import { useState } from 'react';
import { Alert, Box, Button, Chip, Stack, TextField } from '@mui/material';

import { understandSearch } from '../../api/insights';

export default function AskEmployees({ filters, onFilters }) {
  const [sentence, setSentence] = useState('');
  const [asking, setAsking] = useState(false);
  const [error, setError] = useState('');

  const handleAsk = async (event) => {
    event.preventDefault();
    setAsking(true);
    setError('');

    try {
      onFilters(await understandSearch(sentence));
    } catch (err) {
      setError(
        err.response?.status === 400
          ? 'Try a country, a department or a status, like "active engineers in India".'
          : 'AI search is not available right now. The normal search still works.',
      );
    } finally {
      setAsking(false);
    }
  };

  return (
    <Box component="form" onSubmit={handleAsk} sx={{ mb: 2 }}>
      <Stack direction="row" spacing={1}>
        <TextField
          fullWidth
          size="small"
          label="Ask in your own words"
          placeholder="active engineers in India"
          value={sentence}
          onChange={(event) => setSentence(event.target.value)}
          slotProps={{ htmlInput: { maxLength: 200 } }}
        />
        <Button type="submit" variant="outlined" disabled={asking || !sentence.trim()}>
          {asking ? 'Asking…' : 'Ask'}
        </Button>
      </Stack>

      {error && <Alert severity="info" sx={{ mt: 1.5 }}>{error}</Alert>}

      {filters && (
        <Chip
          sx={{ mt: 1.5 }}
          label={`Showing: ${filters.country ?? 'all countries'} · ${
            filters.department ?? 'all departments'
          } · ${filters.status ?? 'any status'}`}
          onDelete={() => onFilters(null)}
        />
      )}
    </Box>
  );
}
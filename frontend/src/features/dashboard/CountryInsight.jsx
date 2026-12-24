import { useMutation } from '@tanstack/react-query';
import { Alert, Box, Button, Typography } from '@mui/material';

import { explainCountryPay } from '../../api/insights';

// Runs only on a click, never on page load, because each call costs money.
export default function CountryInsight({ country }) {
  const { mutate, data, isPending, isError } = useMutation({
    mutationFn: explainCountryPay,
  });

  return (
    <Box sx={{ mt: 2 }}>
      <Button
        size="small"
        variant="outlined"
        disabled={isPending}
        onClick={() => mutate(country)}
        sx={{ textTransform: 'none' }}
      >
        {isPending ? 'Writing summary…' : 'Explain with AI'}
      </Button>

      {isError && (
        <Alert severity="warning" sx={{ mt: 1.5 }}>
          The AI summary is not available right now. The chart is not affected.
        </Alert>
      )}

      {data && !isPending && !isError && (
        <Box sx={{ mt: 1.5 }}>
          <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>
            {data.text}
          </Typography>
          <Typography variant="caption" color="text.secondary">
            Written by AI. Check it against the chart.
          </Typography>
        </Box>
      )}
    </Box>
  );
}

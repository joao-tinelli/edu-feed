import { memo } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  Divider,
  FormControl,
  InputLabel,
  MenuItem,
  Paper,
  Select,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import type { JustificationStatus, OptionLetter } from '../../api/types';
import { MENSAGENS } from '../../utils/mensagens';

export interface EditableOptionState {
  letter: OptionLetter;
  text: string;
  justification: string;
  justificationStatus: JustificationStatus | null;
}

export interface EditableQuestionState {
  number: number;
  statement: string;
  correctOption: OptionLetter | null;
  options: EditableOptionState[];
}

interface QuestionCardProps {
  question: EditableQuestionState;
  expanded: boolean;
  readOnly: boolean;
  isDrafting: boolean;
  isApproving: boolean;
  isBusy: boolean;
  errorMessage: string | null;
  onToggleExpand: (questionNumber: number) => void;
  onChangeStatement: (questionNumber: number, value: string) => void;
  onChangeCorrectOption: (questionNumber: number, value: OptionLetter | null) => void;
  onChangeOptionText: (questionNumber: number, letter: OptionLetter, value: string) => void;
  onChangeOptionJustification: (
    questionNumber: number,
    letter: OptionLetter,
    value: string,
  ) => void;
  onDraftJustifications: (questionNumber: number) => void;
  onApproveJustifications: (questionNumber: number) => void;
}

const LETTERS: OptionLetter[] = ['A', 'B', 'C', 'D', 'E'];

function optionJustificationBadge(opt: EditableOptionState): {
  label: string;
  color: 'success' | 'warning' | 'default';
} {
  if (!opt.justification.trim()) {
    return {
      label: MENSAGENS.avaliacoes.editor.statusJustificativa.EMPTY,
      color: 'default',
    };
  }
  if (opt.justificationStatus === 'APPROVED') {
    return {
      label: MENSAGENS.avaliacoes.editor.statusJustificativa.APPROVED,
      color: 'success',
    };
  }
  if (opt.justificationStatus === 'DRAFT_LLM') {
    return {
      label: MENSAGENS.avaliacoes.editor.statusJustificativa.DRAFT_LLM,
      color: 'warning',
    };
  }
  return {
    label: MENSAGENS.avaliacoes.editor.statusJustificativa.PENDING_MANUAL,
    color: 'warning',
  };
}

export const QuestionCard = memo(function QuestionCard({
  question,
  expanded,
  readOnly,
  isDrafting,
  isApproving,
  isBusy,
  errorMessage,
  onToggleExpand,
  onChangeStatement,
  onChangeCorrectOption,
  onChangeOptionText,
  onChangeOptionJustification,
  onDraftJustifications,
  onApproveJustifications,
}: QuestionCardProps) {
  const allApproved = question.options.every(
    (o) => o.justification.trim().length > 0 && o.justificationStatus === 'APPROVED',
  );

  const selectId = `correct-option-q-${question.number}`;
  const selectLabelId = `correct-option-label-q-${question.number}`;

  return (
    <Paper
      variant="outlined"
      sx={{ p: { xs: 2, sm: 3 } }}
      data-testid={`question-card-${question.number}`}
    >
      <Stack spacing={expanded ? 2.5 : 0}>
        <Box
          sx={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: { xs: 'flex-start', sm: 'center' },
            flexDirection: { xs: 'column', sm: 'row' },
            gap: 1.5,
          }}
        >
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, flexWrap: 'wrap' }}>
            <Typography variant="h6" component="h2">
              {MENSAGENS.avaliacoes.editor.questaoTitulo(question.number)}
            </Typography>
            {question.correctOption && (
              <Chip
                size="small"
                variant="outlined"
                color="primary"
                label={MENSAGENS.avaliacoes.editor.gabaritoChip(question.correctOption)}
              />
            )}
            <Chip
              size="small"
              color={allApproved ? 'success' : 'warning'}
              label={
                allApproved
                  ? MENSAGENS.avaliacoes.editor.questaoAprovadaChip
                  : MENSAGENS.avaliacoes.editor.questaoPendenteChip
              }
            />
          </Box>

          <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
            {expanded && (
              <>
                <Button
                  size="small"
                  variant="outlined"
                  disabled={readOnly || isBusy}
                  onClick={() => onDraftJustifications(question.number)}
                >
                  {isDrafting
                    ? MENSAGENS.avaliacoes.editor.gerandoRascunho
                    : MENSAGENS.avaliacoes.editor.botaoGerarRascunho}
                </Button>
                <Button
                  size="small"
                  variant="contained"
                  color="secondary"
                  disabled={readOnly || isBusy}
                  onClick={() => onApproveJustifications(question.number)}
                >
                  {isApproving
                    ? MENSAGENS.avaliacoes.editor.aprovandoJustificativas
                    : MENSAGENS.avaliacoes.editor.botaoAprovarJustificativas}
                </Button>
              </>
            )}
            <Button
              size="small"
              variant="text"
              aria-expanded={expanded}
              onClick={() => onToggleExpand(question.number)}
            >
              {expanded
                ? MENSAGENS.avaliacoes.editor.botaoRecolherQuestao
                : MENSAGENS.avaliacoes.editor.botaoExpandirQuestao}
            </Button>
          </Box>
        </Box>

        {expanded && (
          <>
            {errorMessage && (
              <Alert severity="error" role="alert">
                {errorMessage}
              </Alert>
            )}

            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: { xs: '1fr', md: '1fr 240px' },
                gap: 2,
                alignItems: 'start',
              }}
            >
              <TextField
                label={MENSAGENS.avaliacoes.editor.campoEnunciado(question.number)}
                value={question.statement}
                disabled={readOnly}
                multiline
                rows={2}
                fullWidth
                onChange={(e) => onChangeStatement(question.number, e.target.value)}
              />

              <FormControl fullWidth disabled={readOnly}>
                <InputLabel id={selectLabelId}>
                  {MENSAGENS.avaliacoes.editor.campoCorreta(question.number)}
                </InputLabel>
                <Select
                  labelId={selectLabelId}
                  id={selectId}
                  label={MENSAGENS.avaliacoes.editor.campoCorreta(question.number)}
                  value={question.correctOption ?? ''}
                  onChange={(e) => {
                    const val = e.target.value;
                    onChangeCorrectOption(question.number, val ? (val as OptionLetter) : null);
                  }}
                >
                  <MenuItem value="">
                    <em>{MENSAGENS.avaliacoes.editor.semCorreta}</em>
                  </MenuItem>
                  {LETTERS.map((letter) => (
                    <MenuItem key={letter} value={letter}>
                      {letter}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>
            </Box>

            <Divider />

            <Stack spacing={2}>
              {question.options.map((opt) => {
                const badge = optionJustificationBadge(opt);
                const isCorrect = question.correctOption === opt.letter;

                return (
                  <Box
                    key={opt.letter}
                    sx={{
                      p: 1.5,
                      borderRadius: 1,
                      bgcolor: isCorrect ? 'action.hover' : 'transparent',
                      border: '1px solid',
                      borderColor: isCorrect ? 'primary.main' : 'divider',
                    }}
                  >
                    <Stack spacing={1.5}>
                      <Box
                        sx={{
                          display: 'flex',
                          justifyContent: 'space-between',
                          alignItems: 'center',
                          flexWrap: 'wrap',
                          gap: 1,
                        }}
                      >
                        <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
                          Alternativa {opt.letter}
                          {isCorrect ? ' (Correta)' : ''}
                        </Typography>
                        <Chip size="small" label={badge.label} color={badge.color} />
                      </Box>

                      <TextField
                        size="small"
                        label={MENSAGENS.avaliacoes.editor.campoTextoAlternativa(
                          question.number,
                          opt.letter,
                        )}
                        value={opt.text}
                        disabled={readOnly}
                        fullWidth
                        onChange={(e) =>
                          onChangeOptionText(question.number, opt.letter, e.target.value)
                        }
                      />

                      <TextField
                        size="small"
                        label={MENSAGENS.avaliacoes.editor.campoJustificativaAlternativa(
                          question.number,
                          opt.letter,
                        )}
                        value={opt.justification}
                        disabled={readOnly}
                        multiline
                        rows={2}
                        fullWidth
                        onChange={(e) =>
                          onChangeOptionJustification(question.number, opt.letter, e.target.value)
                        }
                      />
                    </Stack>
                  </Box>
                );
              })}
            </Stack>
          </>
        )}
      </Stack>
    </Paper>
  );
});

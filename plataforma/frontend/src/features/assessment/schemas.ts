import { z } from 'zod';
import { MENSAGENS } from '../../utils/mensagens';

export const createAssessmentSchema = z.object({
  title: z.string().trim().min(1, MENSAGENS.validacao.avaliacaoTituloObrigatorio).max(200),
  appliedOn: z.string().trim(),
});

export type CreateAssessmentFormData = z.infer<typeof createAssessmentSchema>;

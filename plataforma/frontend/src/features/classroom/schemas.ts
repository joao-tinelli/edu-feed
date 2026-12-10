import { z } from 'zod';
import { MENSAGENS } from '../../utils/mensagens';

export const classroomSchema = z.object({
  name: z.string().trim().min(1, MENSAGENS.validacao.turmaNomeObrigatorio).max(150),
  term: z.string().trim().min(1, MENSAGENS.validacao.turmaPeriodoObrigatorio).max(30),
});

export type ClassroomFormData = z.infer<typeof classroomSchema>;

export const studentSchema = z.object({
  name: z.string().trim().min(1, MENSAGENS.validacao.alunoNomeObrigatorio).max(150),
  ra: z.string().trim().regex(/^[0-9]{7}$/, MENSAGENS.validacao.raFormato),
});

export type StudentFormData = z.infer<typeof studentSchema>;

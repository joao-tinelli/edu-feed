import { z } from 'zod';
import { MENSAGENS } from '../../utils/mensagens';

export const loginSchema = z.object({
  email: z
    .string()
    .trim()
    .min(1, MENSAGENS.validacao.emailObrigatorio)
    .email(MENSAGENS.validacao.emailInvalido),
  password: z.string().min(1, MENSAGENS.validacao.senhaObrigatoria),
});

export type LoginFormData = z.infer<typeof loginSchema>;

export const inviteCodeSchema = z.object({
  code: z
    .string()
    .trim()
    .regex(/^[2-9A-HJ-KM-NP-Za-hj-km-np-z]{12}$/, MENSAGENS.validacao.codigoFormato),
});

export type InviteCodeFormData = z.infer<typeof inviteCodeSchema>;

export const registerSchema = z.object({
  name: z.string().trim().min(1, MENSAGENS.validacao.nomeObrigatorio).max(150),
  email: z
    .string()
    .trim()
    .min(1, MENSAGENS.validacao.emailObrigatorio)
    .email(MENSAGENS.validacao.emailInvalido),
  password: z
    .string()
    .min(8, MENSAGENS.validacao.senhaPolitica)
    .max(128, MENSAGENS.validacao.senhaPolitica)
    .regex(/^(?=.*[A-Za-zÀ-ÖØ-öø-ÿ])(?=.*\d).{8,128}$/, MENSAGENS.validacao.senhaPolitica),
});

export type RegisterFormData = z.infer<typeof registerSchema>;

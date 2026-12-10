export const MENSAGENS = {
  app: {
    nome: 'EduFeed',
    subtitulo: 'Leitura automatizada de gabaritos e feedback pedagógico',
    instituicao: 'UTFPR — Ciência da Computação',
  },
  inicio: {
    titulo: 'Avaliações corrigidas com revisão docente e feedback por questão',
    descricao:
      'Envie fotos das folhas de respostas no layout padronizado, revise a leitura realizada pelo modelo de visão e linguagem e publique notas e justificativas pedagógicas para cada estudante.',
    etapasTitulo: 'Como funciona',
    etapas: [
      {
        titulo: '1. Turmas e avaliações',
        texto:
          'O professor cadastra a turma, gera convites vinculados ao RA e prepara as 10 questões com alternativas e justificativas.',
      },
      {
        titulo: '2. Leitura e revisão obrigatória',
        texto:
          'As fotos são processadas em segundo plano com sinalização de itens duvidosos. Nada é publicado sem conferência do professor.',
      },
      {
        titulo: '3. Resultado e feedback ao aluno',
        texto:
          'Após a publicação, cada estudante consulta apenas o próprio desempenho e o feedback formativo de cada questão.',
      },
    ],
  },
  erros: {
    rede: 'Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.',
    inesperado: 'Ocorreu um erro inesperado. Tente novamente mais tarde.',
    paginaNaoEncontradaTitulo: 'Página não encontrada',
    paginaNaoEncontradaDetalhe: 'O endereço solicitado não existe na plataforma EduFeed.',
    voltarInicio: 'Voltar para a página inicial',
  },
} as const;

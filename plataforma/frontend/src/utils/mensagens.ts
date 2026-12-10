export const MENSAGENS = {
  app: {
    nome: 'EduFeed',
    subtitulo: 'Leitura automatizada de gabaritos e feedback pedagógico',
    instituicao: 'UTFPR — Ciência da Computação',
    carregando: 'Carregando...',
    sair: 'Sair',
  },
  papeis: {
    ADMIN: 'Administrador',
    TEACHER: 'Professor',
    STUDENT: 'Aluno',
  },
  navegacao: {
    entrar: 'Entrar',
    criarConta: 'Criar conta com convite',
    adminConvites: 'Convites',
    painelProfessor: 'Turmas e avaliações',
    painelAluno: 'Meus resultados',
    irParaArea: 'Ir para minha área',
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
  login: {
    titulo: 'Entrar na plataforma',
    subtitulo: 'Acesse com seu e-mail institucional e senha.',
    campoEmail: 'E-mail',
    campoSenha: 'Senha',
    botaoEntrar: 'Entrar',
    entrando: 'Entrando...',
    linkConvite: 'Recebeu um código de convite? Criar conta',
  },
  cadastro: {
    titulo: 'Criar conta por convite',
    subtituloCodigo:
      'Informe o código de 12 caracteres recebido do administrador ou do professor.',
    campoCodigo: 'Código do convite',
    botaoValidarCodigo: 'Validar convite',
    validandoCodigo: 'Validando...',
    trocarCodigo: 'Usar outro código',
    resumoConviteTitulo: 'Convite validado',
    rotuloPapel: 'Perfil da conta',
    rotuloAluno: 'Estudante vinculado',
    rotuloTurma: 'Turma',
    campoNome: 'Nome completo',
    campoEmail: 'E-mail',
    campoSenha: 'Senha (mínimo de 8 caracteres, com letra e número)',
    botaoCadastrar: 'Concluir cadastro',
    cadastrando: 'Criando conta...',
    linkLogin: 'Já possui conta? Entrar',
  },
  adminConvites: {
    titulo: 'Convites de professores',
    subtitulo:
      'Gere códigos de uso único (validade de 30 dias) e entregue-os aos docentes que utilizarão a plataforma.',
    botaoGerar: 'Gerar convite',
    gerando: 'Gerando...',
    novoCodigoTitulo: 'Novo código de convite gerado',
    botaoCopiar: 'Copiar código',
    copiado: 'Código copiado!',
    vazio: 'Nenhum convite de professor foi gerado até o momento.',
    colunas: {
      codigo: 'Código',
      status: 'Status',
      criadoEm: 'Gerado em',
      expiraEm: 'Expira em',
      utilizadoPor: 'Utilizado por',
      acoes: 'Ações',
    },
    status: {
      PENDING: 'Pendente',
      USED: 'Usado',
      EXPIRED: 'Expirado',
    },
  },
  areas: {
    professorTitulo: 'Área do professor',
    professorResumo:
      'Bem-vindo(a). A gestão de turmas, alunos e avaliações fica disponível neste painel.',
    alunoTitulo: 'Área do estudante',
    alunoResumo:
      'Aqui serão exibidas exclusivamente as suas avaliações revisadas e publicadas pelo professor.',
    rotuloRa: 'RA vinculado',
    rotuloTurma: 'Turma',
  },
  validacao: {
    emailObrigatorio: 'Informe o e-mail.',
    emailInvalido: 'Informe um e-mail válido.',
    senhaObrigatoria: 'Informe a senha.',
    senhaPolitica: 'A senha deve ter pelo menos 8 caracteres, incluindo letra e número.',
    nomeObrigatorio: 'Informe o nome completo.',
    codigoFormato: 'O código deve ter 12 caracteres válidos (sem 0, O, 1, I ou L).',
  },
  erros: {
    rede: 'Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.',
    inesperado: 'Ocorreu um erro inesperado. Tente novamente mais tarde.',
    acessoNegadoTitulo: 'Acesso negado',
    acessoNegadoDetalhe: 'Você não tem permissão para acessar esta página com o seu perfil atual.',
    paginaNaoEncontradaTitulo: 'Página não encontrada',
    paginaNaoEncontradaDetalhe: 'O endereço solicitado não existe na plataforma EduFeed.',
    voltarInicio: 'Voltar para a página inicial',
  },
} as const;

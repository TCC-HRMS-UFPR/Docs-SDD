export interface VariavelAssistente {
  id: string;
  tipo: 'CONTRATUAL' | 'ENTRADA' | 'CALCULO';
  expressao: string;
  valor: number | null;
}
export interface ContextoAssistente {
  origem: 'DEMONSTRACAO' | 'RASCUNHO' | 'SERVIDOR';
  contratoId: number | null;
  variavelAlvo: string | null;
  variaveis: VariavelAssistente[];
  rubricas: {
    id: string;
    descricao: string;
    tipo: string;
    tipoValor: string;
    expressao: string;
    valor: number | null;
    valorAplicado?: number | null;
  }[];
}
export interface RespostaAssistente {
  tipo: 'EXPLICACAO' | 'EXPRESSAO' | 'PENDENCIA' | 'RECUSA';
  mensagem: string;
  expressao: string | null;
  variaveis: string[];
  avisos: string[];
  pendencias: string[];
  spel: string | null;
}
export interface TurnoAssistente {
  papel: 'user' | 'assistant';
  conteudo: string;
  resposta?: RespostaAssistente;
}

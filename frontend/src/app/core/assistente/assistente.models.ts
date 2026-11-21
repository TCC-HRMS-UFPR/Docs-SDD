/** O navegador só indica o contrato e a variável em edição; o catálogo do motor é lido no servidor. */
export interface ContextoAssistente {
  contratoId: number | null;
  variavelAlvo: string | null;
}
export interface RespostaAssistente {
  tipo: 'EXPLICACAO' | 'EXPRESSAO' | 'PENDENCIA' | 'RECUSA';
  mensagem: string;
  expressao: string | null;
  variaveis: string[];
  avisos: string[];
  pendencias: string[];
}
export interface TurnoAssistente {
  papel: 'user' | 'assistant';
  conteudo: string;
  resposta?: RespostaAssistente;
}

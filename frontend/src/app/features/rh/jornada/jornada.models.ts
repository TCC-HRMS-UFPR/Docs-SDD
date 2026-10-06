export interface JornadaTrabalho {
  id: number;
  descricao: string;
  horasSemanais: number;
  horasMensais: number;
  ativo: boolean;
}

export interface JornadaTrabalhoFormValue {
  descricao: string;
  horasSemanais: number;
  horasMensais: number;
  ativo: boolean;
}

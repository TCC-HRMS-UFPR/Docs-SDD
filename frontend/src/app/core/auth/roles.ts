/**
 * Perfis do Volsung e regra de herança entre eles.
 *
 * Decisão combinada com o time: o token carrega apenas a role PRINCIPAL.
 * Quem expande as roles implícitas é o código (aqui no frontend e, com a
 * mesma regra, no backend).
 *
 * Exemplo: GESTOR_RH é também FUNCIONARIO_RH, GESTOR e FUNCIONARIO.
 */
export type Perfil = 'FUNCIONARIO' | 'GESTOR' | 'FUNCIONARIO_RH' | 'GESTOR_RH';

export const ROTULOS_PERFIS: Record<Perfil, string> = {
  FUNCIONARIO: 'Funcionário',
  GESTOR: 'Gestor',
  FUNCIONARIO_RH: 'Funcionário de RH',
  GESTOR_RH: 'Gestor de RH',
};

/** Perfis implicitamente herdados por cada perfil. A expansão é transitiva. */
export const HIERARQUIA_PERFIS: Record<Perfil, Perfil[]> = {
  FUNCIONARIO: [],
  GESTOR: ['FUNCIONARIO'],
  FUNCIONARIO_RH: ['FUNCIONARIO'],
  GESTOR_RH: ['GESTOR', 'FUNCIONARIO_RH'],
};

/** Retorna o perfil principal + todos os herdados, sem duplicar. */
export function expandirPerfis(principal: Perfil): Perfil[] {
  const efetivos = new Set<Perfil>([principal]);
  const fila: Perfil[] = [principal];

  while (fila.length > 0) {
    const atual = fila.shift()!;
    for (const herdado of HIERARQUIA_PERFIS[atual]) {
      if (!efetivos.has(herdado)) {
        efetivos.add(herdado);
        fila.push(herdado);
      }
    }
  }

  return [...efetivos];
}

/** Verifica se o usuário tem ao menos um dos perfis exigidos. */
export function temPerfil(perfisEfetivos: Perfil[], exigidos: Perfil[]): boolean {
  return exigidos.some((exigido) => perfisEfetivos.includes(exigido));
}

export function rotuloPerfil(perfil: Perfil): string {
  return ROTULOS_PERFIS[perfil];
}

/**
 * Converte a role em texto usada pelo login mock para o modelo de perfis.
 * O login atual grava strings como "Perfil Gestor de RH" ou "Funcionário de RH";
 * isso não muda agora, apenas lemos de forma normalizada.
 */
export function perfilDeRoleLegada(role: string | null): Perfil | null {
  if (!role) {
    return null;
  }

  const normalizado = role.toLowerCase();

  if (normalizado.includes('gestor de rh') || normalizado.includes('gestor.rh')) {
    return 'GESTOR_RH';
  }
  if (normalizado.includes('funcionário de rh') || normalizado.includes('funcionario de rh')) {
    return 'FUNCIONARIO_RH';
  }
  if (normalizado.includes('gestor')) {
    return 'GESTOR';
  }
  if (normalizado.includes('funcionário') || normalizado.includes('funcionario')) {
    return 'FUNCIONARIO';
  }

  return null;
}

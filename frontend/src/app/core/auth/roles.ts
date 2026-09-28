/**
 * Perfis do Volsung.
 *
 * A herança entre perfis NÃO é calculada aqui: os papéis compostos do cliente
 * `spring-backend` no Keycloak já entregam todas as roles efetivas no token
 * (ex.: GESTOR_RH chega com GESTOR, FUNCIONARIO_RH e FUNCIONARIO).
 * Ver identity/keycloak/README.md.
 */
export type Perfil = 'FUNCIONARIO' | 'GESTOR' | 'FUNCIONARIO_RH' | 'GESTOR_RH';

export const PERFIS: Perfil[] = ['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH'];

export const ROTULOS_PERFIS: Record<Perfil, string> = {
  FUNCIONARIO: 'Funcionário',
  GESTOR: 'Gestor',
  FUNCIONARIO_RH: 'Funcionário de RH',
  GESTOR_RH: 'Gestor de RH',
};

/** Verifica se o usuário tem ao menos um dos perfis exigidos. */
export function temPerfil(perfisEfetivos: Perfil[], exigidos: Perfil[]): boolean {
  return exigidos.some((exigido) => perfisEfetivos.includes(exigido));
}

export function rotuloPerfil(perfil: Perfil): string {
  return ROTULOS_PERFIS[perfil];
}

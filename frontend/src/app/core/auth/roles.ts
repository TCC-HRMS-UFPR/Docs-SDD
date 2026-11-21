// A herança entre perfis vem pronta no token (papéis compostos do Keycloak): GESTOR_RH chega com
// GESTOR, FUNCIONARIO_RH e FUNCIONARIO. Ver identity/keycloak/README.md.
export type Perfil = 'FUNCIONARIO' | 'GESTOR' | 'FUNCIONARIO_RH' | 'GESTOR_RH';

export const PERFIS: Perfil[] = ['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH'];

export const ROTULOS_PERFIS: Record<Perfil, string> = {
  FUNCIONARIO: 'Funcionário',
  GESTOR: 'Gestor',
  FUNCIONARIO_RH: 'Funcionário de RH',
  GESTOR_RH: 'Gestor de RH',
};

export function temPerfil(perfisEfetivos: Perfil[], exigidos: Perfil[]): boolean {
  return exigidos.some((exigido) => perfisEfetivos.includes(exigido));
}

export function rotuloPerfil(perfil: Perfil): string {
  return ROTULOS_PERFIS[perfil];
}

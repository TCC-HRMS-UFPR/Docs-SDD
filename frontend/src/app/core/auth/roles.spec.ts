import { expandirPerfis, perfilDeRoleLegada, temPerfil } from './roles';

describe('roles', () => {
  it('expande os perfis implicitos de um GESTOR_RH', () => {
    const efetivos = expandirPerfis('GESTOR_RH');

    expect(efetivos).toContain('GESTOR_RH');
    expect(efetivos).toContain('FUNCIONARIO_RH');
    expect(efetivos).toContain('GESTOR');
    expect(efetivos).toContain('FUNCIONARIO');
  });

  it('mantem FUNCIONARIO apenas com o proprio perfil', () => {
    expect(expandirPerfis('FUNCIONARIO')).toEqual(['FUNCIONARIO']);
  });

  it('considera os perfis herdados na verificacao', () => {
    const efetivosGestorRh = expandirPerfis('GESTOR_RH');

    expect(temPerfil(efetivosGestorRh, ['FUNCIONARIO'])).toBe(true);
    expect(temPerfil(efetivosGestorRh, ['FUNCIONARIO_RH'])).toBe(true);
    expect(temPerfil(efetivosGestorRh, ['GESTOR'])).toBe(true);
    expect(temPerfil(efetivosGestorRh, ['GESTOR_RH'])).toBe(true);
  });

  it('entende as roles gravadas pelo login mock', () => {
    expect(perfilDeRoleLegada('Perfil Gestor de RH')).toBe('GESTOR_RH');
    expect(perfilDeRoleLegada('Funcionário de RH')).toBe('FUNCIONARIO_RH');
    expect(perfilDeRoleLegada('Perfil Gestor')).toBe('GESTOR');
    expect(perfilDeRoleLegada('Perfil Funcionário')).toBe('FUNCIONARIO');
    expect(perfilDeRoleLegada('')).toBeNull();
  });
});

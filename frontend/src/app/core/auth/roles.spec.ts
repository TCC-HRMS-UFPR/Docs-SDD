import { PERFIS, temPerfil } from './roles';

describe('roles', () => {
  it('lista os perfis conhecidos', () => {
    expect(PERFIS).toEqual(['FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH']);
  });

  it('verifica se ao menos um dos perfis exigidos esta presente', () => {
    expect(temPerfil(['FUNCIONARIO'], ['FUNCIONARIO'])).toBe(true);
    expect(temPerfil(['FUNCIONARIO'], ['GESTOR'])).toBe(false);
    expect(temPerfil(['GESTOR', 'FUNCIONARIO'], ['GESTOR'])).toBe(true);
  });
});

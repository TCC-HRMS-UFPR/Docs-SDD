import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import Keycloak from 'keycloak-js';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';
import { firstValueFrom } from 'rxjs';
import { FolhaPagamentoService } from './folha-pagamento.service';
import { MotorFolhaComponent } from './motor-folha';
import { EntradasCompetenciaComponent } from './entradas-competencia';
import { RevisaoFolhaComponent } from './revisao-folha';
import { RubricasComponent } from '../../rh-admin/rubricas/rubricas';
import { FOLHA_DADOS } from './folha-dados';
import { FolhaPagamentoComponent } from './folha-pagamento';
import { importarEntradas } from './entradas-importacao';

describe('interfaces da folha', () => {
  let service: FolhaPagamentoService;
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        providePrimeNG({ theme: { preset: Aura } }),
        {
          provide: Keycloak,
          useValue: {
            subject: 'conta-ficticia',
            resourceAccess: { 'spring-backend': { roles: ['GESTOR_RH', 'FUNCIONARIO_RH'] } },
          },
        },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: new Map([['competenciaId', '202610']]) } },
        },
      ],
    }).compileComponents();
    service = TestBed.inject(FolhaPagamentoService);
    service.selecionarModo('DEMONSTRACAO');
  });
  it('envia formulário atualizado ao assistente e deriva dependências sem aceitar ciclos', () => {
    const fixture = TestBed.createComponent(MotorFolhaComponent),
      c = fixture.componentInstance;
    c.lista.set(true);
    fixture.detectChanges();
    c.editarVariavel('adicional');
    fixture.detectChanges();
    c.formVariavel.patchValue({ expressao: 'salario_base * (fator + 1.5)', dependencias: [] });
    const contexto = c.assistente.atual();
    expect(contexto.origem).toBe('RASCUNHO');
    expect(contexto.variavelAlvo).toBe('adicional');
    expect(contexto.variaveis.find((v) => v.id === 'adicional')?.expressao).toBe(
      'salario_base * (fator + 1.5)',
    );
    c.aplicar();
    expect(c.fluxo()?.variaveis.find((v) => v.id === 'adicional')?.dependencias).toEqual([
      'salario_base',
      'fator',
    ]);
    const anterior = structuredClone(c.fluxo());
    c.editarVariavel('adicional');
    c.formVariavel.patchValue({ expressao: 'bruto' });
    c.aplicar();
    expect(c.erro()).toContain('ciclo');
    expect(c.fluxo()).toEqual(anterior);
    fixture.destroy();
  });
  it('cria variável, rejeita ciclo e mantém o rascunho até salvar', async () => {
    const fixture = TestBed.createComponent(MotorFolhaComponent),
      c = fixture.componentInstance;
    c.lista.set(true);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Salário base');
    c.editarVariavel();
    c.formVariavel.patchValue({ id: 'novo', nome: 'Nova entrada' });
    c.formVariavel.markAsDirty();
    c.aplicar();
    expect(c.alterado()).toBe(true);
    expect(
      (await firstValueFrom(service.listarFluxos()))[0].variaveis.some((v) => v.id === 'novo'),
    ).toBe(false);
    c.salvar();
    expect(c.alterado()).toBe(false);
    expect(
      (await firstValueFrom(service.listarFluxos()))[0].variaveis.some((v) => v.id === 'novo'),
    ).toBe(true);
    const antes = structuredClone(c.fluxo());
    c.conectar({ origem: 'bruto', destino: 'adicional' });
    expect(c.erro()).toContain('Ciclo');
    expect(c.fluxo()).toEqual(antes);
    fixture.destroy();
  });
  it('corrige vínculos inativos um por vez e só salva o fluxo consistente', async () => {
    const rubricas = await firstValueFrom(service.listarRubricas());
    for (const id of ['salario', 'adicional'])
      await firstValueFrom(
        service.salvarRubrica({ ...rubricas.find((r) => r.id === id)!, habilitada: false }),
      );
    const fixture = TestBed.createComponent(MotorFolhaComponent),
      c = fixture.componentInstance;
    c.lista.set(true);
    c.editarVariavel('salario_base');
    c.formVariavel.patchValue({ rubricaId: 'desconto' });
    c.aplicar();
    expect(c.dialogo()).toBeNull();
    expect(c.fluxo()!.variaveis.find((v) => v.id === 'salario_base')!.rubricaId).toBe('desconto');
    expect(c.diagnosticos()).toHaveLength(1);
    await expect(firstValueFrom(service.salvarFluxo(c.fluxo()!))).rejects.toThrow('rubrica ativa');
    c.salvar();
    expect((await firstValueFrom(service.listarFluxos()))[0].revisao).toBe(1);
    c.editarVariavel('adicional');
    c.formVariavel.patchValue({ rubricaId: 'desconto' });
    c.aplicar();
    c.salvar();
    expect((await firstValueFrom(service.listarFluxos()))[0].revisao).toBe(2);
    fixture.destroy();
  });
  it('mostra entradas incompatíveis e não as remove ao editar outro valor', async () => {
    const fluxo = (await firstValueFrom(service.listarFluxos()))[0];
    fluxo.variaveis.push({
      ...fluxo.variaveis.find((v) => v.id === 'fator')!,
      id: 'removida',
      nome: 'Entrada removida',
    });
    const salvo = await firstValueFrom(service.salvarFluxo(fluxo));
    const matricula = (await firstValueFrom(service.listarColaboradores()))[0].matricula;
    await firstValueFrom(
      service.salvarEntradas(202610, [
        { matricula, contratoId: `demo-${matricula}`, valores: { fator: 1, removida: 7 } },
      ]),
    );
    salvo.variaveis = salvo.variaveis.filter((v) => v.id !== 'removida');
    await firstValueFrom(service.salvarFluxo(salvo));
    const fixture = TestBed.createComponent(EntradasCompetenciaComponent),
      c = fixture.componentInstance;
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('removida');
    expect(fixture.nativeElement.textContent).toContain('7');
    c.editar(c.colaboradores()[0]);
    c.form.controls['fator'].setValue(2);
    c.aplicar();
    expect(c.entradas()[0].valores['removida']).toBe(7);
    c.salvar();
    expect(c.alterado()).toBe(true);
    expect((await firstValueFrom(service.listarEntradas(202610)))[0].valores['removida']).toBe(7);
    const confirmar = vi.spyOn(window, 'confirm').mockReturnValue(false);
    c.removerIncompativel(matricula, 'removida');
    expect(c.entradas()[0].valores['removida']).toBe(7);
    confirmar.mockReturnValue(true);
    fixture.detectChanges();
    const remover = fixture.nativeElement.querySelector(
      'button[aria-label="Remover removida da carga de ' + matricula + '"]',
    ) as HTMLButtonElement;
    remover.click();
    expect(c.incompativeis()).toEqual([]);
    expect((await firstValueFrom(service.listarEntradas(202610)))[0].valores['removida']).toBe(7);
    c.salvar();
    const entradas = await firstValueFrom(service.listarEntradas(202610));
    expect(entradas[0].valores).toEqual({ fator: 2 });
    expect(
      (await firstValueFrom(service.listarUploads(202610)))[0].entradasColaborador[0].valores[
        'removida'
      ],
    ).toBe(7);
    confirmar.mockRestore();
    fixture.destroy();
  });
  it('identifica valores de entradas desabilitadas sem transformá-los em zero', async () => {
    const matricula = (await firstValueFrom(service.listarColaboradores()))[0].matricula;
    await firstValueFrom(
      service.salvarEntradas(202610, [
        { matricula, contratoId: `demo-${matricula}`, valores: { fator: 0 } },
      ]),
    );
    const fluxo = (await firstValueFrom(service.listarFluxos()))[0];
    for (const v of fluxo.variaveis.filter((v) => v.tipo !== 'CONTRATUAL')) v.habilitada = false;
    await firstValueFrom(service.salvarFluxo(fluxo));
    const fixture = TestBed.createComponent(EntradasCompetenciaComponent),
      c = fixture.componentInstance;
    fixture.detectChanges();
    expect(c.incompativeis()).toEqual([
      { matricula, id: 'fator', valor: 0, motivo: 'Desabilitada ou não é mais uma entrada' },
    ]);
    expect(c.alterado()).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('fator');
    fixture.destroy();
  });
  it('filtra referências por identificador e impede seleção de variável desabilitada', () => {
    const fixture = TestBed.createComponent(MotorFolhaComponent),
      c = fixture.componentInstance;
    c.lista.set(true);
    c.fluxo.update((f) => ({
      ...f!,
      variaveis: [
        ...f!.variaveis,
        { ...f!.variaveis[1], id: 'inativa', nome: 'Entrada inativa', habilitada: false },
      ],
    }));
    c.editarVariavel('bruto');
    c.buscaDependencia.set('inativa');
    fixture.detectChanges();
    const campo = fixture.nativeElement.querySelector(
      'fieldset input[type="checkbox"]',
    ) as HTMLInputElement;
    expect(campo.disabled).toBe(true);
    expect(fixture.nativeElement.querySelector('fieldset').textContent).toContain(
      'inativa (desabilitada)',
    );
    c.buscaDependencia.set('salario_base');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('fieldset').textContent).toContain(
      'Salário base · salario_base',
    );
    fixture.destroy();
  });
  it.each(['FECHADA', 'PUBLICADA'] as const)(
    'consulta valores antigos de %s sem usar nomes e salários atuais',
    (status) => {
      const dados = TestBed.inject(FOLHA_DADOS),
        estado = dados.lerEstado();
      const matricula = estado.colaboradoresAtivos[0].matricula;
      estado.competencias.find((c) => c.id === 202610)!.status = status;
      estado.entradas[202610] = [
        { matricula, contratoId: `demo-${matricula}`, valores: { fator: 7, antiga: 9 } },
      ];
      dados.salvarEstado(estado);
      const fixture = TestBed.createComponent(EntradasCompetenciaComponent);
      fixture.detectChanges();
      const texto = fixture.nativeElement.textContent;
      expect(texto).toContain('antiga');
      expect(texto).toContain('7');
      expect(texto).not.toContain('Fator de exemplo');
      expect(texto).toContain('não registrado');
      fixture.destroy();
    },
  );
  it('protege rubricas pendentes ao atualizar ou fechar a aba', () => {
    const fixture = TestBed.createComponent(RubricasComponent),
      c = fixture.componentInstance;
    c.abrir();
    c.form.markAsDirty();
    fixture.detectChanges();
    const evento = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(evento);
    expect(evento.defaultPrevented).toBe(true);
    c.form.markAsPristine();
    const semEdicao = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(semEdicao);
    expect(semEdicao.defaultPrevented).toBe(false);
    fixture.destroy();
  });
  it.each(['alteradas', 'removidas'])(
    'preserva entradas encerradas com variáveis %s',
    async (mudanca) => {
      const matricula = (await firstValueFrom(service.listarColaboradores()))[0].matricula;
      await firstValueFrom(
        service.salvarEntradas(202610, [
          { matricula, contratoId: `demo-${matricula}`, valores: { fator: 0.25 } },
        ]),
      );
      await firstValueFrom(service.recalcular(202610));
      await firstValueFrom(service.fechar(202610));
      const contexto = (await firstValueFrom(service.buscarContextoEntradas(202610)))!;
      expect(contexto.colaboradores[0]).not.toHaveProperty('cpf');
      contexto.colaboradores[0].salarioBase = 888888;
      const fluxo = (await firstValueFrom(service.listarFluxos()))[0];
      fluxo.variaveis.find((v) => v.id === 'fator')!.nome = 'Nome posterior';
      fluxo.variaveis.find((v) => v.id === 'fator')!.habilitada = false;
      fluxo.variaveis.find((v) => v.id === 'adicional')!.habilitada = false;
      fluxo.variaveis.find((v) => v.id === 'bruto')!.habilitada = false;
      if (mudanca === 'removidas') fluxo.variaveis = [];
      await firstValueFrom(service.salvarFluxo(fluxo));
      const dados = TestBed.inject(FOLHA_DADOS),
        estado = dados.lerEstado();
      estado.colaboradoresAtivos[0].salarioBase = 999999;
      dados.salvarEstado(estado);
      const fixture = TestBed.createComponent(EntradasCompetenciaComponent);
      fixture.detectChanges();
      const texto = fixture.nativeElement.textContent;
      expect(texto).toContain('Fator de exemplo');
      expect(texto).toContain('0.25');
      expect(texto).toContain('7200');
      expect(texto).not.toContain('Nome posterior');
      expect(texto).not.toContain('999999');
      fixture.destroy();
    },
  );
  it('recusa colunas extras na importação de entradas sem substituir a carga salva', async () => {
    const fluxo = (await firstValueFrom(service.listarFluxos()))[0];
    expect(() =>
      importarEntradas('matricula;variavel;valor;atrasos\nMAT;fator;1;2', fluxo.variaveis),
    ).toThrow('matricula;variavel;valor');
    expect(await firstValueFrom(service.listarEntradas(202610))).toEqual([]);
  });
  it('não oferece processamento local para 13º na lista ou revisão', async () => {
    const fluxo = (await firstValueFrom(service.listarFluxos()))[0];
    const competencia = await firstValueFrom(
      service.abrirCompetencia(2026, 12, 'DECIMO_TERCEIRO', fluxo.nome),
    );
    const lista = TestBed.createComponent(FolhaPagamentoComponent);
    lista.detectChanges();
    const tabela: HTMLElement = lista.nativeElement;
    const linha = [...tabela.querySelectorAll('tr')].find((r) =>
      r.textContent.includes('13º/2026'),
    ) as HTMLElement;
    expect(linha.textContent).toContain('depende do backend');
    const botao = [...linha.querySelectorAll('button')].find((b) =>
      b.textContent?.includes('Indisponível'),
    );
    expect(botao?.disabled).toBe(true);
    (TestBed.inject(ActivatedRoute).snapshot.paramMap as unknown as Map<string, string>).set(
      'competenciaId',
      String(competencia.id),
    );
    const revisao = TestBed.createComponent(RevisaoFolhaComponent);
    revisao.detectChanges();
    expect(revisao.nativeElement.textContent).toContain('depende do backend');
    expect(revisao.nativeElement.textContent).not.toContain('Use “Recalcular lote”');
    lista.destroy();
    revisao.destroy();
  });
  it('não remove variável referenciada e preserva o formulário ao cancelar descarte', () => {
    const fixture = TestBed.createComponent(MotorFolhaComponent),
      c = fixture.componentInstance;
    c.lista.set(true);
    c.removerVariavel('salario_base');
    expect(c.erro()).toContain('consumidores');
    c.editarVariavel('fator');
    c.formVariavel.controls.nome.setValue('Rascunho');
    c.formVariavel.markAsDirty();
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    c.fecharDialogo();
    expect(c.dialogo()).toBe('variavel');
    expect(c.formVariavel.controls.nome.value).toBe('Rascunho');
    vi.restoreAllMocks();
    fixture.destroy();
  });
  it('cria e filtra rubrica; código inválido mantém o diálogo aberto', async () => {
    const fixture = TestBed.createComponent(RubricasComponent),
      c = fixture.componentInstance;
    fixture.detectChanges();
    c.abrir();
    c.form.patchValue({ descricao: 'Verba de teste' });
    c.salvar();
    expect(c.dialogo()).toBe(true);
    c.form.patchValue({ codigo: 'DEMO-TESTE' });
    c.salvar();
    expect(c.dialogo()).toBe(false);
    c.busca.set('DEMO-TESTE');
    expect(c.filtradas()).toHaveLength(1);
    const rubrica = c.filtradas()[0];
    c.abrir(rubrica);
    c.form.patchValue({ habilitada: false });
    c.salvar();
    c.status.set('false');
    expect(c.filtradas()[0].habilitada).toBe(false);
    fixture.destroy();
  });
  it('aplica entrada zero ao contrato e guarda apenas ao salvar a carga', async () => {
    const fixture = TestBed.createComponent(EntradasCompetenciaComponent),
      c = fixture.componentInstance;
    fixture.detectChanges();
    c.editar(c.colaboradores()[0]);
    c.form.controls['fator'].setValue(0);
    c.form.markAsDirty();
    c.aplicar();
    expect(c.alterado()).toBe(true);
    expect(await firstValueFrom(service.listarEntradas(c.id))).toEqual([]);
    c.salvar();
    expect(c.alterado()).toBe(false);
    expect((await firstValueFrom(service.listarEntradas(c.id)))[0].valores['fator']).toBe(0);
    fixture.destroy();
  });
  it('revisão habilita fechar somente após calcular e exige justificativa na reabertura', async () => {
    const fixture = TestBed.createComponent(RevisaoFolhaComponent),
      c = fixture.componentInstance;
    fixture.detectChanges();
    expect(c.resumo()?.competencia.status).toBe('ABERTA');
    c.fechar();
    expect(c.resumo()?.competencia.status).toBe('ABERTA');
    c.recalcular();
    fixture.detectChanges();
    expect(c.resumo()?.competencia.status).toBe('CALCULADA');
    expect(fixture.nativeElement.textContent).toContain('Fechar competência');
    c.fechar();
    expect(c.resumo()?.competencia.status).toBe('FECHADA');
    c.abrirReabertura();
    c.justificativa.set('curta');
    c.reabrir();
    expect(c.resumo()?.competencia.status).toBe('FECHADA');
    c.justificativa.set('Conferência extraordinária das entradas demonstrativas.');
    c.reabrir();
    expect(c.resumo()?.competencia.status).toBe('ABERTA');
    expect(c.resumo()?.contratos).toEqual([]);
    fixture.destroy();
  });
});

import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, Observable, defer, map, of, shareReplay, switchMap, take } from 'rxjs';
import {
  nextLocalId,
  readLocalValue,
  writeLocalValue,
} from '../../../core/storage/local-storage-value';
import { DepartamentoService } from '../../gestor-rh/departamentos/departamentos.service';
import { EmpresaOpcao, Estabelecimento, EstabelecimentoFormValue } from './estabelecimentos.models';

interface EstabelecimentoLocalState {
  registros: Estabelecimento[];
  empresas: EmpresaOpcao[];
}

interface EstruturaOrganizacionalJson {
  estabelecimentos: Estabelecimento[];
  empresas: EmpresaOpcao[];
}

const STORAGE_KEY = 'volsung:estabelecimentos:v1';
const DATA_URL = '/mock-data/estrutura-organizacional.json';

@Injectable({ providedIn: 'root' })
export class EstabelecimentoService {
  private readonly http = inject(HttpClient);
  private readonly departamentoService = inject(DepartamentoService);
  private readonly registrosSubject = new BehaviorSubject<Estabelecimento[]>([]);
  private empresas: EmpresaOpcao[] = [];

  private readonly inicializacao$ = defer(() => {
    const localState = readLocalValue<EstabelecimentoLocalState>(STORAGE_KEY);

    if (localState) {
      this.aplicarEstado(localState);
      return of(undefined);
    }

    return this.http.get<EstruturaOrganizacionalJson>(DATA_URL).pipe(
      map((seed) => {
        this.aplicarEstado({ registros: seed.estabelecimentos, empresas: seed.empresas });
        this.persistir();
      }),
    );
  }).pipe(shareReplay({ bufferSize: 1, refCount: false }));

  listarTodos(): Observable<Estabelecimento[]> {
    return this.inicializacao$.pipe(
      switchMap(() => this.registrosSubject.asObservable()),
      map((registros) => registros.map((registro) => ({ ...registro }))),
    );
  }

  listarEmpresas(): Observable<EmpresaOpcao[]> {
    return this.inicializacao$.pipe(map(() => this.empresas.map((empresa) => ({ ...empresa }))));
  }

  buscarPorId(id: number): Observable<Estabelecimento> {
    return this.listarTodos().pipe(
      take(1),
      map((registros) => {
        const registro = registros.find((item) => item.id === id);
        if (!registro) {
          throw new Error('Estabelecimento não encontrado.');
        }
        return registro;
      }),
    );
  }

  criar(value: EstabelecimentoFormValue): Observable<Estabelecimento> {
    return this.inicializacao$.pipe(
      take(1),
      map(() => {
        const registros = this.registrosSubject.value;
        const normalizedValue = this.validar(value, registros);
        const novoRegistro: Estabelecimento = {
          id: nextLocalId(registros),
          ...normalizedValue,
        };

        this.atualizarRegistros([...registros, novoRegistro]);
        return { ...novoRegistro };
      }),
    );
  }

  atualizar(id: number, value: EstabelecimentoFormValue): Observable<Estabelecimento> {
    return this.inicializacao$.pipe(
      take(1),
      map(() => {
        const registros = this.registrosSubject.value;
        if (!registros.some((registro) => registro.id === id)) {
          throw new Error('Estabelecimento não encontrado.');
        }

        const normalizedValue = this.validar(value, registros, id);
        const atualizado: Estabelecimento = { id, ...normalizedValue };
        this.atualizarRegistros(
          registros.map((registro) => (registro.id === id ? atualizado : registro)),
        );
        return { ...atualizado };
      }),
    );
  }

  excluirLocal(id: number): Observable<void> {
    return this.inicializacao$.pipe(
      take(1),
      switchMap(() => this.departamentoService.possuiVinculoComEstabelecimento(id)),
      map((emUso) => {
        if (emUso) {
          throw new Error('Não é possível excluir um estabelecimento vinculado a departamentos.');
        }
        this.atualizarRegistros(
          this.registrosSubject.value.filter((registro) => registro.id !== id),
        );
      }),
    );
  }

  private validar(
    value: EstabelecimentoFormValue,
    registros: Estabelecimento[],
    idAtual?: number,
  ): Omit<Estabelecimento, 'id'> {
    const nomeEstabelecimento = value.nomeEstabelecimento.trim();
    const cnpj = value.cnpj.replace(/\D/g, '');

    if (!nomeEstabelecimento || !/^\d{14}$/.test(cnpj) || value.empresaId === null) {
      throw new Error('Preencha os campos obrigatórios corretamente.');
    }
    if (!this.empresas.some((empresa) => empresa.id === value.empresaId)) {
      throw new Error('Selecione uma empresa válida.');
    }
    if (registros.some((registro) => registro.cnpj === cnpj && registro.id !== idAtual)) {
      throw new Error('Já existe um estabelecimento cadastrado com este CNPJ.');
    }

    return { nomeEstabelecimento, cnpj, empresaId: value.empresaId };
  }

  private aplicarEstado(state: EstabelecimentoLocalState): void {
    this.empresas = state.empresas.map((empresa) => ({ ...empresa }));
    this.registrosSubject.next(state.registros.map((registro) => ({ ...registro })));
  }

  private atualizarRegistros(registros: Estabelecimento[]): void {
    this.registrosSubject.next(registros);
    this.persistir();
  }

  private persistir(): void {
    writeLocalValue<EstabelecimentoLocalState>(STORAGE_KEY, {
      registros: this.registrosSubject.value,
      empresas: this.empresas,
    });
  }
}

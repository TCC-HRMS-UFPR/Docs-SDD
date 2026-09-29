import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, Observable, defer, map, of, shareReplay, switchMap, take } from 'rxjs';
import {
  nextLocalId,
  readLocalValue,
  writeLocalValue,
} from '../../../core/storage/local-storage-value';
import { identificarTipoDepartamento, normalizarDepartamento } from './departamentos-hierarchy';
import {
  Departamento,
  DepartamentoFormValue,
  DepartamentoPaiOpcao,
  GestorOpcao,
  TipoDepartamento,
} from './departamentos.models';

interface DepartamentoLocalState {
  registros: Departamento[];
  gestores: GestorOpcao[];
}

interface EstruturaOrganizacionalJson {
  departamentos: Departamento[];
  gestores: GestorOpcao[];
}

const STORAGE_KEY = 'volsung:departamentos:v1';
const DATA_URL = '/mock-data/estrutura-organizacional.json';

@Injectable({ providedIn: 'root' })
export class DepartamentoService {
  private readonly http = inject(HttpClient);
  private readonly registrosSubject = new BehaviorSubject<Departamento[]>([]);
  private gestores: GestorOpcao[] = [];

  private readonly inicializacao$ = defer(() => {
    const localState = readLocalValue<DepartamentoLocalState>(STORAGE_KEY);

    if (localState) {
      this.aplicarEstado(localState);
      return of(undefined);
    }

    return this.http.get<EstruturaOrganizacionalJson>(DATA_URL).pipe(
      map((seed) => {
        this.aplicarEstado({ registros: seed.departamentos, gestores: seed.gestores });
        this.persistir();
      }),
    );
  }).pipe(shareReplay({ bufferSize: 1, refCount: false }));

  listarTodos(): Observable<Departamento[]> {
    return this.inicializacao$.pipe(
      switchMap(() => this.registrosSubject.asObservable()),
      map((registros) => registros.map((registro) => ({ ...registro }))),
    );
  }

  listarPorTipo(tipo: TipoDepartamento): Observable<Departamento[]> {
    return this.listarTodos().pipe(
      map((registros) =>
        registros.filter((registro) => identificarTipoDepartamento(registro, registros) === tipo),
      ),
    );
  }

  listarGestores(): Observable<GestorOpcao[]> {
    return this.inicializacao$.pipe(map(() => this.gestores.map((gestor) => ({ ...gestor }))));
  }

  listarOpcoesPai(tipo: TipoDepartamento): Observable<DepartamentoPaiOpcao[]> {
    const tipoPai = tipo === 'GERENCIA' ? 'DIRETORIA' : tipo === 'COORDENACAO' ? 'GERENCIA' : null;

    if (!tipoPai) {
      return of([]);
    }

    return this.listarPorTipo(tipoPai).pipe(
      map((registros) =>
        registros.map((registro) => ({
          id: registro.id,
          nome: registro.nomeDepartamento,
          estabelecimentoId: registro.estabelecimentoId,
        })),
      ),
    );
  }

  buscarPorId(id: number): Observable<Departamento> {
    return this.listarTodos().pipe(
      take(1),
      map((registros) => {
        const registro = registros.find((item) => item.id === id);
        if (!registro) {
          throw new Error('Departamento não encontrado.');
        }
        return registro;
      }),
    );
  }

  criar(tipo: TipoDepartamento, value: DepartamentoFormValue): Observable<Departamento> {
    return this.inicializacao$.pipe(
      take(1),
      map(() => {
        const registros = this.registrosSubject.value;
        const normalizedValue = normalizarDepartamento(tipo, value, registros);
        const novoRegistro: Departamento = {
          id: nextLocalId(registros),
          ...normalizedValue,
        };

        this.atualizarRegistros([...registros, novoRegistro]);
        return { ...novoRegistro };
      }),
    );
  }

  atualizar(
    id: number,
    tipo: TipoDepartamento,
    value: DepartamentoFormValue,
  ): Observable<Departamento> {
    return this.inicializacao$.pipe(
      take(1),
      map(() => {
        const registros = this.registrosSubject.value;
        if (!registros.some((registro) => registro.id === id)) {
          throw new Error('Departamento não encontrado.');
        }

        const normalizedValue = normalizarDepartamento(tipo, value, registros);
        const atualizado: Departamento = { id, ...normalizedValue };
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
      map(() => {
        const registros = this.registrosSubject.value;
        if (registros.some((registro) => registro.departamentoPaiId === id)) {
          throw new Error('Não é possível excluir um departamento que possui unidades vinculadas.');
        }
        this.atualizarRegistros(registros.filter((registro) => registro.id !== id));
      }),
    );
  }

  possuiVinculoComEstabelecimento(estabelecimentoId: number): Observable<boolean> {
    return this.listarTodos().pipe(
      take(1),
      map((registros) =>
        registros.some((registro) => registro.estabelecimentoId === estabelecimentoId),
      ),
    );
  }

  private aplicarEstado(state: DepartamentoLocalState): void {
    this.gestores = state.gestores.map((gestor) => ({ ...gestor }));
    this.registrosSubject.next(state.registros.map((registro) => ({ ...registro })));
  }

  private atualizarRegistros(registros: Departamento[]): void {
    this.registrosSubject.next(registros);
    this.persistir();
  }

  private persistir(): void {
    writeLocalValue<DepartamentoLocalState>(STORAGE_KEY, {
      registros: this.registrosSubject.value,
      gestores: this.gestores,
    });
  }
}

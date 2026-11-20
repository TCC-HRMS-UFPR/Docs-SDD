import { ChangeDetectionStrategy, Component, inject, output } from '@angular/core';
import Keycloak from 'keycloak-js';
import { FolhaPagamentoService } from './folha-pagamento.service';

@Component({
  selector: 'app-modo-folha',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <aside
      class="mx-auto mb-5 max-w-7xl border border-amber-300 bg-amber-50 p-4 text-sm text-amber-950"
      aria-label="Modo da folha"
    >
      @if (service.modo() === 'NAO_SELECIONADO') {
        <h1 class="text-lg font-semibold">Folha de pagamento</h1>
        <p class="mt-2">
          O serviço de folha ainda não está disponível nesta versão. Explore o fluxo com os três
          contratos fictícios da demonstração. Use somente arquivos de exemplo na importação.
        </p>
        <p class="mt-2">
          Os dados e rascunhos da demonstração duram até recarregar a página. O armazenamento antigo
          é preservado e não é carregado nesta sessão.
        </p>
        <div class="mt-3 flex flex-wrap gap-3">
          <button
            type="button"
            class="rounded border border-amber-800 bg-white px-4 py-2 font-semibold focus-visible:outline-2"
            (click)="selecionar('DEMONSTRACAO')"
          >
            Abrir demonstração
          </button>
          <button
            type="button"
            class="rounded border border-amber-800 px-4 py-2 focus-visible:outline-2"
            (click)="selecionar('API')"
          >
            Ver situação da integração
          </button>
        </div>
      } @else if (service.modo() === 'DEMONSTRACAO') {
        <strong>Demonstração com dados fictícios — sem validade fiscal.</strong>
        <p>
          Fatores ilustrativos; não representam regras de INSS, IRRF ou convenção coletiva.
          Alterações e rascunhos ficam apenas nesta sessão. Use somente arquivos fictícios.
        </p>
      } @else {
        <strong>Integração pendente.</strong>
        <p>
          A API e seus contratos ainda serão definidos pela equipe de backend. Nenhuma requisição de
          folha será enviada.
        </p>
        <button
          type="button"
          class="ml-3 underline focus-visible:outline-2"
          (click)="service.voltarAEscolha()"
        >
          Voltar à escolha de modo
        </button>
      }
    </aside>
  `,
})
export class ModoFolhaComponent {
  readonly service = inject(FolhaPagamentoService);
  readonly iniciar = output<void>();
  constructor() {
    this.service.vincularConta(inject(Keycloak, { optional: true })?.subject ?? null);
  }
  selecionar(modo: 'DEMONSTRACAO' | 'API'): void {
    this.service.selecionarModo(modo);
    this.iniciar.emit();
  }
}

import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  computed,
  effect,
  inject,
  input,
  signal,
} from '@angular/core';
import { FotosColaboradoresService } from '../services/fotos-colaboradores.service';

@Component({
  selector: 'app-colaborador-avatar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    'aria-hidden': 'true',
    '[style.width.px]': 'tamanho()',
    '[style.height.px]': 'tamanho()',
    '[style.font-size.px]': 'tamanho() / 3',
    style:
      'display:inline-flex;flex-shrink:0;align-items:center;justify-content:center;border-radius:50%;overflow:hidden;background:#e0e7ff;color:#3730a3;font-weight:700',
  },
  template: `
    @if (url(); as imagem) {
      <img
        [src]="imagem"
        alt=""
        width="512"
        height="512"
        style="width:100%;height:100%;object-fit:cover"
        (error)="url.set(null)"
      />
    } @else {
      {{ iniciais() }}
    }
  `,
})
export class ColaboradorAvatarComponent implements AfterViewInit, OnDestroy {
  readonly id = input.required<number>();
  readonly nome = input.required<string>();
  readonly versao = input<string | null>();
  readonly tamanho = input(36);
  readonly url = signal<string | null>(null);
  readonly iniciais = computed(() => {
    const partes = this.nome().trim().split(/\s+/);
    return (partes[0]?.[0] ?? '') + (partes.length > 1 ? partes.at(-1)![0] : '');
  });
  private readonly elemento = inject(ElementRef<HTMLElement>);
  private readonly fotos = inject(FotosColaboradoresService);
  private readonly visivel = signal(false);
  private observador?: IntersectionObserver;

  constructor() {
    effect((limpar) => {
      const versao = this.versao();
      const id = this.id();
      this.url.set(null);
      if (!versao || !this.visivel()) return;
      const foto = this.fotos.obter(id, versao);
      const inscricao = foto.imagem$.subscribe({
        next: (url) => this.url.set(url),
        error: () => this.url.set(null),
      });
      limpar(() => {
        inscricao.unsubscribe();
        foto.liberar();
      });
    });
  }

  ngAfterViewInit(): void {
    if (typeof IntersectionObserver === 'undefined') {
      this.visivel.set(true);
      return;
    }
    this.observador = new IntersectionObserver((entradas) => {
      this.visivel.set(entradas.some((entrada) => entrada.isIntersecting));
    });
    this.observador.observe(this.elemento.nativeElement);
  }

  ngOnDestroy(): void {
    this.observador?.disconnect();
  }
}

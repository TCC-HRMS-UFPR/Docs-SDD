import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../../core/services/auth.service';
import { AssistenteService } from '../../core/assistente/assistente.service';

@Component({
  selector: 'app-assistente-chat',
  standalone: true,
  imports: [FormsModule, DialogModule, ButtonModule],
  templateUrl: './assistente-chat.html',
  styleUrl: './assistente-chat.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AssistenteChatComponent {
  readonly auth = inject(AuthService);
  readonly service = inject(AssistenteService);
  readonly texto = signal('');
  readonly avisoCopia = signal('');
  readonly pergunta = viewChild<ElementRef<HTMLTextAreaElement>>('pergunta');
  readonly gatilho = viewChild<ElementRef<HTMLButtonElement>>('gatilho');
  constructor() {
    effect(() => {
      this.service.revisao();
      this.texto.set('');
      this.avisoCopia.set('');
    });
  }
  abrir(): void {
    this.service.conferirSessao();
    this.service.contexto.aberto.set(true);
  }
  enviar(): void {
    if (this.service.enviar(this.texto())) this.texto.set('');
  }
  focarMensagem(): void {
    this.pergunta()?.nativeElement.focus();
  }
  restaurarFoco(): void {
    this.gatilho()?.nativeElement.focus();
  }
  origem(): string {
    const contexto = this.service.contexto.atual();
    if (contexto.origem === 'SERVIDOR')
      return contexto.contratoId
        ? 'Contrato oficial consultado no servidor'
        : 'Catálogo oficial, sem contrato selecionado';
    return contexto.origem === 'DEMONSTRACAO'
      ? 'Demonstração com dados fictícios'
      : 'Rascunho local, sem valor oficial';
  }
  async copiar(expressao: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(expressao);
      this.avisoCopia.set('Expressão copiada. Nenhum cadastro foi alterado.');
    } catch {
      this.avisoCopia.set('Não foi possível copiar. Selecione a expressão e copie manualmente.');
    }
  }
}

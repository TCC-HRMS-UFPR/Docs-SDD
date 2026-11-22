import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';

import { AdmissaoApiService } from '../../core/services/admissao-api.service';
import { AdmissoesEmAndamentoComponent } from './admissoes-em-andamento';

describe('AdmissoesEmAndamentoComponent', () => {
  const api = {
    listarEmAndamento: vi.fn(),
    cancelar: vi.fn(),
  };

  beforeEach(() => {
    api.listarEmAndamento
      .mockReset()
      .mockReturnValue(of([{ id: 9, nomeCompleto: 'Sofia Ribeiro Nunes' }]));
    api.cancelar.mockReset().mockReturnValue(of({ id: 9, status: 'CANCELADA' }));
    TestBed.configureTestingModule({
      imports: [AdmissoesEmAndamentoComponent],
      providers: [provideRouter([]), { provide: AdmissaoApiService, useValue: api }],
    });
  });

  it('lista as admissões em andamento com link para continuar', () => {
    const fixture = TestBed.createComponent(AdmissoesEmAndamentoComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Sofia Ribeiro Nunes');
    const link = fixture.nativeElement.querySelector('a[href="/rh/admissoes/9/dados-pessoais"]');
    expect(link).not.toBeNull();
  });

  it('cancela depois de confirmar e recarrega a lista', () => {
    const fixture = TestBed.createComponent(AdmissoesEmAndamentoComponent);
    fixture.detectChanges();
    const componente = fixture.componentInstance;

    componente.pedirCancelamento({ id: 9, nomeCompleto: 'Sofia Ribeiro Nunes' });
    expect(api.cancelar).not.toHaveBeenCalled();
    componente.confirmarCancelamento();

    expect(api.cancelar).toHaveBeenCalledWith(9);
    expect(componente.sucesso()).toBe('Admissão de Sofia Ribeiro Nunes cancelada.');
    expect(api.listarEmAndamento).toHaveBeenCalledTimes(2);
  });
});

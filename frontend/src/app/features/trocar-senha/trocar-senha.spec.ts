import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TrocarSenhaComponent } from './trocar-senha';

describe('TrocarSenhaComponent', () => {
  let component: TrocarSenhaComponent;
  let fixture: ComponentFixture<TrocarSenhaComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TrocarSenhaComponent],
      providers: [provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(TrocarSenhaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create with submit disabled', () => {
    expect(component).toBeTruthy();
    expect(fixture.nativeElement.querySelector('button[type="submit"]').disabled).toBe(true);
  });

  it('should reject different new passwords', () => {
    component.currentPassword = 'atual';
    component.newPassword = 'nova';
    component.confirmPassword = 'outra';

    component.alterarSenha();

    expect(component.errorMessage).toBe('As novas senhas não são iguais');
  });

  it('should reject the current password as the new password', () => {
    component.currentPassword = 'mesma';
    component.newPassword = 'mesma';
    component.confirmPassword = 'mesma';

    component.alterarSenha();

    expect(component.errorMessage).toBe('A nova senha não pode ser igual à senha atual');
  });
});

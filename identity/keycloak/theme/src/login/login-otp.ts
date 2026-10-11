import { ChangeDetectionStrategy, Component, forwardRef } from "@angular/core";
import { LoginOtpComponent } from "@keycloakify/angular/login/pages/login-otp";
import { ComponentReference } from "@keycloakify/angular/login/classes/component-reference";
import { KcClassDirective } from "@keycloakify/angular/login/directives/kc-class";
import { KcSanitizePipe } from "@keycloakify/angular/lib/pipes/kc-sanitize";

@Component({
  selector: "volsung-login-otp",
  imports: [KcClassDirective, KcSanitizePipe],
  templateUrl: "./login-otp.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [
    {
      provide: ComponentReference,
      useExisting: forwardRef(() => VolsungLoginOtpComponent),
    },
  ],
})
export class VolsungLoginOtpComponent extends LoginOtpComponent {
  override displayMessage =
    !this.kcContext.messagesPerField.existsError("totp");
}

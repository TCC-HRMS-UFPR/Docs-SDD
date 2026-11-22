import { i18nBuilder } from "@keycloakify/angular/login";
import type { ThemeName } from "../kc.gen";

const { getI18n, ofTypeI18n } = i18nBuilder
  .withThemeName<ThemeName>()
  .withCustomTranslations({
    "pt-BR": {
      volsungPasswordUpdateError:
        "Não foi possível atualizar a senha. Use uma senha diferente das últimas cinco e que cumpra os critérios. Se o erro continuar, tente novamente mais tarde.",
      emailSentMessage:
        "Se houver uma conta ativa com este acesso, enviaremos ao e-mail cadastrado um link para redefinir a senha. Confira também a pasta de spam.",
      emailInstruction:
        "Informe seu nome de usuário ou e-mail de acesso. Enviaremos um link para você escolher uma nova senha.",
      emailLinkIdpTitle: "Verifique seu e-mail",
      usernameOrEmail: "E-mail pessoal",
      invalidUserMessage: "Usuário ou senha inválidos.",
      accountDisabledMessage:
        "Não foi possível realizar login. Favor, entrar em contato com o setor de Recursos Humanos.",
    },
    en: {
      volsungPasswordUpdateError:
        "Unable to update your password. Choose a password that meets the policy and differs from your last five passwords. If the problem continues, try again later.",
      emailSentMessage:
        "If an active account matches, we will send a password reset link to its registered email. Check your spam folder too.",
      emailInstruction:
        "Enter your username or email to receive a link to choose a new password.",
      emailLinkIdpTitle: "Check your email",
      usernameOrEmail: "Personal email",
      invalidUserMessage: "Invalid username or password.",
      accountDisabledMessage:
        "Unable to sign in. Please contact the Human Resources department.",
    },
  })
  .build();

type I18n = typeof ofTypeI18n;

export { getI18n, type I18n };

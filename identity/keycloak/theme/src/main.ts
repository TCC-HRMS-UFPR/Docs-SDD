import { bootstrapApplication } from "@angular/platform-browser";
import { appConfig } from "./app.config";
import { bootstrapKcApplication } from "./kc.gen";
import { normalizePasswordError } from "./login/password-error";

void (async () => {
  if (window.kcContext === undefined) {
    const { NoContextComponent } = await import("./no-context.component");
    await bootstrapApplication(NoContextComponent, appConfig);
    return;
  }

  if (window.kcContext.pageId === "login-update-password.ftl") {
    const { getI18n } = await import("./login/i18n");
    const { i18n, prI18n_currentLanguage } = getI18n({
      kcContext: window.kcContext,
    });
    const messages = prI18n_currentLanguage
      ? await prI18n_currentLanguage
      : i18n;
    normalizePasswordError(
      window.kcContext,
      messages.msgStr("volsungPasswordUpdateError"),
    );
  }
  await bootstrapKcApplication({
    kcContext: window.kcContext,
    bootstrapApplication: ({ KcRootComponent, kcProvider }) =>
      bootstrapApplication(KcRootComponent, {
        ...appConfig,
        providers: [...appConfig.providers, kcProvider],
      }),
  });
})();

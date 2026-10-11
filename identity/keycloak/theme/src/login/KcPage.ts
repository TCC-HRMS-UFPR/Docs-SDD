import {
  getDefaultPageComponent,
  type KcPage,
} from "@keycloakify/angular/login";
import { UserProfileFormFieldsComponent } from "@keycloakify/angular/login/components/user-profile-form-fields";
import { TemplateComponent } from "@keycloakify/angular/login/template";
import type { ClassKey } from "keycloakify/login";
import type { KcContext } from "./KcContext";
import "./volsung.css";
import { VolsungLoginOtpComponent } from "./login-otp";

export const classes = {} satisfies Partial<Record<ClassKey, string>>;
export const doUseDefaultCss = true;
export const doMakeUserConfirmPassword = true;

export async function getKcPage(pageId: KcContext["pageId"]): Promise<KcPage> {
  return {
    PageComponent:
      pageId === "login-otp.ftl"
        ? VolsungLoginOtpComponent
        : await getDefaultPageComponent(pageId),
    TemplateComponent,
    UserProfileFormFieldsComponent,
    doMakeUserConfirmPassword,
    doUseDefaultCss,
    classes,
  };
}

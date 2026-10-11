import type { KcContext } from "./KcContext";

export function normalizePasswordError(
  context: KcContext,
  message: string,
): void {
  if (
    context.pageId !== "login-update-password.ftl" ||
    context.message?.type !== "error"
  ) {
    return;
  }
  if (
    /^Error updating password\.?$/.test(context.message.summary) ||
    context.message.summary.startsWith(
      "Could not execute the password modify extended operation for DN [",
    )
  ) {
    context.message.summary = message;
  }
}

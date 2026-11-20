import { readFileSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import { resolve, dirname } from "node:path";

// Não usa shell/source nem imprime valores. Apenas variáveis IA explicitamente permitidas.
const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const keys = [
  "VOLSUNG_IA_ENABLED",
  "VOLSUNG_IA_CLOUDFLARE_ACCOUNT_ID",
  "VOLSUNG_IA_CLOUDFLARE_GATEWAY_ID",
  "VOLSUNG_IA_CLOUDFLARE_API_TOKEN",
  "VOLSUNG_IA_MODEL_ROUTE",
  "VOLSUNG_IA_REQUEST_TIMEOUT",
  "VOLSUNG_IA_MAX_OUTPUT_TOKENS",
];
const env = { ...process.env };
let source;
try {
  source = readFileSync(resolve(root, ".env"), "utf8");
} catch {
  console.error("Teste externo não executado: .env indisponível.");
  process.exit(2);
}
for (const line of source.split(/\r?\n/)) {
  const match = line.match(/^\s*(?:export\s+)?([A-Z_0-9]+)\s*=\s*(.*?)\s*$/);
  if (!match || !keys.includes(match[1])) continue;
  let value = match[2];
  if (
    (value.startsWith('"') && value.endsWith('"')) ||
    (value.startsWith("'") && value.endsWith("'"))
  )
    value = value.slice(1, -1);
  else value = value.replace(/\s+#.*$/, "").trim();
  env[match[1]] = value;
}
const missing = keys.slice(1, 5).filter((key) => !env[key]);
if (missing.length || env.VOLSUNG_IA_ENABLED !== "true") {
  console.error(
    "Teste externo não executado: configuração IA ausente/incompleta ou desabilitada.",
  );
  if (missing.length)
    console.error(`Variáveis ausentes: ${missing.join(", ")}`);
  process.exit(2);
}
env.VOLSUNG_IA_LIVE_TEST = "true";
const result = spawnSync(
  "sh",
  [
    "./gradlew",
    "test",
    "--no-daemon",
    "--tests",
    "br.ufpr.hrms.modulo.assistente.AssistenteRotaLiveTest",
    "--rerun-tasks",
  ],
  {
    cwd: resolve(root, "backend"),
    env,
    encoding: "utf8",
    maxBuffer: 4 * 1024 * 1024,
  },
);
// Relatórios JUnit mostram apenas erros sanitizados da aplicação; não repassar stdout/env do Gradle.
if (result.status !== 0) {
  console.error(
    "Teste externo falhou. Consulte o relatório local do AssistenteRotaLiveTest; nenhum payload foi impresso.",
  );
  process.exit(1);
}
console.log(
  "Rota real: saída estruturada, DTO e expressão validados com dados fictícios.",
);
console.log(
  "Fallback não forçado nem comprovado; nenhum recurso Cloudflare foi alterado.",
);

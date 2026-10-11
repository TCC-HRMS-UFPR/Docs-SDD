import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const { build } = createRequire(path.join(root, 'package.json'))('esbuild');
const result = await build({
	entryPoints: [path.join(root, 'src/login/password-error.ts')],
	bundle: true,
	write: false,
	format: 'esm',
});
const { normalizePasswordError } = await import(
	`data:text/javascript;base64,${Buffer.from(result.outputFiles[0].text).toString('base64')}`
);

for (const summary of [
	'Error updating password.',
	'Error updating password',
	'Could not execute the password modify extended operation for DN [uid=test,ou=users,dc=example,dc=test]',
]) {
	const context = {
		pageId: 'login-update-password.ftl',
		message: { type: 'error', summary },
	};
	normalizePasswordError(context, 'Mensagem segura de senha.');
	assert.equal(context.message.summary, 'Mensagem segura de senha.');
}
for (const [pageId, type, summary] of [
	['login-update-password.ftl', 'error', 'Senha deve conter 12 caracteres.'],
	['login-update-password.ftl', 'success', 'Senha alterada.'],
	['login-password.ftl', 'error', 'Credenciais inválidas.'],
]) {
	const context = { pageId, message: { type, summary } };
	normalizePasswordError(context, 'Mensagem segura de senha.');
	assert.equal(context.message.summary, summary);
}
normalizePasswordError({ pageId: 'login-update-password.ftl' }, 'Mensagem segura de senha.');
console.log('Password error messages: 7 checks passed');

/**
 * O runner Vitest executa em Node, no qual o `localStorage` global pode ficar
 * desativado. Os serviços legados usam a API global do navegador; este
 * armazenamento em memória implementa o mesmo contrato sem compartilhar
 * estado entre processos de teste nem depender de flags da versão do Node.
 */
class TestLocalStorage implements Storage {
  private readonly values = new Map<string, string>();

  get length(): number {
    return this.values.size;
  }

  clear(): void {
    this.values.clear();
  }

  getItem(key: string): string | null {
    return this.values.get(String(key)) ?? null;
  }

  key(index: number): string | null {
    return Array.from(this.values.keys())[index] ?? null;
  }

  removeItem(key: string): void {
    this.values.delete(String(key));
  }

  setItem(key: string, value: string): void {
    this.values.set(String(key), String(value));
  }
}

Object.defineProperty(globalThis, 'localStorage', {
  configurable: true,
  value: new TestLocalStorage(),
});

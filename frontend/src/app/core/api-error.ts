import { HttpErrorResponse } from '@angular/common/http';

export function apiErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const problem = error.error as { detail?: string; title?: string } | null;
    return problem?.detail || problem?.title || 'Não foi possível concluir a operação.';
  }
  return 'Ocorreu um erro inesperado.';
}

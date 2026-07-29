import { BASE_URL } from './chatApi';

/**
 * Fetches the list of locally installed Ollama models from the backend,
 * which in turn queries Ollama directly — nothing is hardcoded here.
 */
export async function fetchModels() {
  const response = await fetch(`${BASE_URL}/api/models`);
  if (!response.ok) {
    throw new Error(`Failed to load models: ${response.status}`);
  }
  return response.json();
}

import axios from 'axios';

const api = axios.create({ baseURL: 'http://localhost:8080' });

export async function sendMessage(message) {
  const { data } = await api.post('/api/chat', { message });
  return data.answer;
}

import { BASE_URL } from './chatApi';
import axios from 'axios';

const api = axios.create({ baseURL: BASE_URL });

export async function fetchConversations(search = '') {
  const { data } = await api.get('/api/conversations', {
    params: search ? { search } : undefined,
  });
  return data;
}

export async function fetchConversation(conversationId) {
  const { data } = await api.get(`/api/conversations/${conversationId}`);
  return data;
}

export async function renameConversation(conversationId, title) {
  const { data } = await api.put(`/api/conversations/${conversationId}/rename`, { title });
  return data;
}

export async function deleteConversation(conversationId) {
  const { data } = await api.delete(`/api/conversations/${conversationId}`);
  return data;
}

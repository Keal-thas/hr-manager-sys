import axios from 'axios';

// 普通请求 30 秒; 批量导入, 批量发送这类操作按需求允许的 180 秒放宽, 见 docs/TIMEOUTS.md
export const REQUEST_TIMEOUT = 30000;
export const BATCH_TIMEOUT = 180000;

export function createApi({ handleResponse, handleError }) {
  const api = axios.create({
    baseURL: '/api',
    withCredentials: true,
    timeout: REQUEST_TIMEOUT
  });
  api.interceptors.response.use(handleResponse, handleError);
  return api;
}

import axios from 'axios';
import { message } from 'antd';

// 普通请求 30 秒; 批量导入, 批量发送这类操作按需求允许的 180 秒放宽, 见 docs/TIMEOUTS.md
export const REQUEST_TIMEOUT = 30000;
export const BATCH_TIMEOUT = 180000;

const api = axios.create({
  baseURL: '/api',
  withCredentials: true,
  timeout: REQUEST_TIMEOUT
});

// 文件下载直接交给浏览器, 会话 Cookie 自动带上
export const openDownload = (path) => window.open(`/api${path}`, '_blank');

export function handleResponse(response) {
  if (response.config.responseType === 'blob') {
    return response;
  }
  const body = response.data;
  if (body && body.code === 0) {
    return body.data;
  }
  const text = body?.message || '请求失败';
  message.error(text);
  return Promise.reject(new Error(text));
}

export function handleError(error) {
  if (error.response?.status === 401) {
    window.dispatchEvent(new Event('app:unauthorized'));
  } else if (error.response?.status === 403) {
    message.warning(error.response.data?.message || '无权限');
  } else {
    message.error(error.response?.data?.message || '网络错误');
  }
  return Promise.reject(error);
}

api.interceptors.response.use(handleResponse, handleError);

export default api;

import { message } from 'antd';
import { createApi, REQUEST_TIMEOUT, BATCH_TIMEOUT } from '../shared/api';

export { REQUEST_TIMEOUT, BATCH_TIMEOUT };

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

const api = createApi({ handleResponse, handleError });

export default api;

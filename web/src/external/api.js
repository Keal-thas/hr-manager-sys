import { createApi, REQUEST_TIMEOUT } from '../shared/api';

export { REQUEST_TIMEOUT };

export function showMessage(text) {
  if (typeof document === 'undefined' || !text) return;
  let el = document.querySelector('[data-m-toast]');
  if (!el) {
    el = document.createElement('div');
    el.setAttribute('data-m-toast', '');
    el.className = 'm-toast';
    document.body.appendChild(el);
  }
  el.textContent = text;
  el.style.display = 'block';
  clearTimeout(showMessage.timer);
  showMessage.timer = setTimeout(() => { el.style.display = 'none'; }, 2500);
}

export function handleResponse(response) {
  if (response.config.responseType === 'blob') {
    return response;
  }
  const body = response.data;
  if (body && body.code === 0) {
    return body.data;
  }
  const text = body?.message || '请求失败';
  showMessage(text);
  return Promise.reject(new Error(text));
}

export function handleError(error) {
  if (error.response?.status === 401) {
    window.dispatchEvent(new Event('app:unauthorized'));
  } else {
    showMessage(error.response?.data?.message || '网络错误');
  }
  return Promise.reject(error);
}

const api = createApi({ handleResponse, handleError });

export default api;

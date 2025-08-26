import axios from 'axios';
// 创建 axios 实例
const service = axios.create({
  timeout: 5000
});

// 请求拦截器：发请求前统一处理
service.interceptors.request.use(
  config => {
    // 从 localStorage 取 Token（登录时存的）
    const token = localStorage.getItem('authToken');
    if (token) {
      // 加到请求头
      config.headers.Authorization = token;
    }
    return config;
  },
  error => {
    return Promise.reject(error);
  }
);

export default service;
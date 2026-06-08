import axios from "axios";

// 创建axios实例
const myAxios = axios.create({
    baseURL: import.meta.env.DEV ? "http://localhost:8080" : "http://43.139.244.252:8080",
    timeout: 30000, // 增加超时时间到30秒
    withCredentials: true, // 允许携带cookie
});

// 请求拦截器
myAxios.interceptors.request.use(
    function (config) {
        // 从localStorage中获取token
        const token = localStorage.getItem('token');
        // 如果有token，添加到请求头
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    function (error) {
        return Promise.reject(error);
    }
);

// 响应拦截器
myAxios.interceptors.response.use(
    function (response) {
        const { data } = response;
        // 未登录
        if (data.code === 40100) {
            // 不是获取用户信息接口，且不是登录页面，则跳转到登录页面
            if (
                !response.request.responseURL.includes("user/current") &&
                !window.location.pathname.includes("/user/login")
            ) {
                window.location.href = `/user/login?redirect=${window.location.href}`;
            }
        }
        return response;
    },
    function (error) {
        if (error.code === 'ECONNABORTED' || error.message.includes('timeout')) {
            alert('请求超时，请稍后重试');
        } else if (error.response?.status === 500) {
            alert('服务器开小差了~');
        }
        return Promise.reject(error);
    }
);

// 上传文件并监听进度
export const uploadFile = async (url: string, formData: FormData, onProgress?: (progress: number) => void) => {
    return myAxios.post(url, formData, {
        headers: {
            'Content-Type': 'multipart/form-data',
        },
        onUploadProgress: (progressEvent) => {
            if (progressEvent.total && onProgress) {
                const progress = Math.round((progressEvent.loaded * 100) / progressEvent.total);
                onProgress(progress);
            }
        },
    });
};

export default myAxios;
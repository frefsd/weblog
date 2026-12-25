import axios from '@/axios'

/** 前台最近 20 条观测日志（匿名） */
export function getNowEntries() {
    return axios.post('/now/list')
}

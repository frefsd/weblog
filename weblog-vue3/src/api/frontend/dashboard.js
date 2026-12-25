import axios from '@/axios'

/** 前台脱敏观测台聚合数据（匿名） */
export function getPublicDashboard() {
    return axios.post('/dashboard/public')
}

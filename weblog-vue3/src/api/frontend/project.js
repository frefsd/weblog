import axios from '@/axios'

/** 前台星图项目列表（匿名） */
export function getProjects() {
    return axios.post('/project/list')
}

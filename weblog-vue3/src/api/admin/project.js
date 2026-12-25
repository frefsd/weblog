import axios from '@/axios'

export function getProjectPageList(data) {
    return axios.post('/admin/project/list', data)
}

export function saveProject(data) {
    return axios.post('/admin/project/save', data)
}

export function deleteProject(id) {
    return axios.post('/admin/project/delete', { id })
}

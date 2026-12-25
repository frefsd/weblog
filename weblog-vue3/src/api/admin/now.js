import axios from '@/axios'

export function getNowPageList(data) {
    return axios.post('/admin/now/list', data)
}

export function saveNowEntry(data) {
    return axios.post('/admin/now/save', data)
}

export function deleteNowEntry(id) {
    return axios.post('/admin/now/delete', { id })
}

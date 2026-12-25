import axios from '@/axios'

export function getSeriesPageList(data) {
    return axios.post('/admin/series/list', data)
}

export function saveSeries(data) {
    return axios.post('/admin/series/save', data)
}

export function deleteSeries(id) {
    return axios.post('/admin/series/delete', { id })
}

/** 设置文章所属系列与顺序（seriesId 为 null 时取消归属） */
export function setArticleSeries(data) {
    return axios.post('/admin/article/series', data)
}

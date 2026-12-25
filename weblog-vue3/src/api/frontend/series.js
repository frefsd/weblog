import axios from '@/axios'

/** 前台系列专栏列表（含文章数，匿名） */
export function getSeriesList() {
    return axios.post('/series/list')
}

/** 前台系列详情与有序文章列表（匿名） */
export function getSeriesDetail(id) {
    return axios.post('/series/detail', { id })
}

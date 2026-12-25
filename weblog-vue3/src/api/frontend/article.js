import axios from "@/axios"

export function getArticleDetail(articleId) {
    return axios.post("/article/detail", { articleId })
}

export function searchArticles(keyword, current = 1, size = 10, config) {
    return axios.post("/article/search", {
        keyword,
        current,
        size
    }, config)
}

/** 前台搜索体验元数据（热门词 / 年份 / 分类） */
export function getSearchMeta() {
    return axios.post('/article/search/meta')
}

/** 按关键词 + 可选年份/分类搜索文章 */
export function searchArticlesFiltered({ keyword = '', current = 1, size = 10, year = null, categoryId = null } = {}) {
    return axios.post('/article/search', {
        keyword,
        current,
        size,
        ...(year != null ? { year } : {}),
        ...(categoryId != null ? { categoryId } : {}),
    })
}


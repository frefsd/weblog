import nprogress from "nprogress"
import { getNaiveApi } from './naiveBridge'

function fallbackMessage(message, type = 'success') {
    if (typeof window === 'undefined') return
    const el = document.createElement('div')
    el.textContent = message
    el.setAttribute('role', 'status')
    el.style.cssText = 'position:fixed;top:20px;left:50%;transform:translateX(-50%);z-index:99999;padding:10px 18px;border-radius:8px;box-shadow:0 8px 24px rgba(0,0,0,.18);font-size:14px;background:' +
        (type === 'error' ? '#d03050;color:#fff' : type === 'warning' ? '#f0a020;color:#fff' : '#18a058;color:#fff')
    document.body.appendChild(el)
    setTimeout(() => el.remove(), 3000)
}

export function notification(message, type = 'success', dangerouslyUseHTMLString = false) {
    const api = getNaiveApi().notification
    if (api) {
        api[type === 'error' ? 'error' : 'success']({
            title: type === 'error' ? '错误' : '提示',
            content: message,
            duration: 3000,
        })
    } else {
        fallbackMessage(message, type)
    }
}

export function showModel(content = '提示内容', type = 'warning', title = '') {
    const api = getNaiveApi().dialog
    if (api) {
        return api.warning({
            title: title || '提示',
            content,
            positiveText: '确定',
            negativeText: '取消',
        })
    }
    return Promise.reject(new Error('对话框尚未就绪'))
}

export function showMessage(message = '提示内容', type = 'success', customClass = '') {
    const api = getNaiveApi().message
    if (api) {
        return api[type === 'error' ? 'error' : type === 'warning' ? 'warning' : 'success'](message, { duration: 3000 })
    }
    return fallbackMessage(message, type)
}

export function showPageLoading() {
    nprogress.start()
}

export function hidePageLoading() {
    nprogress.done()
}

/**
 * HTML 转义
 */
const escapeHtml = (str) => str.replace(/[&<>"']/g, char => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
}[char]))

/**
 * 高亮文本中匹配的关键词
 * @param {string} text 原文
 * @param {string} keyword 要高亮的关键词
 * @returns {string} 高亮后的 HTML 字符串（用 <mark> 包裹）
 */
export function highlightKeyword(text, keyword) {
    if (!text) return text
    if (!keyword || !keyword.trim()) return escapeHtml(text)
    const escapedText = escapeHtml(text)
    const escapedKeyword = escapeHtml(keyword.trim()).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
    const regex = new RegExp(`(${escapedKeyword})`, 'gi')
    return escapedText.replace(regex, '<mark class="wb-search-mark">$1</mark>')
}

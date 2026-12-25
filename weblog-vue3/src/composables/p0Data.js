/**
 * P0 内容模块统一加载状态：空态 / 失败态 / 重试。
 * 只接受 Result<T> 约定（response.success === true），避免把错误对象当数据渲染。
 */
import { reactive } from 'vue'

export function useP0Resource(fetcher, transform = (data) => data ?? []) {
    const resource = reactive({ state: 'loading', items: [] })
    let token = 0

    async function load() {
        const current = ++token
        resource.state = 'loading'
        try {
            const response = await fetcher()
            if (current !== token) return false
            if (!response?.success) {
                resource.items = []
                resource.state = 'failed'
                return false
            }
            resource.items = transform(response.data)
            resource.state = 'ready'
            return true
        } catch {
            if (current !== token) return false
            resource.items = []
            resource.state = 'failed'
            return false
        }
    }

    function cancel() {
        token += 1
    }

    return Object.assign(resource, { load, cancel })
}

export const PROJECT_STATUS = {
    developing: '研发中',
    maintained: '持续维护',
    completed: '已完成',
    archived: '已归档',
}

export function projectStatusLabel(status) {
    return PROJECT_STATUS[status] || status || '研发中'
}

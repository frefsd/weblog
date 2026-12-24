import { shallowRef } from 'vue'

/** 在 n-message-provider / n-dialog-provider / n-notification-provider 内注册后供 axios 等模块调用 */
export const naiveApi = shallowRef({
    message: null,
    dialog: null,
    notification: null,
})

export function registerNaiveApi({ message, dialog, notification }) {
    naiveApi.value = { message, dialog, notification }
}

export function getNaiveApi() {
    return naiveApi.value
}

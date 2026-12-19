import type { App, DirectiveBinding } from 'vue'
import { hasPermission } from './index'

function checkPermission(el: HTMLElement, binding: DirectiveBinding<string | string[]>) {
  const { value } = binding
  if (!hasPermission(value)) {
    el.style.display = 'none'
    el.dataset.permissionHidden = 'true'
  } else if (el.dataset.permissionHidden === 'true') {
    el.style.display = ''
    delete el.dataset.permissionHidden
  }
}

export const vPermission = {
  mounted: checkPermission,
  updated: checkPermission,
}

export function setupPermissionDirective(app: App): void {
  app.directive('permission', vPermission)
}

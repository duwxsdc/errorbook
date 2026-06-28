/**
 * 爸爸提示 —— 替换所有 Vant showToast / showConfirmDialog 的全局通知工具
 * 支持字体大小（小/中/大）+ 长文本滚动
 */
import { useConfigStore } from '../stores/config'

let tipContainer = null

function getFontSize(size) {
  const s = size || '中'
  if (s === '小') return 'text-[11px]'
  if (s === '大') return 'text-[15px]'
  return 'text-[13px]' // 中
}

export function dadTip(message, options = {}) {
  const { duration = 2500, type = 'info' } = options
  const config = useConfigStore()
  const fontSize = getFontSize(config.dadTipFontSize)

  // 移除已有容器
  if (tipContainer) {
    tipContainer.remove()
    tipContainer = null
  }

  tipContainer = document.createElement('div')
  tipContainer.className = 'fixed top-16 left-4 right-4 z-[9999] flex justify-center pointer-events-none'

  const iconMap = {
    success: '✅',
    error: '❌',
    warning: '⚠️',
    info: '💡',
  }
  const icon = iconMap[type] || iconMap.info

  tipContainer.innerHTML = `
    <div class="bg-white/95 backdrop-blur-md rounded-[20px] shadow-2xl border border-slate-100 w-full max-w-sm overflow-hidden pointer-events-auto animate-[slideDown_0.3s_ease-out]">
      <div class="flex items-center gap-2 px-4 py-2 bg-blue-50/80 border-b border-slate-100">
        <span class="text-sm">${icon}</span>
        <span class="text-[12px] font-black text-blue-700 tracking-wider">爸爸提示</span>
      </div>
      <div class="px-4 py-3 max-h-32 overflow-y-auto">
        <p class="${fontSize} font-bold text-slate-700 leading-relaxed break-words">${message}</p>
      </div>
    </div>
  `

  document.body.appendChild(tipContainer)

  // 添加动画 keyframes
  if (!document.getElementById('dad-tip-style')) {
    const style = document.createElement('style')
    style.id = 'dad-tip-style'
    style.textContent = `
      @keyframes slideDown {
        from { opacity: 0; transform: translateY(-20px); }
        to { opacity: 1; transform: translateY(0); }
      }
      @keyframes fadeOut {
        from { opacity: 1; transform: translateY(0); }
        to { opacity: 0; transform: translateY(-20px); }
      }
    `
    document.head.appendChild(style)
  }

  setTimeout(() => {
    if (tipContainer) {
      tipContainer.style.animation = 'fadeOut 0.3s ease-in forwards'
      setTimeout(() => {
        tipContainer?.remove()
        tipContainer = null
      }, 300)
    }
  }, duration)
}

/**
 * 爸爸确认对话框 —— 替换 showConfirmDialog
 */
export function dadConfirm(message, options = {}) {
  const { title = '爸爸确认', confirmText = '确定', cancelText = '取消' } = options
  const config = useConfigStore()
  const fontSize = getFontSize(config.dadTipFontSize)

  return new Promise((resolve, reject) => {
    const overlay = document.createElement('div')
    overlay.className = 'fixed inset-0 z-[9999] flex items-center justify-center bg-black/40 backdrop-blur-sm'
    overlay.innerHTML = `
      <div class="bg-white rounded-[28px] w-[85%] max-w-sm overflow-hidden shadow-3xl animate-[slideDown_0.3s_ease-out]">
        <div class="px-6 pt-6 pb-3">
          <h4 class="text-[14px] font-black text-slate-800 tracking-wide">${title}</h4>
        </div>
        <div class="px-6 pb-5 max-h-40 overflow-y-auto">
          <p class="${fontSize} font-medium text-slate-600 leading-relaxed break-words">${message}</p>
        </div>
        <div class="flex border-t border-slate-100">
          <button class="flex-1 py-4 text-[13px] font-bold text-slate-400 active:bg-slate-50 transition-colors" id="dad-confirm-cancel">${cancelText}</button>
          <div class="w-px bg-slate-100"></div>
          <button class="flex-1 py-4 text-[13px] font-black text-blue-600 active:bg-blue-50 transition-colors" id="dad-confirm-ok">${confirmText}</button>
        </div>
      </div>
    `

    // 添加动画
    if (!document.getElementById('dad-tip-style')) {
      const style = document.createElement('style')
      style.id = 'dad-tip-style'
      style.textContent = `
        @keyframes slideDown {
          from { opacity: 0; transform: translateY(-20px); }
          to { opacity: 1; transform: translateY(0); }
        }
      `
      document.head.appendChild(style)
    }

    document.body.appendChild(overlay)

    overlay.querySelector('#dad-confirm-cancel').onclick = () => {
      overlay.remove()
      reject(new Error('cancel'))
    }
    overlay.querySelector('#dad-confirm-ok').onclick = () => {
      overlay.remove()
      resolve()
    }
    // 点击遮罩关闭
    overlay.onclick = (e) => {
      if (e.target === overlay) {
        overlay.remove()
        reject(new Error('cancel'))
      }
    }
  })
}

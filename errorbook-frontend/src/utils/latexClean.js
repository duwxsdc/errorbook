/**
 * LaTeX 标记清洗工具
 * <p>OCR 返回的文本可能包含 \textbf{} \section{} \item ```latex 等冗余标记，
 * 本工具统一剥离这些标记，使页面展示干净题干。</p>
 */

/**
 * 清洗 OCR 文本中的 LaTeX 冗余标记
 * @param {string} raw 原始文本
 * @returns {string} 清洗后文本
 */
export function cleanLatex(raw) {
  if (!raw) return ''
  return String(raw)
    // 移除 ```latex 和 ``` 代码块标记
    .replace(/```latex\s*/g, '')
    .replace(/```\s*/g, '')
    // \textbf{内容} \text{内容} \mathbf{内容} → 内容
    .replace(/\\textbf\{([^}]*)\}/g, '$1')
    .replace(/\\text\{([^}]*)\}/g, '$1')
    .replace(/\\mathbf\{([^}]*)\}/g, '$1')
    // 通用 \command{内容} → 内容（处理 \section{} \begin{array}{l} 等）
    .replace(/\\[a-zA-Z]+\{([^}]*)\}/g, '$1')
    // 移除残留的 \command（如 \item \quad \, 等）
    .replace(/\\[a-zA-Z]+/g, ' ')
    // 移除 \\ 换行符
    .replace(/\\\\/g, ' ')
    // 移除 $ 和 $$ 数学定界符
    .replace(/\$\$/g, '')
    .replace(/\$/g, '')
    // 移除裸花括号 {内容}（如 _{i=1}^{n} 中的 {i=1} {n}）
    .replace(/\{([^}]*)\}/g, '$1')
    // 合并多余空格
    .replace(/\s+/g, ' ')
    .trim()
}

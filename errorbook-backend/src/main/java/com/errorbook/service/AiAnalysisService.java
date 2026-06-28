package com.errorbook.service;

/**
 * AI 分析编排服务接口
 * <p>核心编排：StructuredTaskScope 并行执行 OCR + 知识点字典加载 → 阿里云百炼解析 →
 * 校验知识点合法性 → 阿里云百炼解析失败时兜底处理 → 入库分析结果 + 创建复习任务。</p>
 * <p>二期新增：withThoughtProcess 入参控制是否返回推理思考文本，默认值由 yml 配置。</p>
 * <p>三期新增：preAnalyze + saveAnalysis 分离流程，支持解析失败过滤机制。</p>
 */
public interface AiAnalysisService {

    /**
     * 对指定错题执行完整 AI 分析流程（默认不返回思考过程）
     *
     * @param questionId 错题ID
     */
    void analyzeQuestion(Long questionId);

    /**
     * 对指定错题执行完整 AI 分析流程（二期新增，可控制是否返回思考过程）
     *
     * @param questionId        错题ID
     * @param withThoughtProcess 是否要求 AI 返回推理思考文本 thought_process 字段
     */
    void analyzeQuestion(Long questionId, boolean withThoughtProcess);

    /**
     * 对指定错题执行完整 AI 分析流程（二期新增，可指定 OCR 用的 fileKey 与思考过程开关）
     * <p>用于裁剪场景：原始图片存于 question.fileKey（展示用），裁剪后图片以 ocrFileKey 传入做 OCR。</p>
     *
     * @param questionId        错题ID
     * @param withThoughtProcess 是否要求 AI 返回推理思考文本
     * @param ocrFileKey        OCR 使用的 fileKey（null 时回退到 question.fileKey）
     */
    void analyzeQuestion(Long questionId, boolean withThoughtProcess, String ocrFileKey);

    /**
     * 预分析（三期新增，解析失败过滤机制）
     * <p>仅执行 OCR + AI 解析，不创建错题记录和复习任务，返回分析结果供调用方判断是否继续。</p>
     * <p>解析失败时抛出异常，调用方应捕获并拒绝创建错题。</p>
     *
     * @param fileKey           原始图片 fileKey
     * @param withThoughtProcess 是否要求 AI 返回推理思考文本
     * @param ocrFileKey        OCR 使用的 fileKey（裁剪后图片，null 时使用 fileKey）
     * @return AnalysisResult 分析结果（包含 title、ocrText、knowledge 等）
     */
    AnalysisResult preAnalyze(String fileKey, boolean withThoughtProcess, String ocrFileKey);

    /**
     * 保存分析结果（三期新增，解析失败过滤机制）
     * <p>将 preAnalyze 返回的分析结果入库，并创建复习任务。</p>
     *
     * @param questionId       错题ID
     * @param analysisResult   preAnalyze 返回的分析结果
     */
    void saveAnalysis(Long questionId, AnalysisResult analysisResult);

    /**
     * 仅执行 OCR 识别（四期新增，OCR确认环节）
     * <p>用于用户需要在 AI 分析前确认/编辑 OCR 识别结果的场景。</p>
     *
     * @param fileKey   图片 fileKey
     * @param ocrFileKey OCR 使用的 fileKey（裁剪后图片，null 时使用 fileKey）
     * @return OCR 识别的文本
     */
    String ocrOnly(String fileKey, String ocrFileKey);

    /**
     * 预分析（四期新增，使用用户编辑的 OCR 文本）
     * <p>跳过 OCR 识别，直接使用用户提供的文本进行 AI 解析。</p>
     *
     * @param fileKey           原始图片 fileKey
     * @param withThoughtProcess 是否要求 AI 返回推理思考文本
     * @param userOcrText       用户编辑的 OCR 文本
     * @return AnalysisResult 分析结果
     */
    AnalysisResult preAnalyzeWithOcrText(String fileKey, boolean withThoughtProcess, String userOcrText);

    /**
     * AI 分析结果内部数据结构（增强版：支持知识点概念、错误分析、举一反三、练习题推荐）
     */
    record AnalysisResult(
            String title,
            String ocrText,
            String knowledge,
            String knowledgeConcept,
            String errorType,
            String errorRootCause,
            String errorAnalysis,
            String correctAnswer,
            String solveSteps,
            String tip,
            String summary,
            String similarQuestions,
            String thoughtProcess,
            String modelUsed,
            String modelDisplayName
    ) {
    }
}

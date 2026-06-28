import React, { useState } from 'react';
import { useNavigate } from 'react-router';
import { Sparkles, AlertCircle, Printer, Bookmark, Share2, MoreHorizontal, MessageCircleCode } from 'lucide-react';
import { motion, AnimatePresence } from 'motion/react';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { GlobalBack, SubjectTag, ProficiencyIndicator, ErrorTypeTag } from '../components/CommonComponents';

export const Detail = () => {
  const navigate = useNavigate();
  const [showThought, setShowThought] = useState(false);
  const [isArchived, setIsArchived] = useState(true); // 模拟已归档状态以测试删除置灰

  const pi = ProficiencyIndicator({ level: "反复错题" });

  return (
    <div className="min-h-screen bg-white pb-32">
      <GlobalBack title="错题解析报告" motto="宝剑锋从磨砺出，梅花香自苦寒来。" />

      <div className="max-w-xl mx-auto px-6 py-8 space-y-10">
        {/* 顶部差异化信息区 */}
        <div className="relative p-6 bg-slate-50 rounded-[32px] border border-slate-100 overflow-hidden">
          {pi.bar}
          <div className="space-y-4">
            <div className="flex flex-wrap gap-2 items-center">
              <SubjectTag subject="数学" />
              <div className="h-3 w-px bg-slate-200 mx-1"></div>
              {pi.tag}
              <div className="h-3 w-px bg-slate-200 mx-1"></div>
              <ErrorTypeTag type="审题失误" />
            </div>
            <h2 className="text-xl font-black text-slate-900 tracking-tight leading-tight">长方形与正方形的周长综合应用题</h2>
            <div className="flex justify-between items-center pt-2 border-t border-slate-100">
               <span className="text-[10px] font-bold text-slate-400">ID: #0824</span>
               <span className="text-[10px] font-bold text-slate-400">录入时间: 2024.06.27 14:30:05</span>
            </div>
          </div>
        </div>

        {/* 归档限制提示 */}
        {isArchived && (
          <div className="bg-amber-50 rounded-2xl p-4 flex items-center gap-3 border border-amber-100">
             <AlertCircle size={18} className="text-amber-500 shrink-0" />
             <p className="text-[11px] font-bold text-amber-800">该错题已归档入库，不可直接执行删除操作。如需删除请先取消归档。</p>
          </div>
        )}

        {/* 原始记录区 */}
        <section className="space-y-4">
          <h3 className="text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none px-1">原图记录</h3>
          <div className="group relative rounded-[32px] overflow-hidden border border-slate-100 shadow-sm bg-slate-50">
            <ImageWithFallback 
              src="https://images.unsplash.com/photo-1503676260728-1c00da094a0b?auto=format&fit=crop&q=80&w=600" 
              className="w-full h-64 object-cover opacity-90 transition-transform duration-700 group-hover:scale-105" 
              alt="题目原图"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-slate-900/60 to-transparent"></div>
            <div className="absolute bottom-6 left-6 right-6 text-white">
              <p className="text-[10px] font-black uppercase tracking-widest opacity-80 mb-1">OCR 识别文本 (已清理 LaTeX)</p>
              <p className="text-sm font-bold leading-relaxed tracking-tight">
                已知长方形的长是12厘米，宽比长短4厘米，计算该长方形周长。
              </p>
            </div>
          </div>
        </section>

        {/* AI 解析区 */}
        <section className="space-y-6">
          <div className="flex items-center justify-between px-1">
            <div className="flex items-center gap-3">
              <div className="w-8 h-8 rounded-xl bg-blue-600 text-white flex items-center justify-center shadow-lg shadow-blue-200">
                <Sparkles size={16} />
              </div>
              <h3 className="text-[11px] font-black text-slate-400 uppercase tracking-widest">智能诊断报告</h3>
            </div>
            <div className="flex items-center gap-2">
              <span className="text-[10px] font-bold text-slate-400 uppercase">显示思考过程</span>
              <button 
                onClick={() => setShowThought(!showThought)}
                className={`w-10 h-6 rounded-full transition-colors relative ${showThought ? 'bg-blue-600' : 'bg-slate-200'}`}
              >
                <div className={`absolute top-1 w-4 h-4 rounded-full bg-white transition-transform ${showThought ? 'left-5' : 'left-1'}`}></div>
              </button>
            </div>
          </div>

          <div className="space-y-8 pl-1">
             <AnimatePresence>
              {showThought && (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  exit={{ opacity: 0, height: 0 }}
                  className="overflow-hidden"
                >
                  <div className="p-6 bg-slate-900 rounded-[24px] text-white/80 text-[11px] font-medium leading-relaxed border border-white/10">
                    <div className="flex items-center gap-2 mb-3 border-b border-white/5 pb-2">
                       <MessageCircleCode size={12} className="text-blue-400" />
                       <p className="text-white/40 font-black uppercase tracking-widest">内部逻辑分析</p>
                    </div>
                    <p>1. 识别核心变量：L=12cm, W=L-4cm。</p>
                    <p>2. 定位知识模块：长方形周长公式闭环。</p>
                    <p>3. 检测异常点：确认单位厘米的一致性，防止数值 4 直接作为宽度参与计算。</p>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>

            <div className="relative pl-8 space-y-8 before:absolute before:left-3 before:top-2 before:bottom-2 before:w-px before:bg-slate-100">
              <div className="relative">
                <div className="absolute -left-[25px] top-1 w-2.5 h-2.5 rounded-full bg-slate-900 border-4 border-white"></div>
                <p className="text-[10px] font-black text-slate-400 uppercase tracking-widest mb-2">步骤 一</p>
                <p className="text-sm font-bold text-slate-700 tracking-tight italic">宽 = 12 - 4 = 8 (厘米)</p>
              </div>
              <div className="relative">
                <div className="absolute -left-[25px] top-1 w-2.5 h-2.5 rounded-full bg-blue-600 border-4 border-white shadow-lg shadow-blue-200"></div>
                <p className="text-[10px] font-black text-blue-600 uppercase tracking-widest mb-2">最终结论</p>
                <p className="text-lg font-black text-slate-900 tracking-tighter">(12 + 8) × 2 = 40 (厘米)</p>
              </div>
            </div>
          </div>
          
          <div className="pt-4 text-center">
             <p className="text-[9px] font-bold text-slate-300 uppercase tracking-widest">
               由 京东 DeepSeek-V3.2 提供智能算力
             </p>
          </div>
        </section>
      </div>

      {/* 控制中心 - 增加删除置灰提示 */}
      <footer className="fixed bottom-0 left-0 right-0 max-w-xl mx-auto p-6 flex justify-center z-40">
        <div className="bg-white/80 backdrop-blur-xl border border-slate-200/50 p-2 rounded-[28px] shadow-2xl flex items-center gap-2 w-full">
          <div className="flex-1 flex gap-2 px-2 items-center justify-around">
            <button className="flex flex-col items-center gap-1 text-slate-400">
               <Bookmark size={20} />
               <span className="text-[8px] font-black uppercase tracking-widest">收藏</span>
            </button>
            <button className="flex flex-col items-center gap-1 text-slate-400">
               <Share2 size={20} />
               <span className="text-[8px] font-black uppercase tracking-widest">分享</span>
            </button>
            {/* 迭代：归档删除限制 */}
            <button 
              disabled={isArchived}
              className={`flex flex-col items-center gap-1 transition-all ${isArchived ? 'opacity-20 cursor-not-allowed' : 'text-rose-500'}`}
            >
               <AlertCircle size={20} />
               <span className="text-[8px] font-black uppercase tracking-widest">删除</span>
            </button>
          </div>
          <div className="w-px h-10 bg-slate-100 mx-1"></div>
          <button className="w-14 h-14 rounded-[22px] bg-blue-600 text-white flex items-center justify-center shadow-lg shadow-blue-200 hover:scale-110 active:scale-95 transition-all">
            <Printer size={20} strokeWidth={2.5} />
          </button>
        </div>
      </footer>
    </div>
  );
};

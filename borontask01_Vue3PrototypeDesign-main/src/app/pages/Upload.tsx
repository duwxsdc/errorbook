import React, { useState } from 'react';
import { useNavigate } from 'react-router';
import { Camera, Image as ImageIcon, Check, Loader2, Scissors, RotateCcw } from 'lucide-react';
import { motion, AnimatePresence } from 'motion/react';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { GlobalBack } from '../components/CommonComponents';

export const Upload = () => {
  const navigate = useNavigate();
  const [subject, setSubject] = useState('数学');
  const [scenario, setScenario] = useState('日常作业');
  const [isUploading, setIsUploading] = useState(false);
  const [preview, setPreview] = useState<string | null>(null);
  const [showCrop, setShowCrop] = useState(false);

  const subjects = ['语文', '数学', '英语', '科学'];
  const scenarios = ['日常作业', '单元试卷', '随堂练习'];

  /**
   * 迭代备注：后端命名规则
   * 文件名格式：yyyyMMddHHmmss_随机UUID
   * 示例：20240628143005_a1b2c3d4e5f6.jpg
   */

  const handleUpload = () => {
    setIsUploading(true);
    setTimeout(() => {
      setIsUploading(false);
      navigate('/detail/1');
    }, 2000);
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      const reader = new FileReader();
      reader.onload = (e) => {
        setPreview(e.target?.result as string);
        setShowCrop(true); // 上传后自动进入裁剪流程
      };
      reader.readAsDataURL(file);
    }
  };

  return (
    <div className="min-h-screen bg-white pb-24">
      <div className="px-5">
        <GlobalBack title="上传错题" />
      </div>

      <div className="px-6 space-y-8 mt-2">
        <div className="space-y-1">
          <h2 className="text-xl font-black text-slate-900 tracking-tight">记录新的错题</h2>
          <p className="text-slate-400 text-xs font-medium uppercase tracking-wider">拍照或选择相册中的题目图片</p>
        </div>

        {/* 预览区域：已清除 LaTeX 干扰标记 */}
        <div className="relative aspect-video rounded-[32px] bg-slate-50 border-2 border-dashed border-slate-100 flex flex-col items-center justify-center gap-4 overflow-hidden group">
          {preview ? (
            <ImageWithFallback src={preview} alt="预览图片" className="w-full h-full object-contain" />
          ) : (
            <>
              <div className="flex gap-6">
                <label className="flex flex-col items-center gap-2 cursor-pointer active:scale-95 transition-transform">
                  <div className="w-16 h-16 rounded-[24px] bg-slate-900 text-white flex items-center justify-center shadow-lg shadow-slate-200">
                    <Camera size={28} />
                  </div>
                  <span className="text-[10px] font-black text-slate-400 uppercase tracking-widest">拍照录入</span>
                  <input type="file" accept="image/*" capture="environment" className="hidden" onChange={handleFileChange} />
                </label>
                <label className="flex flex-col items-center gap-2 cursor-pointer active:scale-95 transition-transform">
                  <div className="w-16 h-16 rounded-[24px] bg-white border border-slate-100 text-slate-600 flex items-center justify-center shadow-sm">
                    <ImageIcon size={28} />
                  </div>
                  <span className="text-[10px] font-black text-slate-400 uppercase tracking-widest">相册选择</span>
                  <input type="file" accept="image/*" className="hidden" onChange={handleFileChange} />
                </label>
              </div>
            </>
          )}
          {preview && (
             <div className="absolute top-4 right-4 flex gap-2">
                <button 
                  onClick={() => setShowCrop(true)}
                  className="bg-white/80 backdrop-blur-md text-slate-900 p-3 rounded-2xl shadow-sm border border-slate-100 active:scale-90 transition-all"
                >
                  <Scissors size={18} />
                </button>
                <button 
                  onClick={() => setPreview(null)}
                  className="bg-white/80 backdrop-blur-md text-rose-500 p-3 rounded-2xl shadow-sm border border-slate-100 active:scale-90 transition-all"
                >
                  <RotateCcw size={18} />
                </button>
             </div>
          )}
        </div>

        {/* 表单选择 */}
        <div className="space-y-8">
          <div className="space-y-4">
            <h3 className="text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none px-1">选择对应学科</h3>
            <div className="flex flex-wrap gap-3">
              {subjects.map(s => (
                <button
                  key={s}
                  onClick={() => setSubject(s)}
                  className={`px-6 py-3 rounded-2xl text-xs font-black transition-all border ${
                    subject === s ? 'bg-slate-900 text-white border-slate-900 shadow-lg shadow-slate-200' : 'bg-white text-slate-400 border-slate-100'
                  }`}
                >
                  {s}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-4">
            <h3 className="text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none px-1">出现场景</h3>
            <div className="flex flex-wrap gap-3">
              {scenarios.map(s => (
                <button
                  key={s}
                  onClick={() => setScenario(s)}
                  className={`px-6 py-3 rounded-2xl text-xs font-black transition-all border ${
                    scenario === s ? 'bg-slate-900 text-white border-slate-900 shadow-lg shadow-slate-200' : 'bg-white text-slate-400 border-slate-100'
                  }`}
                >
                  {s}
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>

      {/* 底部提交按钮 */}
      <div className="fixed bottom-0 left-0 right-0 p-6 bg-white/80 backdrop-blur-xl border-t border-slate-50 z-20">
        <button
          onClick={handleUpload}
          disabled={isUploading || !preview}
          className={`w-full py-5 rounded-[24px] font-black text-sm tracking-widest uppercase transition-all shadow-xl flex items-center justify-center gap-3 ${
            preview ? 'bg-blue-600 text-white shadow-blue-200 active:scale-95' : 'bg-slate-100 text-slate-300 shadow-none'
          }`}
        >
          {isUploading ? <Loader2 className="animate-spin" /> : <Check size={20} strokeWidth={3} />}
          开始智能解析
        </button>
      </div>

      {/* 迭代新增：裁剪弹窗 */}
      <AnimatePresence>
        {showCrop && (
          <motion.div 
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-slate-900/90 z-[100] flex flex-col p-6"
          >
            <div className="flex-1 flex flex-col items-center justify-center">
              <div className="relative w-full aspect-square border-2 border-white/20 rounded-[32px] overflow-hidden">
                {/* 浅色辅助网格 */}
                <div className="absolute inset-0 grid grid-cols-3 grid-rows-3 pointer-events-none">
                   {[...Array(9)].map((_, i) => (
                     <div key={i} className="border border-white/10"></div>
                   ))}
                </div>
                {/* 裁剪框高亮区域 (示例居中) */}
                <div className="absolute inset-8 border-2 border-blue-500 rounded-2xl shadow-[0_0_0_1000px_rgba(15,23,42,0.6)]">
                   <div className="absolute -top-1 -left-1 w-4 h-4 border-t-4 border-l-4 border-blue-500"></div>
                   <div className="absolute -top-1 -right-1 w-4 h-4 border-t-4 border-r-4 border-blue-500"></div>
                   <div className="absolute -bottom-1 -left-1 w-4 h-4 border-b-4 border-l-4 border-blue-500"></div>
                   <div className="absolute -bottom-1 -right-1 w-4 h-4 border-b-4 border-r-4 border-blue-500"></div>
                </div>
                <ImageWithFallback src={preview!} alt="裁剪预览" className="w-full h-full object-cover opacity-50" />
              </div>
              <p className="text-white/60 text-[10px] font-bold uppercase tracking-[0.2em] mt-8">
                拖动边角调整区域，仅识别裁剪框内内容
              </p>
            </div>
            
            <div className="flex gap-4 mt-auto">
              <button 
                onClick={() => setShowCrop(false)}
                className="flex-1 py-5 bg-white/10 text-white rounded-[24px] font-black uppercase tracking-widest text-[11px] border border-white/10"
              >
                重置裁剪
              </button>
              <button 
                onClick={() => setShowCrop(false)}
                className="flex-1 py-5 bg-blue-600 text-white rounded-[24px] font-black uppercase tracking-widest text-[11px] shadow-lg shadow-blue-500/20"
              >
                确认裁剪
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* 解析中状态弹窗 */}
      <AnimatePresence>
        {isUploading && (
          <motion.div 
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-slate-900/60 z-[110] flex items-center justify-center p-10 backdrop-blur-md"
          >
            <div className="bg-white rounded-[40px] p-10 w-full max-w-xs text-center space-y-6 shadow-2xl">
              <div className="relative w-20 h-20 mx-auto">
                <Loader2 className="w-full h-full text-blue-600 animate-spin" strokeWidth={1} />
                <div className="absolute inset-0 flex items-center justify-center text-slate-900 font-black text-xs">
                  AI
                </div>
              </div>
              <div>
                <h4 className="font-black text-xl tracking-tighter italic">深度解析中</h4>
                <p className="text-slate-400 text-[10px] font-bold uppercase tracking-widest mt-2">正在识别题目、拆解知识点...</p>
              </div>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};

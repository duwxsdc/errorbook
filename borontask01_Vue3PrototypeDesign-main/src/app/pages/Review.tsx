import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router';
import { Brain, Eye, CheckCircle2, ArrowRight, Quote, Sparkles, XCircle, MousePointer2 } from 'lucide-react';
import { motion, AnimatePresence } from 'motion/react';
import { GlobalBack } from '../components/CommonComponents';

export const Review = () => {
  const navigate = useNavigate();
  const [currentIndex, setCurrentIndex] = useState(0);
  const [showAnswer, setShowAnswer] = useState(false);
  const [showTutorial, setShowTutorial] = useState(false);
  
  const tasks = [
    { 
      id: 1, 
      subject: '数学', 
      topic: '分数加法',
      content: '1/4 + 1/4 = ?',
      hint: '同分母分数相加，分母不变，分子相加。最后检查是否可以约分。',
      answer: '2/4 = 1/2。计算结果必须约分为最简分数。'
    },
    { 
      id: 2, 
      subject: '语文', 
      topic: '古诗默写',
      content: '“春眠不觉晓，处处闻啼鸟。____，花落知多少。”',
      hint: '注意描写风雨声的那一句。',
      answer: '夜来风雨声。注意“眠”字的结构。'
    },
  ];

  const currentTask = tasks[currentIndex];
  const isFinished = currentIndex >= tasks.length;
  const progress = ((currentIndex) / tasks.length) * 100;

  // 模拟首次进入显示指引
  useEffect(() => {
    const hasSeenTutorial = localStorage.getItem('review_tutorial');
    if (!hasSeenTutorial) {
      setShowTutorial(true);
    }
  }, []);

  const closeTutorial = () => {
    setShowTutorial(false);
    localStorage.setItem('review_tutorial', 'true');
  };

  return (
    <div className="min-h-screen bg-slate-950 text-white selection:bg-blue-500/30 overflow-x-hidden">
      <div className="px-5">
        <GlobalBack title="深度复习训练" />
      </div>

      {/* 迭代新增：顶部进度条 */}
      <div className="px-8 mt-2">
         <div className="h-1.5 w-full bg-white/5 rounded-full overflow-hidden">
            <motion.div 
              initial={{ width: 0 }}
              animate={{ width: `${progress}%` }}
              className="h-full bg-blue-500 shadow-[0_0_12px_rgba(59,130,246,0.5)]"
            />
         </div>
         <p className="text-[9px] font-black text-white/30 uppercase tracking-[0.2em] mt-3 flex justify-between">
           <span>当前进度</span>
           <span>{Math.round(progress)}%</span>
         </p>
      </div>

      <div className="max-w-md mx-auto px-8 pb-32">
        <AnimatePresence mode="wait">
          {!isFinished ? (
            <motion.div
              key={currentTask.id}
              initial={{ opacity: 0, x: 20 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: -20 }}
              className="space-y-12 py-10"
            >
              {/* 题目展示 */}
              <div className="space-y-6">
                <div className="flex items-center gap-3">
                  <span className="text-[10px] font-black px-2 py-0.5 border border-white/20 rounded uppercase tracking-widest text-white/60">
                    {currentTask.subject} · {currentTask.topic}
                  </span>
                  <div className="h-px flex-1 bg-white/10"></div>
                </div>
                <div className="relative">
                  <Quote size={40} className="absolute -left-6 -top-6 text-white/5" />
                  <h2 className="text-3xl font-black tracking-tight leading-tight">
                    {currentTask.content}
                  </h2>
                </div>
              </div>

              {/* 答案与解析区 */}
              <div className="space-y-8 min-h-[220px]">
                <AnimatePresence>
                  {showAnswer ? (
                    <motion.div
                      initial={{ opacity: 0, scale: 0.95 }}
                      animate={{ opacity: 1, scale: 1 }}
                      className="p-8 rounded-[40px] bg-blue-600 shadow-2xl shadow-blue-500/20 relative overflow-hidden"
                    >
                      <Sparkles className="absolute -right-8 -bottom-8 text-white/10 w-48 h-48" />
                      <div className="relative z-10 space-y-4">
                        <p className="text-[10px] font-black uppercase tracking-[0.2em] opacity-60 italic underline decoration-white/20">智能解析报告</p>
                        <p className="text-xl font-bold leading-relaxed tracking-tight">
                          “{currentTask.answer}”
                        </p>
                      </div>
                    </motion.div>
                  ) : (
                    <motion.div
                      initial={{ opacity: 0 }}
                      animate={{ opacity: 1 }}
                      className="p-8 rounded-[40px] border border-white/10 bg-white/5 backdrop-blur-sm"
                    >
                      <p className="text-[10px] font-black uppercase tracking-[0.2em] text-white/40 mb-3">复习指引提示</p>
                      <p className="text-sm font-bold text-white/70 leading-relaxed italic">
                        {currentTask.hint}
                      </p>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>

              {/* 迭代：浮动控制栏 */}
              <div className="fixed bottom-12 left-8 right-8 max-w-md mx-auto z-50">
                <AnimatePresence mode="wait">
                  {!showAnswer ? (
                    <motion.button
                      key="reveal"
                      initial={{ opacity: 0, y: 20 }}
                      animate={{ opacity: 1, y: 0 }}
                      exit={{ opacity: 0, scale: 0.95 }}
                      onClick={() => setShowAnswer(true)}
                      className="w-full py-5 bg-white text-slate-950 rounded-full font-black uppercase tracking-widest text-[13px] shadow-2xl flex items-center justify-center gap-3 active:scale-95 transition-all"
                    >
                      <Eye size={18} strokeWidth={2.5} /> 查看解析详情
                    </motion.button>
                  ) : (
                    <motion.div
                      key="actions"
                      initial={{ opacity: 0, y: 20 }}
                      animate={{ opacity: 1, y: 0 }}
                      className="flex gap-4"
                    >
                      <button
                        onClick={() => {
                          setShowAnswer(false);
                          setCurrentIndex(currentIndex + 1);
                        }}
                        className="flex-1 py-5 bg-rose-500/20 text-rose-500 border border-rose-500/30 rounded-full font-black uppercase tracking-widest text-[11px] transition-all flex items-center justify-center gap-2"
                      >
                        <XCircle size={16} /> 仍不懂
                      </button>
                      <button
                        onClick={() => {
                          setShowAnswer(false);
                          setCurrentIndex(currentIndex + 1);
                        }}
                        className="flex-1 py-5 bg-blue-600 text-white rounded-full font-black uppercase tracking-widest text-[11px] shadow-xl shadow-blue-500/20 flex items-center justify-center gap-2 active:scale-95 transition-all"
                      >
                        已弄懂 <CheckCircle2 size={16} strokeWidth={3} />
                      </button>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>
            </motion.div>
          ) : (
            <motion.div
              initial={{ opacity: 0, scale: 0.9 }}
              animate={{ opacity: 1, scale: 1 }}
              className="py-24 text-center space-y-12"
            >
              <div className="relative inline-block">
                <div className="w-32 h-32 rounded-full border border-blue-500/30 flex items-center justify-center animate-pulse">
                  <CheckCircle2 size={64} className="text-blue-500" strokeWidth={1} />
                </div>
              </div>
              <div className="space-y-4 px-6">
                <h3 className="text-4xl font-black tracking-tighter italic leading-tight">今日训练已闭环</h3>
                <p className="text-white/40 font-bold text-[10px] tracking-[0.2em] uppercase">核心知识点强化进度 + 12%</p>
              </div>
              <button
                onClick={() => navigate('/')}
                className="px-12 py-5 bg-white text-slate-950 rounded-full font-black uppercase tracking-widest text-[12px] active:scale-95 transition-all inline-flex items-center gap-3"
              >
                回到任务大厅 <ArrowRight size={18} strokeWidth={2.5} />
              </button>
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      {/* 迭代：新手操作指引弹窗 */}
      <AnimatePresence>
        {showTutorial && (
          <motion.div 
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-slate-950/90 z-[100] flex items-center justify-center p-8 backdrop-blur-sm"
          >
            <div className="bg-slate-900 border border-white/10 p-10 rounded-[48px] w-full max-w-sm space-y-10 shadow-3xl">
              <div className="flex flex-col items-center gap-2">
                <MousePointer2 className="text-blue-500 mb-2" size={32} />
                <h4 className="font-black text-xl tracking-tight uppercase">操作指引</h4>
                <div className="h-px w-10 bg-blue-500/50"></div>
              </div>
              
              <div className="space-y-8 pl-4 border-l border-white/5 relative">
                 {[
                   { step: '01', title: '点开错题', desc: '仔细阅读题目记录' },
                   { step: '02', title: '自主作答', desc: '先思考后看智能解析' },
                   { step: '03', title: '标记掌握', desc: '根据反馈更新熟练度' }
                 ].map((s, i) => (
                   <div key={i} className="relative">
                      <div className="absolute -left-[29px] top-1 w-2.5 h-2.5 rounded-full bg-blue-600 border-4 border-slate-900"></div>
                      <p className="text-[9px] font-black text-white/30 uppercase tracking-widest mb-1">步骤 {s.step}</p>
                      <p className="text-sm font-black text-white">{s.title}</p>
                      <p className="text-[10px] font-bold text-white/40 mt-1">{s.desc}</p>
                   </div>
                 ))}
              </div>

              <button 
                onClick={closeTutorial}
                className="w-full py-5 bg-blue-600 text-white rounded-full font-black uppercase tracking-widest text-[11px] shadow-lg shadow-blue-500/20 active:scale-95 transition-all"
              >
                开始了
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};

import React, { useState } from 'react';
import { useNavigate } from 'react-router';
import { UserCircle2, Edit3, Settings2, ShieldCheck, ChevronRight, MessageSquareQuote, Layout, AlignLeft, AlignCenter, Trash2 } from 'lucide-react';
import { motion, AnimatePresence } from 'motion/react';
import { GlobalBack } from '../components/CommonComponents';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';

export const MySpace = () => {
  const navigate = useNavigate();
  const [showThoughtGlobal, setShowThoughtGlobal] = useState(true);
  const [showMottoGlobal, setShowMottoGlobal] = useState(true);
  const [mottoMode, setMottoMode] = useState('随机'); // 随机 / 自定义
  const [customMottos, setCustomMottos] = useState(['好好学习，天天向上', '书山有路勤为径']);
  const [fontSize, setFontSize] = useState('适中');
  const [textAlign, setTextAlign] = useState('居中');

  return (
    <div className="min-h-screen bg-slate-50/50 pb-32">
      <GlobalBack title="个人中心与偏好设置" motto="学然后知不足，教然后知困。" />

      <div className="p-6 space-y-8">
        {/* 学生名片 */}
        <section className="bg-white rounded-[40px] p-8 border border-slate-100 shadow-sm flex flex-col items-center text-center space-y-4">
          <div className="relative">
            <div className="w-24 h-24 rounded-[32px] bg-slate-50 border border-slate-100 p-1">
              <ImageWithFallback 
                src="https://api.dicebear.com/7.x/avataaars/svg?seed=BoBo" 
                className="w-full h-full rounded-[28px]" 
              />
            </div>
            <button className="absolute -bottom-2 -right-2 w-10 h-10 bg-blue-600 text-white rounded-2xl flex items-center justify-center shadow-lg shadow-blue-200">
              <Edit3 size={18} />
            </button>
          </div>
          <div>
            <h2 className="text-xl font-black text-slate-900 tracking-tight italic">博博同学</h2>
            <p className="text-slate-400 text-[10px] font-bold uppercase tracking-widest mt-1">三年级 · 第二学期</p>
          </div>
        </section>

        {/* 迭代新增：励志名言设置模块 */}
        <section className="space-y-4">
           <div className="flex items-center gap-2 px-1">
             <MessageSquareQuote size={16} className="text-slate-400" />
             <h3 className="text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none">励志名言展示设置</h3>
           </div>
           
           <div className="bg-white rounded-[40px] border border-slate-100 shadow-sm overflow-hidden divide-y divide-slate-50">
             {/* 展示总开关 */}
             <div className="p-6 flex items-center justify-between">
                <div className="space-y-1">
                  <p className="font-black text-slate-800 text-sm">页面顶部展示名言</p>
                  <p className="text-[10px] text-slate-400 font-medium">开启后在各页导航栏下方显示激励短句</p>
                </div>
                <button 
                  onClick={() => setShowMottoGlobal(!showMottoGlobal)}
                  className={`w-12 h-7 rounded-full transition-colors relative ${showMottoGlobal ? 'bg-blue-600' : 'bg-slate-200'}`}
                >
                  <div className={`absolute top-1 w-5 h-5 rounded-full bg-white shadow-sm transition-transform ${showMottoGlobal ? 'left-6' : 'left-1'}`}></div>
                </button>
             </div>

             {showMottoGlobal && (
               <>
                 {/* 模式选择 */}
                 <div className="p-6 space-y-4">
                    <p className="text-[10px] font-black text-slate-400 uppercase tracking-widest">内容模式</p>
                    <div className="flex gap-3">
                       {['网络随机', '自定义固定'].map(m => (
                         <button
                           key={m}
                           onClick={() => setMottoMode(m.includes('随机') ? '随机' : '自定义')}
                           className={`flex-1 py-3 rounded-2xl text-[10px] font-black uppercase transition-all ${
                             (mottoMode === '随机' && m.includes('随机')) || (mottoMode === '自定义' && m.includes('自定义'))
                               ? 'bg-slate-900 text-white shadow-lg' : 'bg-slate-50 text-slate-400 border border-slate-100'
                           }`}
                         >
                           {m}
                         </button>
                       ))}
                    </div>
                 </div>

                 {/* 自定义输入框 */}
                 {mottoMode === '自定义' && (
                   <div className="p-6 space-y-4">
                      <p className="text-[10px] font-black text-slate-400 uppercase tracking-widest flex justify-between">
                        自定义短句 <span>{customMottos.length}/3</span>
                      </p>
                      {customMottos.map((m, i) => (
                        <div key={i} className="flex gap-2">
                           <input 
                             type="text" 
                             value={m} 
                             onChange={(e) => {
                               const newM = [...customMottos];
                               newM[i] = e.target.value;
                               setCustomMottos(newM);
                             }}
                             className="flex-1 bg-slate-50 border border-slate-100 rounded-xl px-4 py-3 text-xs font-bold text-slate-600 focus:ring-1 focus:ring-blue-100 outline-none"
                           />
                           <button onClick={() => setCustomMottos(customMottos.filter((_, idx) => idx !== i))} className="text-rose-400 p-2"><Trash2 size={16} /></button>
                        </div>
                      ))}
                      {customMottos.length < 3 && (
                        <button 
                          onClick={() => setCustomMottos([...customMottos, ''])}
                          className="w-full py-3 border border-dashed border-slate-200 rounded-xl text-[10px] font-black text-slate-400 uppercase tracking-widest active:bg-slate-50 transition-all"
                        >
                          + 添加新名言
                        </button>
                      )}
                   </div>
                 )}

                 {/* 样式设置 */}
                 <div className="p-6 space-y-6">
                    <div className="flex items-center justify-between">
                       <p className="text-[10px] font-black text-slate-400 uppercase tracking-widest">字体大小</p>
                       <div className="flex bg-slate-50 p-1 rounded-xl">
                          {['小字', '适中'].map(s => (
                            <button 
                              key={s}
                              onClick={() => setFontSize(s)}
                              className={`px-4 py-1.5 rounded-lg text-[10px] font-black transition-all ${fontSize === s ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-400'}`}
                            >
                              {s}
                            </button>
                          ))}
                       </div>
                    </div>
                    <div className="flex items-center justify-between">
                       <p className="text-[10px] font-black text-slate-400 uppercase tracking-widest">文字对齐</p>
                       <div className="flex gap-2">
                          <button onClick={() => setTextAlign('居左')} className={`p-2 rounded-lg ${textAlign === '居左' ? 'bg-slate-900 text-white' : 'bg-slate-50 text-slate-400'}`}><AlignLeft size={16} /></button>
                          <button onClick={() => setTextAlign('居中')} className={`p-2 rounded-lg ${textAlign === '居中' ? 'bg-slate-900 text-white' : 'bg-slate-50 text-slate-400'}`}><AlignCenter size={16} /></button>
                       </div>
                    </div>
                 </div>

                 {/* 功能按钮 */}
                 <div className="p-6 flex gap-3">
                    <button 
                      onClick={() => setCustomMottos([])}
                      className="flex-1 py-4 bg-rose-50 text-rose-500 rounded-2xl text-[10px] font-black uppercase tracking-widest active:scale-95 transition-all"
                    >
                      清空内容
                    </button>
                    <button className="flex-1 py-4 bg-blue-600 text-white rounded-2xl text-[10px] font-black uppercase tracking-widest shadow-lg shadow-blue-200 active:scale-95 transition-all">
                      预览效果
                    </button>
                 </div>
               </>
             )}
           </div>
        </section>

        {/* AI 配置 */}
        <section className="space-y-4">
           <div className="flex items-center gap-2 px-1">
             <Settings2 size={16} className="text-slate-400" />
             <h3 className="text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none">全局 AI 解析配置</h3>
           </div>
           
           <div className="bg-white rounded-[40px] border border-slate-100 shadow-sm overflow-hidden divide-y divide-slate-50">
             <div className="p-6 flex items-center justify-between">
                <div className="space-y-1">
                  <p className="font-black text-slate-800 text-sm">解析中显示思考过程</p>
                  <p className="text-[10px] text-slate-400 font-medium">开启后将展示 AI 的详细推理逻辑</p>
                </div>
                <button 
                  onClick={() => setShowThoughtGlobal(!showThoughtGlobal)}
                  className={`w-12 h-7 rounded-full transition-colors relative ${showThoughtGlobal ? 'bg-blue-600' : 'bg-slate-200'}`}
                >
                  <div className={`absolute top-1 w-5 h-5 rounded-full bg-white transition-transform ${showThoughtGlobal ? 'left-6' : 'left-1'}`}></div>
                </button>
             </div>
           </div>
        </section>

        {/* 安全说明 */}
        <section className="bg-blue-50/50 rounded-[32px] p-6 border border-blue-100/50 flex items-start gap-4">
          <ShieldCheck size={20} className="text-blue-600 shrink-0" />
          <div className="space-y-2">
            <h4 className="text-[11px] font-black text-blue-600 uppercase tracking-widest">单账户数据保护</h4>
            <p className="text-blue-800/60 text-[10px] font-bold leading-relaxed">
              您的所有错题数据、解析记录及名言设置均已实现个人空间隔离，确保学习进度的私密性。
            </p>
          </div>
        </section>
      </div>
    </div>
  );
};

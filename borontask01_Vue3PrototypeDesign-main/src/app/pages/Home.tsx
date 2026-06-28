import React from 'react';
import { useNavigate } from 'react-router';
import { Camera, RefreshCw, BookMarked, BarChart3, ChevronRight, ArrowUpRight, UserCircle2 } from 'lucide-react';
import { motion } from 'motion/react';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { GlobalBack, SubjectTag, ProficiencyIndicator } from '../components/CommonComponents';

export const Home = () => {
  const navigate = useNavigate();
  const today = new Date().toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' });
  const weekday = new Date().toLocaleDateString('zh-CN', { weekday: 'long' });

  // 模拟从配置获取名言
  const currentMotto = "少壮不努力，老大徒伤悲。";

  const recentTasks = [
    { id: 1, title: '分数加减法计算错误', subject: '数学', level: '未掌握', time: '14:30:05' },
    { id: 2, title: '春晓古诗默写错误', subject: '语文', level: '已复习', time: '10:15:22' },
    { id: 3, title: '形容词比较级应用', subject: '英语', level: '反复错题', time: '09:00:10' },
  ];

  return (
    <div className="bg-slate-50/50 min-h-screen">
      {/* 迭代：升级版返回栏 + 名言 */}
      <GlobalBack title="学习大厅" motto={currentMotto} />

      <div className="p-6 space-y-8">
        {/* 头部学生信息 */}
        <header className="flex justify-between items-start">
          <div className="space-y-1">
            <p className="text-[11px] font-bold text-slate-400 uppercase tracking-widest leading-none">小学智能错题本</p>
            <h2 className="text-2xl font-black text-slate-900 flex items-baseline gap-2">
              我的工作台
              <span className="text-sm font-medium text-slate-300">{today} · {weekday}</span>
            </h2>
          </div>
          <div className="relative">
            <div className="w-12 h-12 rounded-2xl bg-white shadow-sm border border-slate-100 flex items-center justify-center p-0.5">
              <ImageWithFallback src="https://api.dicebear.com/7.x/avataaars/svg?seed=BoBo" className="w-full h-full rounded-[14px]" />
            </div>
            <div className="absolute -bottom-1 -right-1 w-4 h-4 bg-green-500 border-2 border-slate-50 rounded-full"></div>
          </div>
        </header>

        {/* 数据面板 */}
        <div className="grid grid-cols-6 gap-4">
          <motion.div 
            whileHover={{ y: -2 }}
            className="col-span-3 bg-slate-900 rounded-[32px] p-6 text-white relative overflow-hidden flex flex-col justify-between min-h-[160px] shadow-xl shadow-slate-200"
          >
            <div className="relative z-10">
              <p className="text-slate-400 text-[10px] font-bold uppercase tracking-wider mb-1">待复习任务</p>
              <h3 className="text-5xl font-black tracking-tighter">12</h3>
            </div>
            <button 
              onClick={() => navigate('/review')}
              className="relative z-10 w-fit px-4 py-2 bg-white/10 hover:bg-white/20 rounded-xl text-[10px] font-bold backdrop-blur-md transition-all flex items-center gap-2 border border-white/10"
            >
              进入训练 <ArrowUpRight size={14} />
            </button>
            <RefreshCw className="absolute -right-4 -bottom-4 text-white/5 w-32 h-32 rotate-12" />
          </motion.div>

          <div className="col-span-3 space-y-4">
            <div className="bg-white rounded-[28px] p-5 border border-slate-100 shadow-sm flex flex-col justify-between min-h-[85px]">
              <p className="text-slate-400 text-[10px] font-bold uppercase tracking-wider">今日新增</p>
              <p className="text-2xl font-black text-slate-800 tracking-tight">05</p>
            </div>
            <div className="bg-white rounded-[28px] p-5 border border-slate-100 shadow-sm flex flex-col justify-between min-h-[85px]">
              <p className="text-slate-400 text-[10px] font-bold uppercase tracking-wider">已掌握</p>
              <p className="text-2xl font-black text-blue-600 tracking-tight">128</p>
            </div>
          </div>
        </div>

        {/* 核心功能区 */}
        <section className="space-y-4">
          <h3 className="px-1 text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none">功能面板</h3>
          <div className="grid grid-cols-2 gap-4">
            <button
              onClick={() => navigate('/upload')}
              className="group bg-white border border-slate-100 hover:border-blue-200 p-6 rounded-[32px] flex flex-col gap-6 shadow-sm transition-all text-left active:scale-95"
            >
              <div className="w-12 h-12 rounded-2xl bg-slate-50 text-slate-900 flex items-center justify-center group-hover:bg-blue-600 group-hover:text-white transition-all duration-300">
                <Camera size={24} />
              </div>
              <div>
                <p className="font-black text-slate-800 text-sm">快拍录入</p>
                <p className="text-[10px] text-slate-400 mt-0.5 leading-tight font-medium">视觉识别与自动归档</p>
              </div>
            </button>

            <button
              onClick={() => navigate('/library')}
              className="group bg-white border border-slate-100 hover:border-slate-300 p-6 rounded-[32px] flex flex-col gap-6 shadow-sm transition-all text-left active:scale-95"
            >
              <div className="w-12 h-12 rounded-2xl bg-slate-50 text-slate-900 flex items-center justify-center group-hover:bg-slate-900 group-hover:text-white transition-all duration-300">
                <BookMarked size={24} />
              </div>
              <div>
                <p className="font-black text-slate-800 text-sm">全部错题</p>
                <p className="text-[10px] text-slate-400 mt-0.5 leading-tight font-medium">多维筛选与批量管理</p>
              </div>
            </button>

            <button
              onClick={() => navigate('/myspace')}
              className="group col-span-2 bg-white border border-slate-100 hover:border-blue-200 p-6 rounded-[32px] flex items-center justify-between shadow-sm transition-all text-left active:scale-95"
            >
              <div className="flex items-center gap-4">
                <div className="w-12 h-12 rounded-2xl bg-slate-50 text-slate-900 flex items-center justify-center group-hover:bg-blue-600 group-hover:text-white transition-all duration-300">
                  <UserCircle2 size={24} />
                </div>
                <div>
                  <p className="font-black text-slate-800 text-sm">我的空间</p>
                  <p className="text-[10px] text-slate-400 mt-0.5 leading-tight font-medium">个人配置与名言设置</p>
                </div>
              </div>
              <ChevronRight size={20} className="text-slate-300" />
            </button>
          </div>
        </section>

        {/* 最近动态 - UI 差异化展示 */}
        <section className="space-y-4">
          <div className="flex justify-between items-center px-1">
            <h3 className="text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none">最近记录</h3>
            <button onClick={() => navigate('/library')} className="text-blue-600 text-[10px] font-bold tracking-tight">查看全部历史</button>
          </div>
          
          <div className="space-y-3">
            {recentTasks.map((task) => {
              const pi = ProficiencyIndicator({ level: task.level });
              return (
                <div 
                  key={task.id} 
                  onClick={() => navigate(`/detail/${task.id}`)}
                  className="relative bg-white rounded-[32px] border border-slate-100 shadow-sm p-5 flex items-center justify-between group cursor-pointer active:bg-slate-50 transition-all"
                >
                  {pi.bar}
                  <div className="flex-1 pl-2">
                    <div className="flex items-center gap-2 mb-2">
                      <SubjectTag subject={task.subject} />
                      {pi.tag}
                    </div>
                    <h4 className="font-black text-slate-800 text-[13px] tracking-tight">{task.title}</h4>
                    <p className="text-[9px] font-bold text-slate-300 uppercase mt-1 tracking-widest">记录于 {task.time}</p>
                  </div>
                  <ChevronRight size={16} className="text-slate-200 group-hover:text-slate-400 transition-all" />
                </div>
              );
            })}
          </div>
        </section>
      </div>
    </div>
  );
};

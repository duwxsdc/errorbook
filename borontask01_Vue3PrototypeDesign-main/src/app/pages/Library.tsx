import React, { useState } from 'react';
import { useNavigate } from 'react-router';
import { Search, Download, Trash2, Archive, ChevronRight, Filter, AlertCircle, X } from 'lucide-react';
import { motion, AnimatePresence } from 'motion/react';
import { GlobalBack, CustomCheckbox, SubjectTag, ProficiencyIndicator, ErrorTypeTag } from '../components/CommonComponents';

export const Library = () => {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState('全部');
  const [isBatchMode, setIsBatchMode] = useState(false);
  const [selectedItems, setSelectedItems] = useState<number[]>([]);
  const [showArchived, setShowArchived] = useState(false);
  const [showDeleteHint, setShowDeleteHint] = useState(false);

  const subjects = ['全部', '数学', '语文', '英语', '科学'];

  const mockQuestions = [
    { id: 1, title: '长方形周长计算错误', subject: '数学', knowledge: '周长计算', error: '审题失误', level: '未掌握', time: '2024-06-25 14:30:05', archived: false },
    { id: 2, title: '《静夜思》作者混淆', subject: '语文', knowledge: '古诗词', error: '概念不清', level: '已完全掌握', time: '2024-06-24 09:15:22', archived: true },
    { id: 3, title: '一般现在时三单变化', subject: '英语', knowledge: '基础语法', error: '思路缺失', level: '已复习', time: '2024-06-23 18:45:10', archived: false },
    { id: 4, title: '植物光合作用实验', subject: '科学', knowledge: '自然科学', error: '粗心计算', level: '反复错题', time: '2024-06-22 11:20:00', archived: false },
  ];

  const toggleSelect = (id: number) => {
    if (selectedItems.includes(id)) {
      setSelectedItems(selectedItems.filter(i => i !== id));
    } else {
      setSelectedItems([...selectedItems, id]);
    }
  };

  // 检测选中项中是否有已归档条目
  const hasArchivedSelected = selectedItems.some(id => 
    mockQuestions.find(q => q.id === id)?.archived
  );

  const handleDeleteAttempt = () => {
    if (hasArchivedSelected) {
      setShowDeleteHint(true);
      setTimeout(() => setShowDeleteHint(false), 3000);
    } else {
      // 执行删除逻辑
    }
  };

  return (
    <div className="min-h-screen bg-slate-50/50 pb-32">
      <GlobalBack title="错题资源库" motto="温故而知新，可以为师矣。" />

      <header className="bg-white p-6 space-y-6 shadow-sm">
        <div className="flex justify-between items-center">
           <div className="flex items-center gap-2">
             <span className="text-[10px] font-black text-slate-400 uppercase tracking-widest">显示已归档</span>
             <button 
                onClick={() => setShowArchived(!showArchived)}
                className={`w-8 h-5 rounded-full transition-colors relative ${showArchived ? 'bg-blue-600' : 'bg-slate-200'}`}
              >
                <div className={`absolute top-1 w-3 h-3 rounded-full bg-white transition-transform ${showArchived ? 'left-4' : 'left-1'}`}></div>
              </button>
           </div>
           <button 
            onClick={() => {
              setIsBatchMode(!isBatchMode);
              setSelectedItems([]);
            }}
            className="text-blue-600 text-xs font-black uppercase tracking-wider px-4 py-2 bg-blue-50 rounded-xl"
          >
            {isBatchMode ? '取消选择' : '批量管理'}
          </button>
        </div>

        {/* 搜索框 */}
        <div className="flex items-center gap-4 bg-slate-50 px-5 py-3 rounded-2xl border border-slate-100">
          <Search size={18} className="text-slate-400" />
          <input 
            type="text" 
            placeholder="搜索关键词" 
            className="bg-transparent border-none focus:ring-0 text-sm w-full font-medium"
          />
        </div>

        {/* 筛选栏 */}
        <div className="flex gap-2 overflow-x-auto no-scrollbar">
          {subjects.map(s => (
            <button
              key={s}
              onClick={() => setActiveTab(s)}
              className={`whitespace-nowrap px-5 py-2 rounded-xl text-[10px] font-black uppercase tracking-widest transition-all ${
                activeTab === s ? 'bg-slate-900 text-white shadow-lg shadow-slate-200' : 'bg-white text-slate-400 border border-slate-100'
              }`}
            >
              {s}
            </button>
          ))}
        </div>
      </header>

      {/* 归档删除限制浮层提示 */}
      <AnimatePresence>
        {showDeleteHint && (
          <motion.div 
            initial={{ opacity: 0, y: -20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -20 }}
            className="fixed top-24 left-6 right-6 z-[80] bg-slate-900 text-white p-4 rounded-2xl shadow-2xl flex items-center justify-between border border-white/10"
          >
             <div className="flex items-center gap-3">
                <AlertCircle size={18} className="text-rose-500" />
                <p className="text-[11px] font-bold">已归档错题无法删除，请先取消归档后再操作。</p>
             </div>
             <button onClick={() => setShowDeleteHint(false)}><X size={16} /></button>
          </motion.div>
        )}
      </AnimatePresence>

      <div className="p-6 space-y-4">
        {mockQuestions
          .filter(q => (activeTab === '全部' || q.subject === activeTab))
          .filter(q => showArchived || !q.archived)
          .map((q) => {
            const pi = ProficiencyIndicator({ level: q.level });
            return (
              <motion.div
                layout
                key={q.id}
                onClick={() => isBatchMode ? toggleSelect(q.id) : navigate(`/detail/${q.id}`)}
                className={`relative bg-white rounded-[40px] p-6 transition-all flex items-center gap-4 cursor-pointer active:bg-slate-50 border border-slate-100 shadow-sm ${
                  selectedItems.includes(q.id) ? 'ring-2 ring-blue-500 ring-offset-2' : ''
                }`}
              >
                {pi.bar}
                {isBatchMode && (
                  <CustomCheckbox 
                    checked={selectedItems.includes(q.id)} 
                    onChange={() => toggleSelect(q.id)} 
                  />
                )}
                
                <div className="flex-1 space-y-3 pl-1">
                  <div className="flex justify-between items-center">
                    <div className="flex items-center gap-2">
                      <SubjectTag subject={q.subject} />
                      {pi.tag}
                    </div>
                    {q.archived && (
                      <span className="text-[9px] font-black px-2 py-0.5 bg-slate-100 text-slate-400 rounded-lg uppercase tracking-tighter">已归档</span>
                    )}
                  </div>
                  <h4 className="font-black text-slate-800 text-sm tracking-tight line-clamp-1">{q.title}</h4>
                  <div className="flex gap-4 items-center">
                     <ErrorTypeTag type={q.error as any} />
                     <span className="text-[9px] font-bold text-slate-300 uppercase tracking-widest">{q.time}</span>
                  </div>
                </div>
                
                {!isBatchMode && <ChevronRight size={18} className="text-slate-200" />}
              </motion.div>
            );
          })}
      </div>

      {/* 批量操作栏 */}
      <AnimatePresence>
        {isBatchMode && (
          <motion.div 
            initial={{ y: 100 }}
            animate={{ y: 0 }}
            exit={{ y: 100 }}
            className="fixed bottom-10 left-6 right-6 bg-slate-900 text-white p-5 rounded-[40px] flex items-center justify-between shadow-2xl z-[70] border border-white/10"
          >
            <div className="px-4">
              <p className="text-[10px] font-black text-white/40 uppercase tracking-widest">已选条目</p>
              <p className="text-xl font-black italic">{selectedItems.length.toString().padStart(2, '0')}</p>
            </div>
            <div className="flex gap-2">
              <button className={`p-4 rounded-2xl transition-all ${selectedItems.length > 0 ? 'bg-blue-600 text-white shadow-lg shadow-blue-500/20' : 'bg-white/5 text-white/20'}`}>
                <Archive size={18} />
              </button>
              <button className={`p-4 rounded-2xl transition-all ${selectedItems.length > 0 ? 'bg-white text-slate-900 shadow-lg' : 'bg-white/5 text-white/20'}`}>
                <Download size={18} />
              </button>
              {/* 迭代：批量删除限制逻辑 */}
              <button 
                onClick={handleDeleteAttempt}
                className={`p-4 rounded-2xl transition-all ${
                  (selectedItems.length > 0) 
                    ? (hasArchivedSelected ? 'bg-rose-900/40 text-rose-500/50' : 'bg-rose-500 text-white shadow-lg shadow-rose-500/20') 
                    : 'bg-white/5 text-white/20'
                }`}
              >
                <Trash2 size={18} />
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};

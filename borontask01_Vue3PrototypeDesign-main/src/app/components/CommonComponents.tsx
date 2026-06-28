import React from 'react';
import { useNavigate } from 'react-router';
import { ChevronLeft, Book, Calculator, Type, AlertCircle, Clock, CheckCircle2, RefreshCw, Hash, HelpCircle, Search, FileText } from 'lucide-react';

// 1. 升级版全局返回组件（文字缩小 + 名言区域）
export const GlobalBack = ({ title = "", showMotto = true, motto = "书山有路勤为径，学海无涯苦作舟。" }) => {
  const navigate = useNavigate();
  return (
    <div className="sticky top-0 z-[60] bg-white/95 backdrop-blur-md border-b border-slate-50">
      <div className="flex items-center gap-2 py-3 px-4">
        <button 
          onClick={() => navigate(-1)}
          className="flex items-center gap-1 active:scale-95 transition-all text-slate-900"
        >
          <ChevronLeft size={22} strokeWidth={2.5} />
          <span className="text-[13px] font-bold text-slate-500">返回</span>
        </button>
        <div className="h-4 w-px bg-slate-100 mx-2"></div>
        <span className="text-sm font-black text-slate-900 tracking-tight">{title}</span>
      </div>
      {showMotto && (
        <div className="bg-slate-50/80 px-4 py-1.5 border-t border-slate-50/50">
          <p className="text-[10px] font-medium text-slate-400 italic tracking-tight text-center">
            {motto}
          </p>
        </div>
      )}
    </div>
  );
};

// 2. 学科标签（浅色底 + 图标）
export const SubjectTag = ({ subject = "数学" }) => {
  const configs: any = {
    "数学": { bg: "bg-blue-50", text: "text-blue-600", icon: Calculator, label: "数学" },
    "语文": { bg: "bg-rose-50", text: "text-rose-600", icon: Book, label: "语文" },
    "英语": { bg: "bg-emerald-50", text: "text-emerald-600", icon: Type, label: "英语" },
    "科学": { bg: "bg-amber-50", text: "text-amber-600", icon: Hash, label: "科学" }
  };
  const c = configs[subject] || configs["数学"];
  return (
    <div className={`flex items-center gap-1 px-2 py-0.5 rounded-lg ${c.bg} ${c.text}`}>
      <c.icon size={10} />
      <span className="text-[9px] font-black uppercase tracking-tighter">{c.label}</span>
    </div>
  );
};

// 3. 错误类型标签
export const ErrorTypeTag = ({ type = "粗心计算" }) => {
  const configs: any = {
    "粗心计算": { icon: Calculator, bg: "bg-slate-100", text: "text-slate-500" },
    "概念不清": { icon: HelpCircle, bg: "bg-slate-100", text: "text-slate-500" },
    "审题失误": { icon: Search, bg: "bg-slate-100", text: "text-slate-500" },
    "思路缺失": { icon: FileText, bg: "bg-slate-100", text: "text-slate-500" }
  };
  const c = configs[type] || configs["粗心计算"];
  return (
    <div className={`flex items-center gap-1 px-2 py-0.5 rounded-lg ${c.bg} ${c.text}`}>
      <c.icon size={10} />
      <span className="text-[9px] font-bold">{type}</span>
    </div>
  );
};

// 4. 熟练度侧边条与标识
export const ProficiencyIndicator = ({ level = "未掌握" }) => {
  const configs: any = {
    "未掌握": { color: "bg-rose-500", icon: AlertCircle, text: "text-rose-500", label: "未掌握" },
    "已复习": { color: "bg-amber-400", icon: Clock, text: "text-amber-500", label: "已复习" },
    "已完全掌握": { color: "bg-emerald-500", icon: CheckCircle2, text: "text-emerald-600", label: "已完全掌握" },
    "反复错题": { color: "bg-purple-500", icon: RefreshCw, text: "text-purple-600", label: "反复错题" }
  };
  const c = configs[level] || configs["未掌握"];
  return {
    bar: <div className={`w-1 h-full absolute left-0 top-0 bottom-0 ${c.color} rounded-l-[32px]`} />,
    tag: (
      <div className={`flex items-center gap-1 ${c.text}`}>
        <c.icon size={10} />
        <span className="text-[9px] font-black uppercase tracking-tighter">{c.label}</span>
      </div>
    )
  };
};

// 5. 增强复选框
export const CustomCheckbox = ({ checked, onChange }: { checked: boolean, onChange: () => void }) => (
  <div 
    onClick={(e) => { e.stopPropagation(); onChange(); }}
    className={`w-6 h-6 rounded-lg border-2 flex items-center justify-center transition-all ${
      checked ? 'bg-blue-600 border-blue-600 shadow-sm shadow-blue-100' : 'bg-white border-slate-200'
    }`}
  >
    {checked && <div className="w-3 h-3 border-r-2 border-b-2 border-white rotate-45 -mt-1"></div>}
  </div>
);

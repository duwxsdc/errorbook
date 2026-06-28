import React from 'react';
import { NavLink } from 'react-router';
import { LayoutGrid, Camera, BookOpen, BarChart3, RotateCw } from 'lucide-react';

export const BottomNav = () => {
  const navItems = [
    { icon: LayoutGrid, label: '概览', path: '/' },
    { icon: BookOpen, label: '库', path: '/library' },
    { icon: Camera, label: '记录', path: '/upload', primary: true },
    { icon: RotateCw, label: '复习', path: '/review' },
    { icon: BarChart3, label: '分析', path: '/stats' },
  ];

  return (
    <nav className="fixed bottom-0 left-0 right-0 glass border-t border-slate-100/50 px-8 py-3 flex justify-between items-center z-50 pb-safe">
      {navItems.map((item) => (
        <NavLink
          key={item.path}
          to={item.path}
          className={({ isActive }) => 
            `flex flex-col items-center gap-1.5 transition-all duration-300 ${
              item.primary 
                ? 'bg-slate-900 p-3 rounded-2xl -mt-12 shadow-xl shadow-slate-200 text-white active:scale-95' 
                : isActive ? 'text-blue-600 scale-110' : 'text-slate-400'
            }`
          }
        >
          <item.icon size={item.primary ? 24 : 20} strokeWidth={item.primary ? 2.5 : 2} />
          {!item.primary && <span className="text-[10px] font-semibold tracking-wide uppercase">{item.label}</span>}
        </NavLink>
      ))}
    </nav>
  );
};
